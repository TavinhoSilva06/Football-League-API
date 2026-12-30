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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClassificacaoServiceTest {

    private static final Long TEMPORADA_ID = 1L;

    @Mock
    private TemporadaRepository temporadaRepository;

    @Mock
    private ParticipacaoRepository participacaoRepository;

    @Mock
    private PartidaRepository partidaRepository;

    @InjectMocks
    private ClassificacaoService service;

    @Test
    void calcularClassificacao_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.calcularClassificacao(99L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Temporada não encontrada com ID: 99");
    }

    @Test
    void calcularClassificacao_quandoSemParticipacoes_retornaListaVazia() {
        Temporada temporada = temporadaPontosCorridos();
        stubTemporada(temporada);
        stubParticipacoes(List.of());
        stubPartidasFinalizadas(List.of());

        List<ClassificacaoEntradaDto> resultado = service.calcularClassificacao(TEMPORADA_ID);

        assertThat(resultado).isEmpty();
    }

    @Test
    void calcularClassificacao_quandoSemPartidasFinalizadas_retornaTimesZerados() {
        Time alpha = time(1L, "Alpha");
        Time beta = time(2L, "Beta");
        stubTemporada(temporadaPontosCorridos());
        stubParticipacoes(List.of(participacao(1L, alpha), participacao(2L, beta)));
        stubPartidasFinalizadas(List.of());

        List<ClassificacaoEntradaDto> resultado = service.calcularClassificacao(TEMPORADA_ID);

        assertThat(resultado).hasSize(2);
        assertThat(resultado).allSatisfy(entrada -> {
            assertThat(entrada.getJogos()).isZero();
            assertThat(entrada.getPontos()).isZero();
            assertThat(entrada.getSaldoGols()).isZero();
        });
        assertThat(resultado).extracting(ClassificacaoEntradaDto::getPosicao).containsExactly(1, 2);
    }

    @Test
    void calcularClassificacao_quandoVitoriaDoMandante_somaTresPontosAoMandanteEDerrotaAoVisitante() {
        Time mandante = time(1L, "Alpha");
        Time visitante = time(2L, "Beta");
        stubTemporada(temporadaPontosCorridos());
        stubParticipacoes(List.of(participacao(1L, mandante), participacao(2L, visitante)));
        stubPartidasFinalizadas(List.of(partida(10L, mandante, visitante, 2, 1)));

        List<ClassificacaoEntradaDto> resultado = service.calcularClassificacao(TEMPORADA_ID);

        ClassificacaoEntradaDto primeiro = resultado.get(0);
        assertThat(primeiro.getTimeId()).isEqualTo(1L);
        assertThat(primeiro.getPontos()).isEqualTo(3);
        assertThat(primeiro.getVitorias()).isEqualTo(1);
        assertThat(primeiro.getGolsPro()).isEqualTo(2);
        assertThat(primeiro.getGolsContra()).isEqualTo(1);
        assertThat(primeiro.getSaldoGols()).isEqualTo(1);

        ClassificacaoEntradaDto segundo = resultado.get(1);
        assertThat(segundo.getTimeId()).isEqualTo(2L);
        assertThat(segundo.getPontos()).isZero();
        assertThat(segundo.getDerrotas()).isEqualTo(1);
        assertThat(segundo.getSaldoGols()).isEqualTo(-1);
    }

    @Test
    void calcularClassificacao_quandoVitoriaDoVisitante_somaTresPontosAoVisitanteEDerrotaAoMandante() {
        Time mandante = time(1L, "Alpha");
        Time visitante = time(2L, "Beta");
        stubTemporada(temporadaPontosCorridos());
        stubParticipacoes(List.of(participacao(1L, mandante), participacao(2L, visitante)));
        stubPartidasFinalizadas(List.of(partida(10L, mandante, visitante, 0, 3)));

        List<ClassificacaoEntradaDto> resultado = service.calcularClassificacao(TEMPORADA_ID);

        ClassificacaoEntradaDto primeiro = resultado.get(0);
        assertThat(primeiro.getTimeId()).isEqualTo(2L);
        assertThat(primeiro.getPontos()).isEqualTo(3);
        assertThat(primeiro.getVitorias()).isEqualTo(1);
        assertThat(primeiro.getGolsPro()).isEqualTo(3);

        ClassificacaoEntradaDto segundo = resultado.get(1);
        assertThat(segundo.getTimeId()).isEqualTo(1L);
        assertThat(segundo.getPontos()).isZero();
        assertThat(segundo.getDerrotas()).isEqualTo(1);
        assertThat(segundo.getSaldoGols()).isEqualTo(-3);
    }

    @Test
    void calcularClassificacao_quandoEmpate_somaUmPontoParaCadaTime() {
        Time alpha = time(1L, "Alpha");
        Time beta = time(2L, "Beta");
        stubTemporada(temporadaPontosCorridos());
        stubParticipacoes(List.of(participacao(1L, alpha), participacao(2L, beta)));
        stubPartidasFinalizadas(List.of(partida(10L, alpha, beta, 1, 1)));

        List<ClassificacaoEntradaDto> resultado = service.calcularClassificacao(TEMPORADA_ID);

        assertThat(resultado).hasSize(2);
        assertThat(resultado).allSatisfy(entrada -> {
            assertThat(entrada.getPontos()).isEqualTo(1);
            assertThat(entrada.getEmpates()).isEqualTo(1);
            assertThat(entrada.getJogos()).isEqualTo(1);
            assertThat(entrada.getSaldoGols()).isZero();
        });
    }

    @Test
    void calcularClassificacao_quandoGolsNulos_consideraZeroGols() {
        Time mandante = time(1L, "Alpha");
        Time visitante = time(2L, "Beta");
        stubTemporada(temporadaPontosCorridos());
        stubParticipacoes(List.of(participacao(1L, mandante), participacao(2L, visitante)));
        stubPartidasFinalizadas(List.of(partida(10L, mandante, visitante, null, 2)));

        List<ClassificacaoEntradaDto> resultado = service.calcularClassificacao(TEMPORADA_ID);

        ClassificacaoEntradaDto vencedor = resultado.get(0);
        assertThat(vencedor.getTimeId()).isEqualTo(2L);
        assertThat(vencedor.getPontos()).isEqualTo(3);
        assertThat(vencedor.getGolsPro()).isEqualTo(2);

        ClassificacaoEntradaDto perdedor = resultado.get(1);
        assertThat(perdedor.getTimeId()).isEqualTo(1L);
        assertThat(perdedor.getGolsPro()).isZero();
        assertThat(perdedor.getGolsContra()).isEqualTo(2);
        assertThat(perdedor.getSaldoGols()).isEqualTo(-2);
    }

    @Test
    void calcularClassificacao_quandoMandanteNaoParticipaDaTemporada_contabilizaApenasVisitante() {
        Time participante = time(1L, "Alpha");
        Time forasteiro = time(9L, "Forasteiro");
        stubTemporada(temporadaPontosCorridos());
        stubParticipacoes(List.of(participacao(1L, participante)));
        stubPartidasFinalizadas(List.of(partida(10L, forasteiro, participante, 1, 2)));

        List<ClassificacaoEntradaDto> resultado = service.calcularClassificacao(TEMPORADA_ID);

        assertThat(resultado).hasSize(1);
        ClassificacaoEntradaDto unico = resultado.get(0);
        assertThat(unico.getTimeId()).isEqualTo(1L);
        assertThat(unico.getPontos()).isEqualTo(3);
        assertThat(unico.getGolsPro()).isEqualTo(2);
        assertThat(unico.getGolsContra()).isEqualTo(1);
        assertThat(unico.getPosicao()).isEqualTo(1);
    }

    @Test
    void calcularClassificacao_quandoPontosDiferentes_ordenaPelosPontosEAtribuiPosicoes() {
        Time alpha = time(1L, "Alpha");
        Time beta = time(2L, "Beta");
        Time gama = time(3L, "Gama");
        stubTemporada(temporadaPontosCorridos());
        stubParticipacoes(List.of(
                participacao(1L, alpha), participacao(2L, beta), participacao(3L, gama)));
        stubPartidasFinalizadas(List.of(partida(10L, alpha, beta, 2, 0)));

        List<ClassificacaoEntradaDto> resultado = service.calcularClassificacao(TEMPORADA_ID);

        assertThat(resultado).extracting(ClassificacaoEntradaDto::getTimeId).containsExactly(1L, 3L, 2L);
        assertThat(resultado).extracting(ClassificacaoEntradaDto::getPosicao).containsExactly(1, 2, 3);
    }

    @Test
    void calcularClassificacao_quandoPontosEVitoriasEmpatam_desempataPeloSaldoDeGols() {
        Time alpha = time(1L, "Alpha");
        Time beta = time(2L, "Beta");
        Time xis = time(3L, "Xis");
        Time ipsilon = time(4L, "Ipsilon");
        stubTemporada(temporadaPontosCorridos());
        stubParticipacoes(List.of(
                participacao(1L, alpha), participacao(2L, beta),
                participacao(3L, xis), participacao(4L, ipsilon)));
        stubPartidasFinalizadas(List.of(
                partida(10L, alpha, xis, 1, 0),
                partida(11L, beta, ipsilon, 2, 0)));

        List<ClassificacaoEntradaDto> resultado = service.calcularClassificacao(TEMPORADA_ID);

        assertThat(resultado).extracting(ClassificacaoEntradaDto::getTimeId).containsExactly(2L, 1L, 3L, 4L);
    }

    @Test
    void calcularClassificacao_quandoPontosVitoriasESaldoEmpatam_desempataPeloNomeEmOrdemAlfabetica() {
        Time zeta = time(1L, "Zeta");
        Time alpha = time(2L, "Alpha");
        Time xis = time(3L, "Xis");
        stubTemporada(temporadaPontosCorridos());
        stubParticipacoes(List.of(
                participacao(1L, zeta), participacao(2L, alpha), participacao(3L, xis)));
        stubPartidasFinalizadas(List.of(
                partida(10L, zeta, xis, 1, 0),
                partida(11L, alpha, xis, 1, 0)));

        List<ClassificacaoEntradaDto> resultado = service.calcularClassificacao(TEMPORADA_ID);

        assertThat(resultado).extracting(ClassificacaoEntradaDto::getTimeNome)
                .containsExactly("Alpha", "Zeta", "Xis");
    }

    @Test
    void calcularClassificacao_quandoFormatoMataMata_lancaIllegalArgumentException() {
        Campeonato campeonato = Campeonato.builder().id(2L).nome("Copa").formato(FormatoCampeonato.MATA_MATA).build();
        Temporada temporada = Temporada.builder().id(TEMPORADA_ID).campeonato(campeonato).build();
        stubTemporada(temporada);
        stubParticipacoes(List.of());
        stubPartidasFinalizadas(List.of());

        assertThatThrownBy(() -> service.calcularClassificacao(TEMPORADA_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("MATA_MATA");
    }

    @Test
    void calcularClassificacao_quandoFormatoNulo_lancaIllegalArgumentException() {
        Campeonato campeonato = Campeonato.builder().id(3L).nome("Sem formato").build();
        Temporada temporada = Temporada.builder().id(TEMPORADA_ID).campeonato(campeonato).build();
        stubTemporada(temporada);
        stubParticipacoes(List.of());
        stubPartidasFinalizadas(List.of());

        assertThatThrownBy(() -> service.calcularClassificacao(TEMPORADA_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Formato de campeonato desconhecido");
    }

    @Test
    void calcularClassificacao_quandoChamado_consultaApenasPartidasFinalizadas() {
        stubTemporada(temporadaPontosCorridos());
        stubParticipacoes(List.of());
        stubPartidasFinalizadas(List.of());

        service.calcularClassificacao(TEMPORADA_ID);

        verify(partidaRepository).findByTemporadaIdAndStatus(TEMPORADA_ID, StatusPartida.FINALIZADA);
    }

    // ---------- helpers ----------

    private void stubTemporada(Temporada temporada) {
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.of(temporada));
    }

    private void stubParticipacoes(List<Participacao> participacoes) {
        when(participacaoRepository.findByTemporadaId(TEMPORADA_ID)).thenReturn(participacoes);
    }

    private void stubPartidasFinalizadas(List<Partida> partidas) {
        when(partidaRepository.findByTemporadaIdAndStatus(TEMPORADA_ID, StatusPartida.FINALIZADA))
                .thenReturn(partidas);
    }

    private Temporada temporadaPontosCorridos() {
        Campeonato campeonato = Campeonato.builder()
                .id(1L).nome("Série A").formato(FormatoCampeonato.PONTOS_CORRIDOS).build();
        return Temporada.builder().id(TEMPORADA_ID).campeonato(campeonato).nome("2026").build();
    }

    private Time time(Long id, String nome) {
        return Time.builder().id(id).nome(nome).escudoUrl("https://escudo/" + id).build();
    }

    private Participacao participacao(Long id, Time time) {
        return Participacao.builder().id(id).time(time).build();
    }

    private Partida partida(Long id, Time mandante, Time visitante, Integer golsMandante, Integer golsVisitante) {
        return Partida.builder()
                .id(id)
                .timeMandante(mandante)
                .timeVisitante(visitante)
                .golsMandante(golsMandante)
                .golsVisitante(golsVisitante)
                .status(StatusPartida.FINALIZADA)
                .build();
    }
}
