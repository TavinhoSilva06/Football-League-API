package com.example.footballmcp;

import io.modelcontextprotocol.json.McpJsonDefaults;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.transport.StdioServerTransportProvider;
import io.modelcontextprotocol.spec.McpSchema;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.function.Function;

/**
 * Servidor MCP somente leitura. Cada ferramenta chama um endpoint GET da API Spring Boot
 * e devolve o JSON recebido como texto. Os endpoints GET são públicos, então não há token.
 *
 * A URL do backend vem da variável de ambiente BACKEND_URL (padrão: http://localhost:8080).
 * A comunicação usa stdio: stdout é reservado ao protocolo, logs vão para stderr.
 */
public class FootballMcpServer {

    private static final String BACKEND_URL = System.getenv().getOrDefault("BACKEND_URL", "http://localhost:8080");
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public static void main(String[] args) throws InterruptedException {
        McpServer.SyncSpecification<?> spec = McpServer.sync(new StdioServerTransportProvider(McpJsonDefaults.getMapper()))
                .serverInfo("football-league", "0.0.1")
                .capabilities(McpSchema.ServerCapabilities.builder().tools(true).build());

        spec = register(spec, "listar_campeonatos",
                "Lista todos os campeonatos cadastrados.",
                schema(Map.of()),
                a -> get("/campeonatos", Map.of()));

        spec = register(spec, "listar_times_do_campeonato",
                "Lista os times que participam de um campeonato (em qualquer temporada).",
                schema(Map.of("campeonatoId", inteiro("ID do campeonato")), "campeonatoId"),
                a -> get("/campeonatos/" + requerido(a, "campeonatoId") + "/times", Map.of()));

        spec = register(spec, "listar_temporadas",
                "Lista as temporadas de um campeonato.",
                schema(Map.of("campeonatoId", inteiro("ID do campeonato")), "campeonatoId"),
                a -> get("/campeonatos/" + requerido(a, "campeonatoId") + "/temporadas", Map.of()));

        spec = register(spec, "buscar_classificacao",
                "Retorna a tabela de classificação de um campeonato, com o desempate já aplicado. "
                        + "Sem temporadaId, usa a temporada em andamento.",
                schema(Map.of(
                        "campeonatoId", inteiro("ID do campeonato"),
                        "temporadaId", inteiro("ID da temporada (opcional, sobrescreve a temporada em andamento)")),
                        "campeonatoId"),
                a -> get("/campeonatos/" + requerido(a, "campeonatoId") + "/classificacao",
                        query("temporadaId", a)));

        spec = register(spec, "listar_partidas",
                "Lista as partidas de uma temporada, com filtros opcionais por rodada e status.",
                schema(Map.of(
                        "temporadaId", inteiro("ID da temporada"),
                        "rodada", inteiro("Número da rodada (opcional)"),
                        "status", enumeracao("Status da partida (opcional)",
                                "AGENDADA", "EM_ANDAMENTO", "FINALIZADA", "ADIADA", "CANCELADA")),
                        "temporadaId"),
                a -> get("/temporadas/" + requerido(a, "temporadaId") + "/partidas",
                        merge(query("rodada", a), queryTexto("status", a))));

        spec = register(spec, "buscar_partida",
                "Retorna os detalhes de uma partida pelo ID.",
                schema(Map.of("id", inteiro("ID da partida")), "id"),
                a -> get("/partidas/" + requerido(a, "id"), Map.of()));

        spec = register(spec, "listar_jogadores_do_time",
                "Lista os jogadores de um time. Com temporadaId, a idade é calculada na data de início da temporada.",
                schema(Map.of(
                        "timeId", inteiro("ID do time"),
                        "temporadaId", inteiro("ID da temporada (opcional)")),
                        "timeId"),
                a -> get("/jogadores/time/" + requerido(a, "timeId"), query("temporadaId", a)));

        spec = register(spec, "estatisticas_da_temporada",
                "Ranking de jogadores de uma temporada: artilharia, assistências ou cartões.",
                schema(Map.of(
                        "temporadaId", inteiro("ID da temporada"),
                        "tipo", enumeracao("Tipo do ranking", "artilharia", "assistencias", "cartoes"),
                        "limite", inteiro("Quantidade de jogadores no ranking (padrão 10)")),
                        "temporadaId", "tipo"),
                a -> {
                    String tipo = texto(a, "tipo");
                    if (!List.of("artilharia", "assistencias", "cartoes").contains(tipo)) {
                        throw new IllegalArgumentException("tipo inválido: " + tipo);
                    }
                    return get("/estatisticas/temporadas/" + requerido(a, "temporadaId") + "/" + tipo,
                            query("limit", a, "limite"));
                });

        spec.build();
        new CountDownLatch(1).await();
    }

