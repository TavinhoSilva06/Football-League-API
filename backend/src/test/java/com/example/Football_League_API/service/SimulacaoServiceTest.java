package com.example.Football_League_API.service;

import com.example.Football_League_API.dto.response.ResetCalendarioResponseDto;
import com.example.Football_League_API.dto.response.SimulacaoRodadaResponseDto;
import com.example.Football_League_API.entity.Jogador;
import com.example.Football_League_API.entity.Participacao;
import com.example.Football_League_API.entity.Partida;
import com.example.Football_League_API.entity.Temporada;
import com.example.Football_League_API.entity.Time;
import com.example.Football_League_API.enu.PosicaoJogador;
import com.example.Football_League_API.enu.StatusPartida;
import com.example.Football_League_API.enu.StatusTemporada;
import com.example.Football_League_API.event.PrazoPalpiteDefinidoEvent;
import com.example.Football_League_API.exception.EntityNotFoundException;
import com.example.Football_League_API.repository.EstatisticaJogadorRepository;
import com.example.Football_League_API.repository.EventoPartidaRepository;
import com.example.Football_League_API.repository.JogadorRepository;
import com.example.Football_League_API.repository.PalpiteRepository;
import com.example.Football_League_API.repository.ParticipacaoRepository;
import com.example.Football_League_API.repository.PartidaRepository;
import com.example.Football_League_API.repository.TemporadaRepository;
import com.example.Football_League_API.repository.TimeRepository;
import com.example.Football_League_API.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SimulacaoServiceTest {

    @Mock
    private TemporadaRepository temporadaRepository;

    @Mock
    private TimeRepository timeRepository;

    @Mock
    private JogadorRepository jogadorRepository;

    @Mock
    private ParticipacaoRepository participacaoRepository;

    @Mock
    private PartidaRepository partidaRepository;

    @Mock
    private EventoPartidaRepository eventoRepository;

    @Mock
    private EstatisticaJogadorRepository estatisticaRepository;

    @Mock
    private PalpiteRepository palpiteRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PalpiteService palpiteService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Captor
    private ArgumentCaptor<List<Partida>> partidasCaptor;

    @InjectMocks
    private SimulacaoService simulacaoService;

    // =====================================================================
    // gerarCalendario
    // =====================================================================

    @Test
    void gerarCalendario_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> simulacaoService.gerarCalendario(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Temporada não encontrada com ID: 1");

        verify(partidaRepository, never()).saveAll(anyList());
    }

    @Test
    void gerarCalendario_quandoCalendarioJaFoiGerado_lancaIllegalArgumentException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporadaPadrao()));
        when(partidaRepository.findByTemporadaId(1L)).thenReturn(List.of(partida(10L, 1, null, null)));

        assertThatThrownBy(() -> simulacaoService.gerarCalendario(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("O calendário desta temporada já foi gerado");

        verify(partidaRepository, never()).saveAll(anyList());
    }

    @Test
    void gerarCalendario_quandoSemParticipacoesEQuatroTimesComJogadores_inscreveTimesEGeraDozePartidas() {
        Temporada temporada = temporadaPadrao();
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(timeRepository.findAll()).thenReturn(quatroTimes());
        when(jogadorRepository.findByTimeId(anyLong())).thenReturn(List.of(jogador(1L, null)));

        int criadas = simulacaoService.gerarCalendario(1L);

        assertThat(criadas).isEqualTo(12);
        verify(participacaoRepository, times(4)).save(any(Participacao.class));
        verify(partidaRepository, times(2)).saveAll(anyList());
    }

    @Test
    void gerarCalendario_quandoSemParticipacoesENumeroImparDeTimes_lancaIllegalArgumentException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporadaPadrao()));
        when(timeRepository.findAll()).thenReturn(List.of(time(1L, "Alpha"), time(2L, "Beta"), time(3L, "Gamma")));
        when(jogadorRepository.findByTimeId(anyLong())).thenReturn(List.of(jogador(1L, null)));

        assertThatThrownBy(() -> simulacaoService.gerarCalendario(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("É preciso um número par de times com jogadores. Encontrados: 3");

        verify(participacaoRepository, never()).save(any(Participacao.class));
    }

    @Test
    void gerarCalendario_quandoSemParticipacoesENenhumTimeComJogadores_lancaIllegalArgumentException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporadaPadrao()));

        assertThatThrownBy(() -> simulacaoService.gerarCalendario(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("É preciso um número par de times com jogadores. Encontrados: 0");

        verify(partidaRepository, never()).saveAll(anyList());
    }

    @Test
    void gerarCalendario_quandoParticipacaoDeTimeSemJogadores_lancaIllegalArgumentException() {
        Time alpha = time(1L, "Alpha");
        Time beta = time(2L, "Beta");
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporadaPadrao()));
        when(participacaoRepository.findByTemporadaId(1L)).thenReturn(List.of(
                participacao(alpha), participacao(beta)));
        when(jogadorRepository.findByTimeId(1L)).thenReturn(List.of(jogador(1L, alpha)));
        when(jogadorRepository.findByTimeId(2L)).thenReturn(List.of());

        assertThatThrownBy(() -> simulacaoService.gerarCalendario(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Times da temporada sem jogadores: Beta");

        verify(partidaRepository, never()).saveAll(anyList());
    }

    @Test
    void gerarCalendario_quandoParticipacoesEmNumeroImpar_lancaIllegalArgumentException() {
        List<Time> times = List.of(time(1L, "Alpha"), time(2L, "Beta"), time(3L, "Gamma"));
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporadaPadrao()));
        when(participacaoRepository.findByTemporadaId(1L)).thenReturn(
                times.stream().map(SimulacaoServiceTest::participacao).toList());
        when(jogadorRepository.findByTimeId(anyLong())).thenReturn(List.of(jogador(1L, null)));

        assertThatThrownBy(() -> simulacaoService.gerarCalendario(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("É preciso um número par de times participantes. Encontrados: 3");

        verify(partidaRepository, never()).saveAll(anyList());
    }

    @Test
    void gerarCalendario_quandoParticipacoesExistem_naoRecriaParticipacoes() {
        configurarQuatroTimesComParticipacoes();

        simulacaoService.gerarCalendario(1L);

        verify(participacaoRepository, never()).save(any(Participacao.class));
    }

    @Test
    void gerarCalendario_quandoQuatroTimes_cadaParJogaUmaVezEmCadaMando() {
        configurarQuatroTimesComParticipacoes();

        simulacaoService.gerarCalendario(1L);

        verify(partidaRepository, times(2)).saveAll(partidasCaptor.capture());
        List<String> confrontos = partidasCaptor.getAllValues().get(0).stream()
                .map(p -> p.getTimeMandante().getNome() + " x " + p.getTimeVisitante().getNome())
                .toList();
        assertThat(confrontos).containsExactlyInAnyOrder(
                "Alpha x Beta", "Alpha x Delta", "Alpha x Gamma",
                "Beta x Alpha", "Beta x Delta", "Beta x Gamma",
                "Delta x Alpha", "Delta x Beta", "Delta x Gamma",
                "Gamma x Alpha", "Gamma x Beta", "Gamma x Delta");
    }

    @Test
    void gerarCalendario_quandoQuatroTimes_geraSeisRodadasComDuasPartidasCada() {
        configurarQuatroTimesComParticipacoes();

        simulacaoService.gerarCalendario(1L);

        verify(partidaRepository, times(2)).saveAll(partidasCaptor.capture());
        Map<Integer, Long> porRodada = partidasCaptor.getAllValues().get(0).stream()
                .collect(Collectors.groupingBy(Partida::getRodada, Collectors.counting()));
        assertThat(porRodada).containsOnlyKeys(1, 2, 3, 4, 5, 6);
        assertThat(porRodada.values()).containsOnly(2L);
    }

    @Test
    void gerarCalendario_quandoCalendarioCriado_definePrazoApenasNaRodada1EPublicaEvento() {
        configurarQuatroTimesComParticipacoes();

        simulacaoService.gerarCalendario(1L);

        verify(partidaRepository, times(2)).saveAll(partidasCaptor.capture());
        List<Partida> abertura = partidasCaptor.getAllValues().get(1);
        assertThat(abertura).hasSize(2).allSatisfy(p -> {
            assertThat(p.getRodada()).isEqualTo(1);
            assertThat(p.getDataLimitePalpite()).isNotNull();
        });
        verify(eventPublisher).publishEvent(any(PrazoPalpiteDefinidoEvent.class));
    }

    // =====================================================================
    // resetarCalendario
    // =====================================================================

    @Test
    void resetarCalendario_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> simulacaoService.resetarCalendario(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Temporada não encontrada com ID: 1");

        verify(palpiteRepository, never()).deleteByTemporadaId(anyLong());
    }

    @Test
    void resetarCalendario_quandoSucesso_retornaContagensERegeraCalendario() {
        prepararResetComSucesso();

        ResetCalendarioResponseDto resultado = simulacaoService.resetarCalendario(1L);

        assertThat(resultado.getTemporadaId()).isEqualTo(1L);
        assertThat(resultado.getPalpitesRemovidos()).isEqualTo(5);
        assertThat(resultado.getEventosRemovidos()).isEqualTo(10);
        assertThat(resultado.getEstatisticasRemovidas()).isEqualTo(3);
        assertThat(resultado.getPartidasRemovidas()).isEqualTo(2);
        assertThat(resultado.getUsuariosZerados()).isEqualTo(7);
        assertThat(resultado.getPartidasCriadas()).isEqualTo(2);
    }

    @Test
    void resetarCalendario_quandoSucesso_apagaDependenciasAntesDasPartidas() {
        prepararResetComSucesso();

        simulacaoService.resetarCalendario(1L);

        InOrder ordem = inOrder(palpiteRepository, eventoRepository, estatisticaRepository, partidaRepository);
        ordem.verify(palpiteRepository).deleteByTemporadaId(1L);
        ordem.verify(eventoRepository).deleteByTemporadaId(1L);
        ordem.verify(estatisticaRepository).deleteByTemporadaId(1L);
        ordem.verify(partidaRepository).deleteByTemporadaId(1L);
    }

    @Test
    void resetarCalendario_quandoSucesso_ajustaNumRodadasEStatusDaTemporada() {
        Temporada temporada = prepararResetComSucesso();

        simulacaoService.resetarCalendario(1L);

        assertThat(temporada.getNumRodadas()).isEqualTo(2);
        assertThat(temporada.getStatus()).isEqualTo(StatusTemporada.EM_ANDAMENTO);
    }

    // =====================================================================
    // simularRodada
    // =====================================================================

    @Test
    void simularRodada_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> simulacaoService.simularRodada(1L, 1))
                .isInstanceOf(EntityNotFoundException.class);

        verify(partidaRepository, never()).saveAll(anyList());
    }

    @Test
    void simularRodada_quandoNaoHaPartidasAgendadas_lancaIllegalArgumentException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporadaPadrao()));
        when(partidaRepository.findByTemporadaIdAndRodadaAndStatus(1L, 2, StatusPartida.AGENDADA))
                .thenReturn(List.of());

        assertThatThrownBy(() -> simulacaoService.simularRodada(1L, 2))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Nenhuma partida agendada na rodada 2");
    }

    @Test
    void simularRodada_quandoPrazoNaoDefinido_lancaIllegalArgumentException() {
        Partida partida = partida(10L, 1, null, null);
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporadaPadrao()));
        when(partidaRepository.findByTemporadaIdAndRodadaAndStatus(1L, 1, StatusPartida.AGENDADA))
                .thenReturn(List.of(partida));

        assertThatThrownBy(() -> simulacaoService.simularRodada(1L, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A simulação começa após o prazo de palpites da rodada 1");

        verify(partidaRepository, never()).saveAll(anyList());
    }

    @Test
    void simularRodada_quandoPrazoAindaNaoExpirou_lancaIllegalArgumentException() {
        Partida partida = partida(10L, 1, null, null);
        partida.setDataLimitePalpite(LocalDateTime.now().plusHours(1));
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporadaPadrao()));
        when(partidaRepository.findByTemporadaIdAndRodadaAndStatus(1L, 1, StatusPartida.AGENDADA))
                .thenReturn(List.of(partida));

        assertThatThrownBy(() -> simulacaoService.simularRodada(1L, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A simulação começa após o prazo de palpites da rodada 1");

        verify(partidaRepository, never()).saveAll(anyList());
        verify(palpiteService, never()).avaliarRodada(anyLong(), any());
    }

    @Test
    void simularRodada_quandoPrazoExpirado_finalizaPartidasESalvaPlacaresEEventos() {
        List<Partida> partidas = prepararRodadaSimulavel(LocalDateTime.now().minusMinutes(1));

        simulacaoService.simularRodada(1L, 1);

        Partida partida = partidas.get(0);
        assertThat(partida.getStatus()).isEqualTo(StatusPartida.FINALIZADA);
        assertThat(partida.getGolsMandante()).isBetween(0, 6);
        assertThat(partida.getGolsVisitante()).isBetween(0, 6);
        verify(partidaRepository).saveAll(partidas);
        verify(eventoRepository).saveAll(anyList());
        verify(estatisticaRepository).saveAll(anyIterable());
    }

    @Test
    void simularRodada_quandoPrazoExpirado_retornaContagensDeSimulacaoEPalpites() {
        prepararRodadaSimulavel(LocalDateTime.now().minusMinutes(1));

        SimulacaoRodadaResponseDto resultado = simulacaoService.simularRodada(1L, 1);

        assertThat(resultado.getPartidasSimuladas()).isEqualTo(1);
        assertThat(resultado.getPalpitesAvaliados()).isEqualTo(3);
        assertThat(resultado.getPontosDistribuidos()).isEqualTo(12);
    }

    @Test
    void simularRodada_quandoExisteProximaRodada_definePrazoDaProximaRodadaEPublicaEvento() {
        prepararRodadaSimulavel(LocalDateTime.now().minusMinutes(1));
        Partida proxima = partida(20L, 2, null, null);
        when(partidaRepository.findFirstByTemporadaIdAndStatusOrderByRodadaAsc(1L, StatusPartida.AGENDADA))
                .thenReturn(Optional.of(proxima));
        when(partidaRepository.findByTemporadaIdAndRodada(1L, 2)).thenReturn(List.of(proxima));

        simulacaoService.simularRodada(1L, 1);

        assertThat(proxima.getDataLimitePalpite()).isNotNull();
        verify(eventPublisher).publishEvent(any(PrazoPalpiteDefinidoEvent.class));
    }

    @Test
    void simularRodada_quandoProximaPartidaNaoEhDaRodadaSeguinte_naoPublicaPrazo() {
        prepararRodadaSimulavel(LocalDateTime.now().minusMinutes(1));
        when(partidaRepository.findFirstByTemporadaIdAndStatusOrderByRodadaAsc(1L, StatusPartida.AGENDADA))
                .thenReturn(Optional.of(partida(30L, 5, null, null)));

        simulacaoService.simularRodada(1L, 1);

        verify(eventPublisher, never()).publishEvent(any(PrazoPalpiteDefinidoEvent.class));
    }

    // =====================================================================
    // Preparação compartilhada e fábricas de dados
    // =====================================================================

    /** Configura um calendário de 4 times com participações; retorna os times. */
    private List<Time> configurarQuatroTimesComParticipacoes() {
        Temporada temporada = temporadaPadrao();
        List<Time> times = quatroTimes();
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(participacaoRepository.findByTemporadaId(1L)).thenReturn(
                times.stream().map(SimulacaoServiceTest::participacao).toList());
        when(jogadorRepository.findByTimeId(anyLong())).thenReturn(List.of(jogador(1L, null)));
        return times;
    }

    /** Configura a reinicialização completa com 2 times; retorna a temporada para asserts. */
    private Temporada prepararResetComSucesso() {
        Temporada temporada = Temporada.builder().id(1L).numRodadas(99).status(StatusTemporada.PLANEJADA).build();
        Time alpha = time(1L, "Alpha");
        Time beta = time(2L, "Beta");
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(palpiteRepository.deleteByTemporadaId(1L)).thenReturn(5);
        when(eventoRepository.deleteByTemporadaId(1L)).thenReturn(10);
        when(estatisticaRepository.deleteByTemporadaId(1L)).thenReturn(3);
        when(partidaRepository.deleteByTemporadaId(1L)).thenReturn(2);
        when(usuarioRepository.resetarPontos()).thenReturn(7);
        when(participacaoRepository.findByTemporadaId(1L)).thenReturn(List.of(
                participacao(alpha), participacao(beta)));
        when(jogadorRepository.findByTimeId(anyLong())).thenReturn(List.of(jogador(1L, alpha)));
        // 1ª chamada: verificação de calendário existente (vazio); 2ª: cálculo de numRodadas (já gerado)
        when(partidaRepository.findByTemporadaId(1L)).thenReturn(
                List.of(),
                List.of(partida(1L, 1, alpha, beta), partida(2L, 2, beta, alpha)));
        return temporada;
    }

    /** Configura uma rodada 1 agendada entre Alpha e Beta com elencos; retorna as partidas da rodada. */
    private List<Partida> prepararRodadaSimulavel(LocalDateTime limite) {
        Temporada temporada = temporadaPadrao();
        Time alpha = time(1L, "Alpha");
        Time beta = time(2L, "Beta");
        Partida partida = partida(10L, 1, alpha, beta);
        partida.setDataLimitePalpite(limite);
        List<Partida> partidas = List.of(partida);
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(partidaRepository.findByTemporadaIdAndRodadaAndStatus(1L, 1, StatusPartida.AGENDADA))
                .thenReturn(partidas);
        when(jogadorRepository.findByTimeId(1L)).thenReturn(elenco(alpha, 100L));
        when(jogadorRepository.findByTimeId(2L)).thenReturn(elenco(beta, 200L));
        when(palpiteService.avaliarRodada(1L, 1)).thenReturn(new PalpiteService.AvaliacaoRodada(3, 12));
        return partidas;
    }

    private static Temporada temporadaPadrao() {
        return Temporada.builder().id(1L).numRodadas(38).status(StatusTemporada.EM_ANDAMENTO).build();
    }

    private static List<Time> quatroTimes() {
        return List.of(time(1L, "Alpha"), time(2L, "Beta"), time(3L, "Gamma"), time(4L, "Delta"));
    }

    private static Time time(Long id, String nome) {
        return Time.builder().id(id).nome(nome).build();
    }

    private static Participacao participacao(Time time) {
        return Participacao.builder().temporada(temporadaPadrao()).time(time).build();
    }

    private static Partida partida(Long id, int rodada, Time mandante, Time visitante) {
        return Partida.builder()
                .id(id)
                .temporada(temporadaPadrao())
                .rodada(rodada)
                .timeMandante(mandante)
                .timeVisitante(visitante)
                .status(StatusPartida.AGENDADA)
                .build();
    }

    private static Jogador jogador(Long id, Time time) {
        return jogador(id, time, PosicaoJogador.MEIO_CAMPO);
    }

    private static Jogador jogador(Long id, Time time, PosicaoJogador posicao) {
        return Jogador.builder().id(id).time(time).nome("Jogador " + id).posicao(posicao).build();
    }

    /** Elenco mínimo com goleiro, defesa, meio e atacante, para que a escalação e os sorteios funcionem. */
    private static List<Jogador> elenco(Time time, long baseId) {
        return List.of(
                jogador(baseId + 1, time, PosicaoJogador.GOLEIRO),
                jogador(baseId + 2, time, PosicaoJogador.DEFESA),
                jogador(baseId + 3, time, PosicaoJogador.MEIO_CAMPO),
                jogador(baseId + 4, time, PosicaoJogador.ATACANTE));
    }
}
