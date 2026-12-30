package com.example.Football_League_API.service;

import com.example.Football_League_API.dto.response.ResetCalendarioResponseDto;
import com.example.Football_League_API.dto.response.SimulacaoRodadaResponseDto;
import com.example.Football_League_API.entity.EstatisticaJogador;
import com.example.Football_League_API.entity.EventoPartida;
import com.example.Football_League_API.entity.Jogador;
import com.example.Football_League_API.entity.Participacao;
import com.example.Football_League_API.entity.Partida;
import com.example.Football_League_API.entity.Temporada;
import com.example.Football_League_API.entity.Time;
import com.example.Football_League_API.enu.PosicaoJogador;
import com.example.Football_League_API.enu.StatusPartida;
import com.example.Football_League_API.enu.StatusTemporada;
import com.example.Football_League_API.enu.TipoEvento;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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

    @InjectMocks
    private SimulacaoService simulacaoService;

    @Captor
    private ArgumentCaptor<List<Partida>> partidasCaptor;

    @Captor
    private ArgumentCaptor<List<EventoPartida>> eventosCaptor;

    @Captor
    private ArgumentCaptor<PrazoPalpiteDefinidoEvent> eventoCaptor;

    // Partidas "persistidas" pelo mock de saveAll, usadas para o reset regerar o calendário
    private final List<Partida> persistidas = new ArrayList<>();

    @BeforeEach
    void configurarPrazo() {
        // @Value não é injetado pelo @InjectMocks; define o prazo manualmente
        ReflectionTestUtils.setField(simulacaoService, "prazoMinutos", 4);
    }

    // ---------------------------------------------------------------- gerarCalendario

    @Test
    void gerarCalendario_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> simulacaoService.gerarCalendario(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("1");
        verify(partidaRepository, never()).saveAll(ArgumentMatchers.<Partida>anyList());
    }

    @Test
    void gerarCalendario_quandoCalendarioJaFoiGerado_lancaIllegalArgumentException() {
        Temporada temporada = temporada(null, StatusTemporada.EM_ANDAMENTO);
        Time alpha = time(1L, "Alpha");
        Time bravo = time(2L, "Bravo");

        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(partidaRepository.findByTemporadaId(1L))
                .thenReturn(List.of(partida(50L, 1, alpha, bravo, null)));

        assertThatThrownBy(() -> simulacaoService.gerarCalendario(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("já foi gerado");
        verify(partidaRepository, never()).saveAll(ArgumentMatchers.<Partida>anyList());
    }

    @Test
    void gerarCalendario_quandoSemParticipacoesEQuatroTimesComJogadores_inscreveTimesEGeraDozePartidas() {
        Temporada temporada = temporada(null, StatusTemporada.EM_ANDAMENTO);

        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(timeRepository.findAll()).thenReturn(List.of(
                time(1L, "Alpha"), time(2L, "Bravo"), time(3L, "Charlie"), time(4L, "Delta")));
        comElencos();

        int criadas = simulacaoService.gerarCalendario(1L);

        assertThat(criadas).isEqualTo(12);
        verify(participacaoRepository, times(4)).save(any(Participacao.class));
        verify(partidaRepository, times(2)).saveAll(partidasCaptor.capture());
        assertThat(partidasCaptor.getAllValues().get(0)).hasSize(12);
    }

    @Test
    void gerarCalendario_quandoSemParticipacoesENumeroImparDeTimes_lancaIllegalArgumentException() {
        Temporada temporada = temporada(null, StatusTemporada.EM_ANDAMENTO);

        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(timeRepository.findAll()).thenReturn(List.of(
                time(1L, "Alpha"), time(2L, "Bravo"), time(3L, "Charlie")));
        comElencos();

        assertThatThrownBy(() -> simulacaoService.gerarCalendario(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("número par de times com jogadores. Encontrados: 3");
        verify(participacaoRepository, never()).save(any(Participacao.class));
    }

    @Test
    void gerarCalendario_quandoSemParticipacoesENenhumTimeComJogadores_lancaIllegalArgumentException() {
        Temporada temporada = temporada(null, StatusTemporada.EM_ANDAMENTO);

        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(timeRepository.findAll()).thenReturn(List.of(time(1L, "Alpha"), time(2L, "Bravo")));
        when(jogadorRepository.findByTimeId(anyLong())).thenReturn(List.of());

        assertThatThrownBy(() -> simulacaoService.gerarCalendario(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Encontrados: 0");
        verify(partidaRepository, never()).saveAll(ArgumentMatchers.<Partida>anyList());
    }

    @Test
    void gerarCalendario_quandoParticipacoesExistem_naoRecriaParticipacoes() {
        Temporada temporada = temporada(null, StatusTemporada.EM_ANDAMENTO);

        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        comParticipacoes(temporada, time(1L, "Alpha"), time(2L, "Bravo"), time(3L, "Charlie"), time(4L, "Delta"));
        comElencos();

        int criadas = simulacaoService.gerarCalendario(1L);

        assertThat(criadas).isEqualTo(12);
        verify(participacaoRepository, never()).save(any(Participacao.class));
        verify(timeRepository, never()).findAll();
    }

    @Test
    void gerarCalendario_quandoParticipacaoDeTimeSemJogadores_lancaIllegalArgumentException() {
        Temporada temporada = temporada(null, StatusTemporada.EM_ANDAMENTO);
        Time alpha = time(1L, "Alpha");
        Time bravo = time(2L, "Bravo");

        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        comParticipacoes(temporada, alpha, bravo);
        when(jogadorRepository.findByTimeId(1L)).thenReturn(elencoDoTime(1L));
        when(jogadorRepository.findByTimeId(2L)).thenReturn(List.of());

        assertThatThrownBy(() -> simulacaoService.gerarCalendario(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Times da temporada sem jogadores: Bravo");
        verify(partidaRepository, never()).saveAll(ArgumentMatchers.<Partida>anyList());
    }

    @Test
    void gerarCalendario_quandoParticipacoesEmNumeroImpar_lancaIllegalArgumentException() {
        Temporada temporada = temporada(null, StatusTemporada.EM_ANDAMENTO);

        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        comParticipacoes(temporada, time(1L, "Alpha"), time(2L, "Bravo"), time(3L, "Charlie"));
        comElencos();

        assertThatThrownBy(() -> simulacaoService.gerarCalendario(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("número par de times participantes. Encontrados: 3");
        verify(partidaRepository, never()).saveAll(ArgumentMatchers.<Partida>anyList());
    }

    @Test
    void gerarCalendario_quandoQuatroTimes_geraSeisRodadasComDuasPartidasCada() {
        Temporada temporada = temporada(null, StatusTemporada.EM_ANDAMENTO);

        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        comParticipacoes(temporada, time(1L, "Alpha"), time(2L, "Bravo"), time(3L, "Charlie"), time(4L, "Delta"));
        comElencos();

        simulacaoService.gerarCalendario(1L);

        verify(partidaRepository, times(2)).saveAll(partidasCaptor.capture());
        Map<Integer, Long> porRodada = partidasCaptor.getAllValues().get(0).stream()
                .collect(Collectors.groupingBy(Partida::getRodada, Collectors.counting()));
        assertThat(porRodada).containsOnlyKeys(1, 2, 3, 4, 5, 6);
        assertThat(porRodada.values()).containsOnly(2L);
    }

    @Test
    void gerarCalendario_quandoQuatroTimes_cadaParJogaUmaVezEmCadaMando() {
        Temporada temporada = temporada(null, StatusTemporada.EM_ANDAMENTO);

        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        comParticipacoes(temporada, time(1L, "Alpha"), time(2L, "Bravo"), time(3L, "Charlie"), time(4L, "Delta"));
        comElencos();

        simulacaoService.gerarCalendario(1L);

        verify(partidaRepository, times(2)).saveAll(partidasCaptor.capture());
        List<Partida> partidas = partidasCaptor.getAllValues().get(0);
        List<String> mandoDePartida = partidas.stream()
                .map(p -> p.getTimeMandante().getId() + "-" + p.getTimeVisitante().getId())
                .toList();
        // 4 times -> 12 pares ordenados distintos, sem jogo contra si mesmo
        assertThat(mandoDePartida).hasSize(12).doesNotHaveDuplicates();
        assertThat(partidas).allSatisfy(p ->
                assertThat(p.getTimeMandante().getId()).isNotEqualTo(p.getTimeVisitante().getId()));
    }

    @Test
    void gerarCalendario_quandoCalendarioCriado_definePrazoApenasNaRodada1EPublicaEvento() {
        Temporada temporada = temporada(null, StatusTemporada.EM_ANDAMENTO);

        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        comParticipacoes(temporada, time(1L, "Alpha"), time(2L, "Bravo"), time(3L, "Charlie"), time(4L, "Delta"));
        comElencos();

        simulacaoService.gerarCalendario(1L);

        verify(partidaRepository, times(2)).saveAll(partidasCaptor.capture());
        List<Partida> partidas = partidasCaptor.getAllValues().get(0);
        assertThat(partidas)
                .filteredOn(p -> p.getRodada() == 1)
                .isNotEmpty()
                .allSatisfy(p -> assertThat(p.getDataLimitePalpite()).isNotNull());
        assertThat(partidas)
                .filteredOn(p -> p.getRodada() > 1)
                .isNotEmpty()
                .allSatisfy(p -> assertThat(p.getDataLimitePalpite()).isNull());

        verify(eventPublisher).publishEvent(eventoCaptor.capture());
        PrazoPalpiteDefinidoEvent evento = eventoCaptor.getValue();
        assertThat(evento.temporadaId()).isEqualTo(1L);
        assertThat(evento.rodada()).isEqualTo(1);
        assertThat(evento.dataLimite()).isNotNull();
    }

    // ---------------------------------------------------------------- resetarCalendario

    @Test
    void resetarCalendario_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> simulacaoService.resetarCalendario(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("1");
        verify(partidaRepository, never()).deleteByTemporadaId(anyLong());
        verify(usuarioRepository, never()).resetarPontos();
    }

    @Test
    void resetarCalendario_quandoSucesso_apagaDependenciasAntesDasPartidas() {
        Temporada temporada = temporada(38, StatusTemporada.ENCERRADA);
        prepararRegeneracao(temporada);

        simulacaoService.resetarCalendario(1L);

        InOrder ordem = inOrder(palpiteRepository, eventoRepository, estatisticaRepository, partidaRepository);
        ordem.verify(palpiteRepository).deleteByTemporadaId(1L);
        ordem.verify(eventoRepository).deleteByTemporadaId(1L);
        ordem.verify(estatisticaRepository).deleteByTemporadaId(1L);
        ordem.verify(partidaRepository).deleteByTemporadaId(1L);
        ordem.verify(partidaRepository, atLeastOnce()).saveAll(ArgumentMatchers.<Partida>anyList());
    }

    @Test
    void resetarCalendario_quandoSucesso_retornaContagensERegeraCalendario() {
        Temporada temporada = temporada(38, StatusTemporada.ENCERRADA);
        when(palpiteRepository.deleteByTemporadaId(1L)).thenReturn(3);
        when(eventoRepository.deleteByTemporadaId(1L)).thenReturn(10);
        when(estatisticaRepository.deleteByTemporadaId(1L)).thenReturn(8);
        when(partidaRepository.deleteByTemporadaId(1L)).thenReturn(7);
        when(usuarioRepository.resetarPontos()).thenReturn(5);
        prepararRegeneracao(temporada);

        ResetCalendarioResponseDto resultado = simulacaoService.resetarCalendario(1L);

        assertThat(resultado.getTemporadaId()).isEqualTo(1L);
        assertThat(resultado.getPalpitesRemovidos()).isEqualTo(3);
        assertThat(resultado.getEventosRemovidos()).isEqualTo(10);
        assertThat(resultado.getEstatisticasRemovidas()).isEqualTo(8);
        assertThat(resultado.getPartidasRemovidas()).isEqualTo(7);
        assertThat(resultado.getUsuariosZerados()).isEqualTo(5);
        assertThat(resultado.getPartidasCriadas()).isEqualTo(12);
    }

    @Test
    void resetarCalendario_quandoSucesso_ajustaNumRodadasEStatusDaTemporada() {
        Temporada temporada = temporada(38, StatusTemporada.ENCERRADA);
        prepararRegeneracao(temporada);

        simulacaoService.resetarCalendario(1L);

        // 4 times -> 3 rodadas por turno -> 6 rodadas no total
        assertThat(temporada.getStatus()).isEqualTo(StatusTemporada.EM_ANDAMENTO);
        assertThat(temporada.getNumRodadas()).isEqualTo(6);
        verify(temporadaRepository, times(2)).save(temporada);
    }

    // ---------------------------------------------------------------- simularRodada

    @Test
    void simularRodada_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> simulacaoService.simularRodada(99L, 1))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("99");
        verifyNoInteractions(palpiteService, eventoRepository, estatisticaRepository);
    }

    @Test
    void simularRodada_quandoNaoHaPartidasAgendadas_lancaIllegalArgumentException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(38, StatusTemporada.EM_ANDAMENTO)));
        when(partidaRepository.findByTemporadaIdAndRodadaAndStatus(1L, 1, StatusPartida.AGENDADA))
                .thenReturn(List.of());

        assertThatThrownBy(() -> simulacaoService.simularRodada(1L, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Nenhuma partida agendada na rodada 1");
        verifyNoInteractions(palpiteService, eventoRepository);
    }

    @Test
    void simularRodada_quandoPrazoNaoDefinido_lancaIllegalArgumentException() {
        Partida semPrazo = partida(10L, 1, time(1L, "Alpha"), time(2L, "Bravo"), null);

        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(38, StatusTemporada.EM_ANDAMENTO)));
        when(partidaRepository.findByTemporadaIdAndRodadaAndStatus(1L, 1, StatusPartida.AGENDADA))
                .thenReturn(List.of(semPrazo));

        assertThatThrownBy(() -> simulacaoService.simularRodada(1L, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("após o prazo de palpites da rodada 1");
        verifyNoInteractions(palpiteService, eventoRepository);
    }

    @Test
    void simularRodada_quandoPrazoAindaNaoExpirou_lancaIllegalArgumentException() {
        Partida noPrazo = partida(10L, 1, time(1L, "Alpha"), time(2L, "Bravo"),
                LocalDateTime.now().plusHours(1));

        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(38, StatusTemporada.EM_ANDAMENTO)));
        when(partidaRepository.findByTemporadaIdAndRodadaAndStatus(1L, 1, StatusPartida.AGENDADA))
                .thenReturn(List.of(noPrazo));

        assertThatThrownBy(() -> simulacaoService.simularRodada(1L, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("após o prazo de palpites da rodada 1");
        verify(palpiteService, never()).avaliarRodada(anyLong(), ArgumentMatchers.any());
        verify(partidaRepository, never()).saveAll(ArgumentMatchers.<Partida>anyList());
    }

    @Test
    void simularRodada_quandoPrazoExpirado_finalizaPartidasESalvaPlacaresEEventos() {
        Partida partida = partida(10L, 1, time(1L, "Alpha"), time(2L, "Bravo"),
                LocalDateTime.now().minusMinutes(1));

        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(38, StatusTemporada.EM_ANDAMENTO)));
        when(partidaRepository.findByTemporadaIdAndRodadaAndStatus(1L, 1, StatusPartida.AGENDADA))
                .thenReturn(List.of(partida));
        comElencos();
        when(palpiteService.avaliarRodada(1L, 1)).thenReturn(new PalpiteService.AvaliacaoRodada(20, 50));

        simulacaoService.simularRodada(1L, 1);

        assertThat(partida.getStatus()).isEqualTo(StatusPartida.FINALIZADA);
        assertThat(partida.getGolsMandante()).isNotNull().isNotNegative();
        assertThat(partida.getGolsVisitante()).isNotNull().isNotNegative();

        verify(partidaRepository).saveAll(List.of(partida));
        verify(eventoRepository).saveAll(eventosCaptor.capture());
        List<EventoPartida> eventos = eventosCaptor.getValue();
        long golsRegistrados = eventos.stream().filter(e -> e.getTipo() == TipoEvento.GOLO).count();
        assertThat(golsRegistrados).isEqualTo(partida.getGolsMandante() + partida.getGolsVisitante());
        assertThat(eventos).allSatisfy(e -> {
            assertThat(e.getPartida()).isSameAs(partida);
            assertThat(e.getMinuto()).isBetween(1, 90);
        });
        verify(estatisticaRepository).saveAll(ArgumentMatchers.<EstatisticaJogador>anyCollection());
    }

    @Test
    void simularRodada_quandoPrazoExpirado_retornaContagensDeSimulacaoEPalpites() {
        Partida primeira = partida(10L, 1, time(1L, "Alpha"), time(2L, "Bravo"),
                LocalDateTime.now().minusMinutes(1));
        Partida segunda = partida(11L, 1, time(3L, "Charlie"), time(4L, "Delta"),
                LocalDateTime.now().minusMinutes(1));

        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(38, StatusTemporada.EM_ANDAMENTO)));
        when(partidaRepository.findByTemporadaIdAndRodadaAndStatus(1L, 1, StatusPartida.AGENDADA))
                .thenReturn(List.of(primeira, segunda));
        comElencos();
        when(palpiteService.avaliarRodada(1L, 1)).thenReturn(new PalpiteService.AvaliacaoRodada(20, 50));

        SimulacaoRodadaResponseDto resultado = simulacaoService.simularRodada(1L, 1);

        assertThat(resultado.getPartidasSimuladas()).isEqualTo(2);
        assertThat(resultado.getPalpitesAvaliados()).isEqualTo(20);
        assertThat(resultado.getPontosDistribuidos()).isEqualTo(50);
    }

    @Test
    void simularRodada_quandoExisteProximaRodada_definePrazoDaProximaRodadaEPublicaEvento() {
        Partida atual = partida(10L, 1, time(1L, "Alpha"), time(2L, "Bravo"),
                LocalDateTime.now().minusMinutes(1));
        Partida proxima = partida(20L, 2, time(1L, "Alpha"), time(3L, "Charlie"), null);

        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(38, StatusTemporada.EM_ANDAMENTO)));
        when(partidaRepository.findByTemporadaIdAndRodadaAndStatus(1L, 1, StatusPartida.AGENDADA))
                .thenReturn(List.of(atual));
        comElencos();
        when(palpiteService.avaliarRodada(1L, 1)).thenReturn(new PalpiteService.AvaliacaoRodada(20, 50));
        when(partidaRepository.findFirstByTemporadaIdAndStatusOrderByRodadaAsc(1L, StatusPartida.AGENDADA))
                .thenReturn(Optional.of(proxima));
        when(partidaRepository.findByTemporadaIdAndRodada(1L, 2)).thenReturn(List.of(proxima));

        simulacaoService.simularRodada(1L, 1);

        assertThat(proxima.getDataLimitePalpite()).isNotNull();
        verify(eventPublisher).publishEvent(eventoCaptor.capture());
        PrazoPalpiteDefinidoEvent evento = eventoCaptor.getValue();
        assertThat(evento.temporadaId()).isEqualTo(1L);
        assertThat(evento.rodada()).isEqualTo(2);
        assertThat(evento.dataLimite()).isEqualTo(proxima.getDataLimitePalpite());
    }

    @Test
    void simularRodada_quandoProximaPartidaNaoEhDaRodadaSeguinte_naoPublicaPrazo() {
        Partida atual = partida(10L, 1, time(1L, "Alpha"), time(2L, "Bravo"),
                LocalDateTime.now().minusMinutes(1));
        Partida rodadaDois = partida(30L, 3, time(1L, "Alpha"), time(3L, "Charlie"), null);

        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(38, StatusTemporada.EM_ANDAMENTO)));
        when(partidaRepository.findByTemporadaIdAndRodadaAndStatus(1L, 1, StatusPartida.AGENDADA))
                .thenReturn(List.of(atual));
        comElencos();
        when(palpiteService.avaliarRodada(1L, 1)).thenReturn(new PalpiteService.AvaliacaoRodada(20, 50));
        when(partidaRepository.findFirstByTemporadaIdAndStatusOrderByRodadaAsc(1L, StatusPartida.AGENDADA))
                .thenReturn(Optional.of(rodadaDois));

        simulacaoService.simularRodada(1L, 1);

        verify(eventPublisher, never()).publishEvent(any(PrazoPalpiteDefinidoEvent.class));
        verify(partidaRepository, never()).findByTemporadaIdAndRodada(any(), any());
        assertThat(rodadaDois.getDataLimitePalpite()).isNull();
    }

    // ---------------------------------------------------------------- helpers

    /**
     * Configura o cenário de regeneração: temporada existente, 4 times participantes com elenco
     * e um partidaRepository que "persiste" o que for salvo, para que a segunda leitura do
     * calendário (usada pelo reset para calcular numRodadas) enxergue as partidas criadas.
     */
    private void prepararRegeneracao(Temporada temporada) {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        comParticipacoes(temporada, time(1L, "Alpha"), time(2L, "Bravo"), time(3L, "Charlie"), time(4L, "Delta"));
        comElencos();
        when(partidaRepository.saveAll(ArgumentMatchers.<Partida>anyList())).thenAnswer(inv -> {
            List<Partida> lista = inv.getArgument(0);
            persistidas.addAll(lista);
            return lista;
        });
        when(partidaRepository.findByTemporadaId(1L)).thenAnswer(inv -> new ArrayList<>(persistidas));
    }

    private void comParticipacoes(Temporada temporada, Time... times) {
        List<Participacao> participacoes = new ArrayList<>();
        for (Time time : times) {
            participacoes.add(Participacao.builder().temporada(temporada).time(time).build());
        }
        when(participacaoRepository.findByTemporadaId(1L)).thenReturn(participacoes);
    }

    private void comElencos() {
        when(jogadorRepository.findByTimeId(anyLong())).thenAnswer(inv -> elencoDoTime(inv.getArgument(0)));
    }

    // Elenco com goleiro, 4 defensores, 4 meio-campistas e 2 atacantes (11 titulares possíveis)
    private List<Jogador> elencoDoTime(Long timeId) {
        List<Jogador> elenco = new ArrayList<>();
        elenco.add(jogador(timeId * 100, PosicaoJogador.GOLEIRO));
        for (int i = 1; i <= 4; i++) {
            elenco.add(jogador(timeId * 100 + i, PosicaoJogador.DEFESA));
        }
        for (int i = 5; i <= 8; i++) {
            elenco.add(jogador(timeId * 100 + i, PosicaoJogador.MEIO_CAMPO));
        }
        for (int i = 9; i <= 10; i++) {
            elenco.add(jogador(timeId * 100 + i, PosicaoJogador.ATACANTE));
        }
        return elenco;
    }

    private Jogador jogador(Long id, PosicaoJogador posicao) {
        return Jogador.builder().id(id).nome("Jogador " + id).posicao(posicao).build();
    }

    private Temporada temporada(Integer numRodadas, StatusTemporada status) {
        return Temporada.builder()
                .id(1L)
                .nome("2026")
                .numRodadas(numRodadas)
                .status(status)
                .dataInicio(LocalDate.of(2026, 1, 1))
                .dataFim(LocalDate.of(2026, 12, 31))
                .build();
    }

    private Time time(Long id, String nome) {
        return Time.builder().id(id).nome(nome).estadio("Estádio " + nome).build();
    }

    private Partida partida(Long id, int rodada, Time mandante, Time visitante, LocalDateTime limite) {
        return Partida.builder()
                .id(id)
                .rodada(rodada)
                .timeMandante(mandante)
                .timeVisitante(visitante)
                .status(StatusPartida.AGENDADA)
                .dataLimitePalpite(limite)
                .build();
    }
}