    // ---------- registro de ferramenta ----------

    private static McpServer.SyncSpecification<?> register(
            McpServer.SyncSpecification<?> spec,
            String nome,
            String descricao,
            Map<String, Object> inputSchema,
            Function<Map<String, Object>, McpSchema.CallToolResult> handler) {

        McpSchema.Tool tool = McpSchema.Tool.builder()
                .name(nome)
                .description(descricao)
                .inputSchema(inputSchema)
                .build();

        return spec.toolCall(tool, (exchange, request) -> {
            Map<String, Object> args = request.arguments() == null ? Map.of() : request.arguments();
            try {
                return handler.apply(args);
            } catch (IllegalArgumentException e) {
                return erro(e.getMessage());
            }
        });
    }

    // ---------- chamada HTTP ----------

    private static McpSchema.CallToolResult get(String caminho, Map<String, String> query) {
        StringBuilder url = new StringBuilder(BACKEND_URL).append(caminho);
        if (!query.isEmpty()) {
            url.append('?');
            boolean primeiro = true;
            for (Map.Entry<String, String> e : query.entrySet()) {
                if (!primeiro) url.append('&');
                primeiro = false;
                url.append(e.getKey()).append('=')
                        .append(URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8));
            }
        }

        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url.toString()))
                    .timeout(Duration.ofSeconds(15))
                    .header("Accept", "application/json")
                    .GET()
                    .build();
            HttpResponse<String> resposta = HTTP.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (resposta.statusCode() / 100 != 2) {
                return erro("HTTP " + resposta.statusCode() + " em " + caminho + ": " + resposta.body());
            }
            return McpSchema.CallToolResult.builder()
                    .addTextContent(resposta.body())
                    .build();
        } catch (IOException e) {
            return erro("Backend indisponível em " + BACKEND_URL + " (" + e + ")");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return erro("Requisição interrompida");
        }
    }

    // ---------- argumentos ----------

    private static Long requerido(Map<String, Object> a, String chave) {
        Object valor = a.get(chave);
        if (valor == null) {
            throw new IllegalArgumentException("Campo obrigatório ausente: " + chave);
        }
        return numero(valor, chave);
    }

    private static String texto(Map<String, Object> a, String chave) {
        Object valor = a.get(chave);
        if (valor == null) {
            throw new IllegalArgumentException("Campo obrigatório ausente: " + chave);
        }
        return valor.toString();
    }

    private static long numero(Object valor, String chave) {
        if (valor instanceof Number n) return n.longValue();
        try {
            return Long.parseLong(valor.toString().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Campo " + chave + " precisa ser um número inteiro");
        }
    }

    /** Query param com o mesmo nome do argumento, quando ele foi informado. */
    private static Map<String, String> query(String chave, Map<String, Object> a) {
        return query(chave, a, chave);
    }

    /** Query param com nome próprio, quando o argumento foi informado. */
    private static Map<String, String> query(String nomeQuery, Map<String, Object> a, String chaveArgumento) {
        Object valor = a.get(chaveArgumento);
        if (valor == null) return Map.of();
        return Map.of(nomeQuery, String.valueOf(numero(valor, chaveArgumento)));
    }

    /** Query param de texto (ex.: enum), quando o argumento foi informado. */
    private static Map<String, String> queryTexto(String chave, Map<String, Object> a) {
        Object valor = a.get(chave);
        if (valor == null) return Map.of();
        return Map.of(chave, valor.toString());
    }

    private static Map<String, String> merge(Map<String, String> a, Map<String, String> b) {
        Map<String, String> resultado = new LinkedHashMap<>(a);
        resultado.putAll(b);
        return resultado;
    }

    // ---------- JSON Schema das entradas ----------

    private static Map<String, Object> schema(Map<String, Object> propriedades, String... obrigatorios) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", propriedades);
        schema.put("required", List.of(obrigatorios));
        return schema;
    }

    private static Map<String, Object> inteiro(String descricao) {
        return Map.of("type", "integer", "description", descricao);
    }

    private static Map<String, Object> enumeracao(String descricao, String... valores) {
        return Map.of("type", "string", "description", descricao, "enum", List.of(valores));
    }

    private static McpSchema.CallToolResult erro(String mensagem) {
        return McpSchema.CallToolResult.builder()
                .addTextContent(mensagem)
                .isError(true)
                .build();
    }
}
