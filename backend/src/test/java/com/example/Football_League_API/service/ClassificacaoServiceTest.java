package com.example.Football_League_API.service;

import com.example.Football_League_API.dto.response.ClassificacaoEntradaDto;
import com.example.Football_League_API.entity.Campeonato;
import com.example.Football_League_API.entity.Participacao;
import com.example.Football_League_API.entity.Partida;
import com.example.Football_League_API.entity.Temporada;
import com.example.Football_League_API.entity.Time;
import com.example.Football_League_API.enu.FormatoCampeonato;
import com.example.Football_League_API.enu.StatusPartida;
import com.example.Football_League_API.exception.EntityNotFoundException;
import com.example.Football_League_API.repository.PartidaRepository;
import com.example.Football_League_API.repository.ParticipacaoRepository;
import com.example.Football_League_API.repository.TemporadaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClassificacaoServiceTest {

    @Mock
    private TemporadaRepository temporadaRepository;

    @Mock
    private ParticipacaoRepository participacaoRepository;

    @Mock
    private PartidaRepository partidaRepository;

    @InjectMocks
    private ClassificacaoService classificacaoService;

    private static final Long TEMPORADA_ID = 1L;

    @Test
    void calcularClassificacao_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> classificacaoService.calcularClassificacao(999L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("999");

        verifyNoInteractions(participacaoRepository, partidaRepository);
    }

    @Test
    void calcularClassificacao_quandoFormatoMataMata_lancaIllegalArgumentException() {
        Temporada temporada = temporadaPontosCorridos(FormatoCampeonato.MATA_MATA);
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.of(temporada));

        assertThatThrownBy(() -> classificacaoService.calcularClassificacao(TEMPORADA_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("MATA_MATA");
    }

    @Test
    void calcularClassificacao_quandoSemParticipacoes_retornaListaVazia() {
        when(temporadaRepository.findById(TEMPORADA_ID))
                .thenReturn(Optional.of(temporadaPontosCorridos(FormatoCampeonato.PONTOS_CORRIDOS)));

        List<ClassificacaoEntradaDto> resultado = classificacaoService.calcularClassificacao(TEMPORADA_ID);

        assertThat(resultado).isEmpty();
    }

    @Test
    void calcularClassificacao_quandoSemPartidasFinalizadas_retornaTimesZerados() {
        Time flamengo = time(1L, "Flamengo");
        when(temporadaRepository.findById(TEMPORADA_ID))
                .thenReturn(Optional.of(temporadaPontosCorridos(FormatoCampeonato.PONTOS_CORRIDOS)));
        when(participacaoRepository.findByTemporadaId(TEMPORADA_ID))
                .thenReturn(List.of(participacao(flamengo)));

        List<ClassificacaoEntradaDto> resultado = classificacaoService.calcularClassificacao(TEMPORADA_ID);

        assertThat(resultado).hasSize(1);
        ClassificacaoEntradaDto entrada = resultado.get(0);
        assertThat(entrada.getPosicao()).isEqualTo(1);
        assertThat(entrada.getTimeId()).isEqualTo(1L);
        assertThat(entrada.getTimeNome()).isEqualTo("Flamengo");
        assertThat(entrada.getTimeEscudoUrl()).isEqualTo("https://escudo/Flamengo.png");
        assertThat(entrada.getJogos()).isZero();
        assertThat(entrada.getVitorias()).isZero();
        assertThat(entrada.getEmpates()).isZero();
        assertThat(entrada.getDerrotas()).isZero();
        assertThat(entrada.getGolsPro()).isZero();
        assertThat(entrada.getGolsContra()).isZero();
        assertThat(entrada.getSaldoGols()).isZero();
        assertThat(entrada.getPontos()).isZero();
    }

    @Test
    void calcularClassificacao_quandoVitoriaDoMandante_somaTresPontosAoMandanteEDerrotaAoVisitante() {
        Time mandante = time(1L, "Flamengo");
        Time visitante = time(2L, "Vasco");
        Temporada temporada = temporadaPontosCorridos(FormatoCampeonato.PONTOS_CORRIDOS);
        stubTemporadaParticipacoesEPartidas(temporada, List.of(mandante, visitante),
                List.of(partida(temporada, mandante, visitante, 2, 1)));

        List<ClassificacaoEntradaDto> resultado = classificacaoService.calcularClassificacao(TEMPORADA_ID);

        ClassificacaoEntradaDto entradaMandante = entradaDoTime(resultado, 1L);
        assertThat(entradaMandante.getJogos()).isEqualTo(1);
        assertThat(entradaMandante.getVitorias()).isEqualTo(1);
        assertThat(entradaMandante.getDerrotas()).isZero();
        assertThat(entradaMandante.getPontos()).isEqualTo(3);
        assertThat(entradaMandante.getGolsPro()).isEqualTo(2);
        assertThat(entradaMandante.getGolsContra()).isEqualTo(1);
        assertThat(entradaMandante.getSaldoGols()).isEqualTo(1);

        ClassificacaoEntradaDto entradaVisitante = entradaDoTime(resultado, 2L);
        assertThat(entradaVisitante.getJogos()).isEqualTo(1);
        assertThat(entradaVisitante.getVitorias()).isZero();
        assertThat(entradaVisitante.getDerrotas()).isEqualTo(1);
        assertThat(entradaVisitante.getPontos()).isZero();
        assertThat(entradaVisitante.getGolsPro()).isEqualTo(1);
        assertThat(entradaVisitante.getGolsContra()).isEqualTo(2);
        assertThat(entradaVisitante.getSaldoGols()).isEqualTo(-1);
    }

    @Test
    void calcularClassificacao_quandoVitoriaDoVisitante_somaTresPontosAoVisitanteEDerrotaAoMandante() {
        Time mandante = time(1L, "Flamengo");
        Time visitante = time(2L, "Vasco");
        Temporada temporada = temporadaPontosCorridos(FormatoCampeonato.PONTOS_CORRIDOS);
        stubTemporadaParticipacoesEPartidas(temporada, List.of(mandante, visitante),
                List.of(partida(temporada, mandante, visitante, 0, 3)));

        List<ClassificacaoEntradaDto> resultado = classificacaoService.calcularClassificacao(TEMPORADA_ID);

        ClassificacaoEntradaDto entradaVisitante = entradaDoTime(resultado, 2L);
        assertThat(entradaVisitante.getVitorias()).isEqualTo(1);
        assertThat(entradaVisitante.getPontos()).isEqualTo(3);
        assertThat(entradaVisitante.getSaldoGols()).isEqualTo(3);

        ClassificacaoEntradaDto entradaMandante = entradaDoTime(resultado, 1L);
        assertThat(entradaMandante.getDerrotas()).isEqualTo(1);
        assertThat(entradaMandante.getPontos()).isZero();
        assertThat(entradaMandante.getSaldoGols()).isEqualTo(-3);
    }

    @Test
    void calcularClassificacao_quandoEmpate_somaUmPontoParaCadaTime() {
        Time mandante = time(1L, "Flamengo");
        Time visitante = time(2L, "Vasco");
        Temporada temporada = temporadaPontosCorridos(FormatoCampeonato.PONTOS_CORRIDOS);
        stubTemporadaParticipacoesEPartidas(temporada, List.of(mandante, visitante),
                List.of(partida(temporada, mandante, visitante, 1, 1)));

        List<ClassificacaoEntradaDto> resultado = classificacaoService.calcularClassificacao(TEMPORADA_ID);

        ClassificacaoEntradaDto entradaMandante = entradaDoTime(resultado, 1L);
        assertThat(entradaMandante.getEmpates()).isEqualTo(1);
        assertThat(entradaMandante.getPontos()).isEqualTo(1);

        ClassificacaoEntradaDto entradaVisitante = entradaDoTime(resultado, 2L);
        assertThat(entradaVisitante.getEmpates()).isEqualTo(1);
        assertThat(entradaVisitante.getPontos()).isEqualTo(1);
    }

    @Test
    void calcularClassificacao_quandoGolsNulos_consideraZeroGols() {
        Time mandante = time(1L, "Flamengo");
        Time visitante = time(2L, "Vasco");
        Temporada temporada = temporadaPontosCorridos(FormatoCampeonato.PONTOS_CORRIDOS);
        Partida partida = partida(temporada, mandante, visitante, null, 2);
        stubTemporadaParticipacoesEPartidas(temporada, List.of(mandante, visitante), List.of(partida));

        List<ClassificacaoEntradaDto> resultado = classificacaoService.calcularClassificacao(TEMPORADA_ID);

        ClassificacaoEntradaDto entradaMandante = entradaDoTime(resultado, 1L);
        assertThat(entradaMandante.getGolsPro()).isZero();
        assertThat(entradaMandante.getGolsContra()).isEqualTo(2);
        assertThat(entradaMandante.getDerrotas()).isEqualTo(1);
        assertThat(entradaMandante.getPontos()).isZero();

        ClassificacaoEntradaDto entradaVisitante = entradaDoTime(resultado, 2L);
        assertThat(entradaVisitante.getVitorias()).isEqualTo(1);
        assertThat(entradaVisitante.getPontos()).isEqualTo(3);
    }

    @Test
    void calcularClassificacao_quandoMandanteNaoParticipaDaTemporada_contabilizaApenasVisitante() {
        Time participante = time(2L, "Vasco");
        Time forasteiro = time(3L, "Santos");
        Temporada temporada = temporadaPontosCorridos(FormatoCampeonato.PONTOS_CORRIDOS);
        stubTemporadaParticipacoesEPartidas(temporada, List.of(participante),
                List.of(partida(temporada, forasteiro, participante, 0, 1)));

        List<ClassificacaoEntradaDto> resultado = classificacaoService.calcularClassificacao(TEMPORADA_ID);

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getTimeId()).isEqualTo(2L);
        assertThat(resultado.get(0).getJogos()).isEqualTo(1);
        assertThat(resultado.get(0).getPontos()).isEqualTo(3);
    }

    @Test
    void calcularClassificacao_quandoPontosDiferentes_ordenaPelosPontosEAtribuiPosicoes() {
        Time lider = time(1L, "Flamengo");
        Time lanterna = time(2L, "Vasco");
        Temporada temporada = temporadaPontosCorridos(FormatoCampeonato.PONTOS_CORRIDOS);
        stubTemporadaParticipacoesEPartidas(temporada, List.of(lanterna, lider),
                List.of(partida(temporada, lider, lanterna, 1, 0)));

        List<ClassificacaoEntradaDto> resultado = classificacaoService.calcularClassificacao(TEMPORADA_ID);

        assertThat(resultado).extracting(ClassificacaoEntradaDto::getTimeId).containsExactly(1L, 2L);
        assertThat(resultado).extracting(ClassificacaoEntradaDto::getPosicao).containsExactly(1, 2);
    }

    @Test
    void calcularClassificacao_quandoPontosEVitoriasEmpatam_desempataPeloSaldoDeGols() {
        Time timeA = time(1L, "Alpha");
        Time timeB = time(2L, "Bravo");
        Time timeC = time(3L, "Charlie");
        Time timeD = time(4L, "Delta");
        Temporada temporada = temporadaPontosCorridos(FormatoCampeonato.PONTOS_CORRIDOS);
        stubTemporadaParticipacoesEPartidas(temporada, List.of(timeA, timeB, timeC, timeD), List.of(
                partida(temporada, timeA, timeC, 1, 0),
                partida(temporada, timeB, timeD, 3, 0)));

        List<ClassificacaoEntradaDto> resultado = classificacaoService.calcularClassificacao(TEMPORADA_ID);

        assertThat(resultado).extracting(ClassificacaoEntradaDto::getTimeId)
                .containsExactly(2L, 1L, 3L, 4L);
        assertThat(resultado).extracting(ClassificacaoEntradaDto::getPosicao)
                .containsExactly(1, 2, 3, 4);
    }

    @Test
    void calcularClassificacao_quandoChamado_consultaApenasPartidasFinalizadas() {
        Temporada temporada = temporadaPontosCorridos(FormatoCampeonato.PONTOS_CORRIDOS);
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.of(temporada));
        when(participacaoRepository.findByTemporadaId(any())).thenReturn(List.of());

        classificacaoService.calcularClassificacao(TEMPORADA_ID);

        verify(partidaRepository).findByTemporadaIdAndStatus(TEMPORADA_ID, StatusPartida.FINALIZADA);
    }

    // ---------- auxiliares ----------

    private void stubTemporadaParticipacoesEPartidas(Temporada temporada, List<Time> times, List<Partida> partidas) {
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.of(temporada));
        when(participacaoRepository.findByTemporadaId(TEMPORADA_ID))
                .thenReturn(times.stream().map(this::participacao).toList());
        when(partidaRepository.findByTemporadaIdAndStatus(TEMPORADA_ID, StatusPartida.FINALIZADA))
                .thenReturn(partidas);
    }

    private ClassificacaoEntradaDto entradaDoTime(List<ClassificacaoEntradaDto> resultado, Long timeId) {
        return resultado.stream()
                .filter(entrada -> entrada.getTimeId().equals(timeId))
                .findFirst()
                .orElseThrow();
    }

    private Temporada temporadaPontosCorridos(FormatoCampeonato formato) {
        Campeonato campeonato = Campeonato.builder()
                .id(10L)
                .nome("Brasileirão")
                .formato(formato)
                .build();
        return Temporada.builder()
                .id(TEMPORADA_ID)
                .nome("2026")
                .campeonato(campeonato)
                .build();
    }

    private Time time(Long id, String nome) {
        return Time.builder()
                .id(id)
                .nome(nome)
                .escudoUrl("https://escudo/" + nome + ".png")
                .build();
    }

    private Participacao participacao(Time time) {
        return Participacao.builder().time(time).build();
    }

    private Partida partida(Temporada temporada, Time mandante, Time visitante,
                            Integer golsMandante, Integer golsVisitante) {
        return Partida.builder()
                .temporada(temporada)
                .rodada(1)
                .timeMandante(mandante)
                .timeVisitante(visitante)
                .golsMandante(golsMandante)
                .golsVisitante(golsVisitante)
                .status(StatusPartida.FINALIZADA)
                .build();
    }
}
