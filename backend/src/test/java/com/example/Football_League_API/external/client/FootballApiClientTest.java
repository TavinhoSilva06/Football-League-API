package com.example.Football_League_API.external.client;

import com.example.Football_League_API.external.dto.FootballApiCompetitionDto;
import com.example.Football_League_API.external.dto.FootballApiPlayerDto;
import com.example.Football_League_API.external.dto.FootballApiResponseWrapper;
import com.example.Football_League_API.external.dto.FootballApiTeamDto;
import com.example.Football_League_API.external.exception.FootballApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class FootballApiClientTest {

    private static final String URL_LIGAS = "https://v3.football.api-sports.io/leagues?type=league";
    private static final String URL_TIMES = "https://v3.football.api-sports.io/teams?league=71&season=2024";
    private static final String URL_JOGADORES_PAGINA_1 =
            "https://v3.football.api-sports.io/players?team=40&season=2024&page=1";
    private static final String URL_JOGADORES_PAGINA_2 =
            "https://v3.football.api-sports.io/players?team=40&season=2024&page=2";

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private FootballApiClient footballApiClient;

    @BeforeEach
    void setUp() {
        // Campos com @Value não passam pelo construtor, então são preenchidos aqui
        ReflectionTestUtils.setField(footballApiClient, "apiKey", "chave-teste");
        ReflectionTestUtils.setField(footballApiClient, "apiEnabled", true);
        ReflectionTestUtils.setField(footballApiClient, "maxPlayerPages", 3);
    }

    @Test
    void getCompetitions_quandoApiDesabilitada_retornaListaVaziaSemChamarApi() {
        ReflectionTestUtils.setField(footballApiClient, "apiEnabled", false);

        List<FootballApiCompetitionDto> resultado = footballApiClient.getCompetitions();

        assertThat(resultado).isEmpty();
        verifyNoInteractions(restTemplate);
    }

    @Test
    void getCompetitions_quandoChaveNaoConfigurada_lancaFootballApiExceptionSemChamarApi() {
        ReflectionTestUtils.setField(footballApiClient, "apiKey", "   ");

        assertThatThrownBy(() -> footballApiClient.getCompetitions())
                .isInstanceOf(FootballApiException.class)
                .hasMessage("Configure a variavel de ambiente FOOTBALL_API_KEY");
        verifyNoInteractions(restTemplate);
    }

    @Test
    void getCompetitions_quandoRespostaValida_retornaCompeticoesEChamaUrlDeLigas() {
        FootballApiCompetitionDto competicao = competicao(71, "Serie A");
        doReturn(ResponseEntity.ok(envelope(List.of(competicao))))
                .when(restTemplate).exchange(anyString(), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));

        List<FootballApiCompetitionDto> resultado = footballApiClient.getCompetitions();

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getId()).isEqualTo(71);
        verify(restTemplate).exchange(eq(URL_LIGAS), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));
    }

    @Test
    void getCompetitions_quandoSucesso_incrementaContadorDeRequisicoes() {
        doReturn(ResponseEntity.ok(envelope(List.of(competicao(71, "Serie A")))))
                .when(restTemplate).exchange(anyString(), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));

        footballApiClient.getCompetitions();

        assertThat(footballApiClient.getRequestCount()).isEqualTo(1);
    }

    @Test
    void getCompetitions_quandoRespostaComErrosDaApi_lancaRespostaInvalida() {
        FootballApiResponseWrapper<List<FootballApiCompetitionDto>> comErro = FootballApiResponseWrapper
                .<List<FootballApiCompetitionDto>>builder()
                .response(List.of())
                .errors(Map.of("token", "invalido"))
                .build();
        doReturn(ResponseEntity.ok(comErro))
                .when(restTemplate).exchange(anyString(), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));

        assertThatThrownBy(() -> footballApiClient.getCompetitions())
                .isInstanceOf(FootballApiException.class)
                .hasMessage("Resposta invalida da API: competicoes");
    }

    @Test
    void getCompetitions_quandoStatusHttpNaoEsperado_lancaExcecaoComStatus() {
        doReturn(ResponseEntity.accepted().body(envelope(List.of(competicao(71, "Serie A")))))
                .when(restTemplate).exchange(anyString(), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));

        assertThatThrownBy(() -> footballApiClient.getCompetitions())
                .isInstanceOf(FootballApiException.class)
                .hasMessage("Status HTTP: 202 ACCEPTED");
    }

    @Test
    void getCompetitions_quandoLimiteDiarioAtingido_lancaExcecaoSemChamarApi() {
        ((AtomicInteger) ReflectionTestUtils.getField(footballApiClient, "requestCount")).set(100);

        assertThatThrownBy(() -> footballApiClient.getCompetitions())
                .isInstanceOf(FootballApiException.class)
                .hasMessage("Limite de requisicoes diarias atingido. Tente amanha.");
        verifyNoInteractions(restTemplate);
    }

    @Test
    void getCompetitions_quandoChaveRecusadaPelaApi_lancaChaveInvalidaSemRepetir() {
        doThrow(HttpClientErrorException.create(HttpStatus.UNAUTHORIZED, "Unauthorized",
                HttpHeaders.EMPTY, new byte[0], null))
                .when(restTemplate).exchange(anyString(), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));

        assertThatThrownBy(() -> footballApiClient.getCompetitions())
                .isInstanceOf(FootballApiException.class)
                .hasMessage("Chave API invalida ou nao autorizada")
                .hasCauseInstanceOf(HttpClientErrorException.class);
        verify(restTemplate, times(1)).exchange(anyString(), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));
    }

    @Test
    void getCompetitions_quandoErroHttpNaoMapeado_lancaErroHttpComStatus() {
        doThrow(HttpClientErrorException.create(HttpStatus.NOT_FOUND, "Not Found",
                HttpHeaders.EMPTY, new byte[0], null))
                .when(restTemplate).exchange(anyString(), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));

        assertThatThrownBy(() -> footballApiClient.getCompetitions())
                .isInstanceOf(FootballApiException.class)
                .hasMessage("Erro HTTP: 404 NOT_FOUND");
    }

    @Test
    void getCompetitions_quandoConectividadeFalhaTresVezes_lancaApiIndisponivel() {
        doThrow(new ResourceAccessException("timeout"))
                .when(restTemplate).exchange(anyString(), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));

        assertThatThrownBy(() -> footballApiClient.getCompetitions())
                .isInstanceOf(FootballApiException.class)
                .hasMessage("API indisponivel apos 3 tentativas")
                .hasCauseInstanceOf(ResourceAccessException.class);
        verify(restTemplate, times(3)).exchange(anyString(), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));
    }

    @Test
    void getCompetitions_quandoErroInesperado_encapsulaEmFootballApiException() {
        doThrow(new IllegalStateException("boom"))
                .when(restTemplate).exchange(anyString(), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));

        assertThatThrownBy(() -> footballApiClient.getCompetitions())
                .isInstanceOf(FootballApiException.class)
                .hasMessage("Erro ao chamar API-Football: boom")
                .hasCauseInstanceOf(IllegalStateException.class);
    }

    @Test
    void resetDailyCounter_quandoContadorPreenchido_zeraContador() {
        ((AtomicInteger) ReflectionTestUtils.getField(footballApiClient, "requestCount")).set(42);

        footballApiClient.resetDailyCounter();

        assertThat(footballApiClient.getRequestCount()).isZero();
    }

    @Test
    void getTeams_quandoApiDesabilitada_retornaListaVaziaSemChamarApi() {
        ReflectionTestUtils.setField(footballApiClient, "apiEnabled", false);

        List<FootballApiTeamDto> resultado = footballApiClient.getTeams(71, 2024);

        assertThat(resultado).isEmpty();
        verifyNoInteractions(restTemplate);
    }

    @Test
    void getTeams_quandoIdDaLigaNulo_lancaIdDeLigaInvalido() {
        assertThatThrownBy(() -> footballApiClient.getTeams(null, 2024))
                .isInstanceOf(FootballApiException.class)
                .hasMessage("ID de liga invalido");
        verifyNoInteractions(restTemplate);
    }

    @Test
    void getTeams_quandoTemporadaZero_lancaTemporadaInvalida() {
        assertThatThrownBy(() -> footballApiClient.getTeams(71, 0))
                .isInstanceOf(FootballApiException.class)
                .hasMessage("Temporada invalida");
        verifyNoInteractions(restTemplate);
    }

    @Test
    void getTeams_quandoRespostaValida_chamaUrlComLigaETemporada() {
        doReturn(ResponseEntity.ok(envelope(List.of(timeDto(40, "Liverpool")))))
                .when(restTemplate).exchange(anyString(), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));

        List<FootballApiTeamDto> resultado = footballApiClient.getTeams(71, 2024);

        assertThat(resultado).hasSize(1);
        verify(restTemplate).exchange(eq(URL_TIMES), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));
    }

    @Test
    void getPlayers_quandoIdDoTimeInvalido_lancaIdDeTimeInvalido() {
        assertThatThrownBy(() -> footballApiClient.getPlayers(0, 2024))
                .isInstanceOf(FootballApiException.class)
                .hasMessage("ID de time invalido");
        verifyNoInteractions(restTemplate);
    }

    @Test
    void getPlayers_quandoTemporadaNula_lancaTemporadaInvalida() {
        assertThatThrownBy(() -> footballApiClient.getPlayers(40, null))
                .isInstanceOf(FootballApiException.class)
                .hasMessage("Temporada invalida");
        verifyNoInteractions(restTemplate);
    }

    // Leva ~7 s: o throttle espera o intervalo mínimo entre a 1ª e a 2ª requisição
    @Test
    void getPlayers_quandoDuasPaginas_concatenaJogadoresDasDuasPaginas() {
        FootballApiPlayerDto jogador1 = jogador(9, 40, 71, 90);
        FootballApiPlayerDto jogador2 = jogador(10, 40, 71, 45);
        doReturn(ResponseEntity.ok(envelopePaginado(List.of(jogador1), 1, 2)))
                .doReturn(ResponseEntity.ok(envelopePaginado(List.of(jogador2), 2, 2)))
                .when(restTemplate).exchange(anyString(), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));

        List<FootballApiPlayerDto> resultado = footballApiClient.getPlayers(40, 2024);

        assertThat(resultado).hasSize(2);
        assertThat(resultado.get(0).getId()).isEqualTo(9);
        assertThat(resultado.get(1).getId()).isEqualTo(10);
        verify(restTemplate).exchange(eq(URL_JOGADORES_PAGINA_1), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));
        verify(restTemplate).exchange(eq(URL_JOGADORES_PAGINA_2), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));
    }

    @Test
    void getPlayers_quandoTotalDePaginasMaiorQueLimiteDoPlano_buscaApenasAteOLimite() {
        ReflectionTestUtils.setField(footballApiClient, "maxPlayerPages", 1);
        doReturn(ResponseEntity.ok(envelopePaginado(List.of(jogador(9, 40, 71, 90)), 1, 3)))
                .when(restTemplate).exchange(anyString(), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));

        List<FootballApiPlayerDto> resultado = footballApiClient.getPlayers(40, 2024);

        assertThat(resultado).hasSize(1);
        verify(restTemplate, times(1)).exchange(anyString(), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));
    }

    @Test
    void getPlayers_quandoPaginacaoAusente_buscaApenasUmaPagina() {
        doReturn(ResponseEntity.ok(envelope(List.of(jogador(9, 40, 71, 90)))))
                .when(restTemplate).exchange(anyString(), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));

        List<FootballApiPlayerDto> resultado = footballApiClient.getPlayers(40, 2024);

        assertThat(resultado).hasSize(1);
        verify(restTemplate, times(1)).exchange(anyString(), eq(HttpMethod.GET), isNull(), any(ParameterizedTypeReference.class));
    }

    private static <T> FootballApiResponseWrapper<T> envelope(T conteudo) {
        return FootballApiResponseWrapper.<T>builder()
                .response(conteudo)
                .errors(List.of())
                .build();
    }

    private static <T> FootballApiResponseWrapper<T> envelopePaginado(T conteudo, int pagina, int total) {
        return FootballApiResponseWrapper.<T>builder()
                .response(conteudo)
                .errors(List.of())
                .paging(new FootballApiResponseWrapper.Paging(pagina, total))
                .build();
    }

    private static FootballApiCompetitionDto competicao(int id, String nome) {
        FootballApiCompetitionDto.LeagueInfo liga = new FootballApiCompetitionDto.LeagueInfo();
        liga.setId(id);
        liga.setName(nome);
        return FootballApiCompetitionDto.builder().league(liga).build();
    }

    private static FootballApiTeamDto timeDto(int id, String nome) {
        FootballApiTeamDto.TeamInfo time = new FootballApiTeamDto.TeamInfo();
        time.setId(id);
        time.setName(nome);
        return FootballApiTeamDto.builder().team(time).build();
    }

    private static FootballApiPlayerDto jogador(int id, int teamId, int leagueId, int minutos) {
        FootballApiPlayerDto.PlayerInfo info = new FootballApiPlayerDto.PlayerInfo();
        info.setId(id);
        info.setName("Jogador " + id);

        FootballApiPlayerDto.TeamRef time = new FootballApiPlayerDto.TeamRef();
        time.setId(teamId);
        FootballApiPlayerDto.LeagueRef liga = new FootballApiPlayerDto.LeagueRef();
        liga.setId(leagueId);
        FootballApiPlayerDto.Games jogos = new FootballApiPlayerDto.Games();
        jogos.setMinutes(minutos);
        jogos.setPosition("Attacker");
        jogos.setNumber(9);

        FootballApiPlayerDto.Statistic estatistica = new FootballApiPlayerDto.Statistic();
        estatistica.setTeam(time);
        estatistica.setLeague(liga);
        estatistica.setGames(jogos);

        return FootballApiPlayerDto.builder()
                .player(info)
                .statistics(List.of(estatistica))
                .build();
    }
}
