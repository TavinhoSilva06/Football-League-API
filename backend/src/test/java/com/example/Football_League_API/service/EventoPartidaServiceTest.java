package com.example.Football_League_API.service;

import com.example.Football_League_API.dto.request.EventoPartidaRequestDto;
import com.example.Football_League_API.dto.response.EventoPartidaResponseDto;
import com.example.Football_League_API.entity.EstatisticaJogador;
import com.example.Football_League_API.entity.EventoPartida;
import com.example.Football_League_API.entity.Jogador;
import com.example.Football_League_API.entity.Partida;
import com.example.Football_League_API.entity.Temporada;
import com.example.Football_League_API.enu.TipoEvento;
import com.example.Football_League_API.exception.EntityNotFoundException;
import com.example.Football_League_API.mapper.EventoPartidaMapper;
import com.example.Football_League_API.repository.EstatisticaJogadorRepository;
import com.example.Football_League_API.repository.EventoPartidaRepository;
import com.example.Football_League_API.repository.JogadorRepository;
import com.example.Football_League_API.repository.PartidaRepository;
import com.example.Football_League_API.repository.TemporadaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventoPartidaServiceTest {

    @Mock
    private EventoPartidaRepository eventoRepository;

    @Mock
    private PartidaRepository partidaRepository;

    @Mock
    private JogadorRepository jogadorRepository;

    @Mock
    private TemporadaRepository temporadaRepository;

    @Mock
    private EstatisticaJogadorRepository estatisticaRepository;

    @Mock
    private EventoPartidaMapper mapper;

    @InjectMocks
    private EventoPartidaService eventoPartidaService;

    private static final Long PARTIDA_ID = 10L;
    private static final Long JOGADOR_ID = 1L;
    private static final Long TEMPORADA_ID = 2L;
    private static final Long EVENTO_ID = 100L;

    // ---------- create ----------

    @Test
    void create_quandoPartidaNaoExiste_lancaEntityNotFoundException() {
        when(partidaRepository.findById(PARTIDA_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventoPartidaService.create(PARTIDA_ID, requestDto(TipoEvento.GOLO)))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Partida não encontrada");

        verifyNoInteractions(jogadorRepository, eventoRepository, estatisticaRepository);
    }

    @Test
    void create_quandoJogadorNaoExiste_lancaEntityNotFoundException() {
        when(partidaRepository.findById(PARTIDA_ID)).thenReturn(Optional.of(partida()));
        when(jogadorRepository.findById(JOGADOR_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventoPartidaService.create(PARTIDA_ID, requestDto(TipoEvento.GOLO)))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Jogador não encontrado");

        verify(eventoRepository, never()).save(any());
        verifyNoInteractions(estatisticaRepository);
    }

    @Test
    void create_quandoDadosValidos_salvaEventoComPartidaJogadorETemporada() {
        Partida partida = partida();
        Jogador jogador = jogador();
        stubCreateBase(partida, jogador);
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.of(estatistica(jogador, temporada(), 0, 0, 0, 0)));

        eventoPartidaService.create(PARTIDA_ID, requestDto(TipoEvento.GOLO));

        ArgumentCaptor<EventoPartida> salvo = ArgumentCaptor.forClass(EventoPartida.class);
        verify(eventoRepository).save(salvo.capture());
        EventoPartida evento = salvo.getValue();
        assertThat(evento.getPartida()).isSameAs(partida);
        assertThat(evento.getJogador()).isSameAs(jogador);
        assertThat(evento.getTemporada()).isSameAs(partida.getTemporada());
        assertThat(evento.getTipo()).isEqualTo(TipoEvento.GOLO);
        assertThat(evento.getMinuto()).isEqualTo(23);
        assertThat(evento.getDescricao()).isEqualTo("Gol de cabeça");
    }

    @Test
    void create_quandoTipoGolo_incrementaGolsDaEstatistica() {
        Jogador jogador = jogador();
        EstatisticaJogador stats = estatistica(jogador, temporada(), 0, 2, 0, 0);
        stubCreateBase(partida(), jogador);
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.of(stats));

        eventoPartidaService.create(PARTIDA_ID, requestDto(TipoEvento.GOLO));

        assertThat(stats.getGols()).isEqualTo(3);
        verify(estatisticaRepository).save(stats);
    }

    @Test
    void create_quandoTipoAssistencia_incrementaAssistencias() {
        Jogador jogador = jogador();
        EstatisticaJogador stats = estatistica(jogador, temporada(), 0, 0, 1, 0);
        stubCreateBase(partida(), jogador);
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.of(stats));

        eventoPartidaService.create(PARTIDA_ID, requestDto(TipoEvento.ASSISTENCIA));

        assertThat(stats.getAssistencias()).isEqualTo(2);
        assertThat(stats.getGols()).isZero();
    }

    @Test
    void create_quandoTipoCartaoAmarelo_incrementaCartoesAmarelos() {
        Jogador jogador = jogador();
        EstatisticaJogador stats = estatistica(jogador, temporada(), 0, 0, 0, 0);
        stubCreateBase(partida(), jogador);
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.of(stats));

        eventoPartidaService.create(PARTIDA_ID, requestDto(TipoEvento.CARTAO_AMARELO));

        assertThat(stats.getCartoesAmarelos()).isEqualTo(1);
        assertThat(stats.getCartoesVermelhos()).isZero();
    }

    @Test
    void create_quandoTipoCartaoVermelho_incrementaCartoesVermelhos() {
        Jogador jogador = jogador();
        EstatisticaJogador stats = estatistica(jogador, temporada(), 0, 0, 0, 0);
        stubCreateBase(partida(), jogador);
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.of(stats));

        eventoPartidaService.create(PARTIDA_ID, requestDto(TipoEvento.CARTAO_VERMELHO));

        assertThat(stats.getCartoesVermelhos()).isEqualTo(1);
        assertThat(stats.getCartoesAmarelos()).isZero();
    }

    @Test
    void create_quandoEstatisticaNaoExiste_criaEstatisticaComGolUnico() {
        Jogador jogador = jogador();
        Temporada temporada = temporada();
        stubCreateBase(partida(), jogador);
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.empty());
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.of(temporada));

        eventoPartidaService.create(PARTIDA_ID, requestDto(TipoEvento.GOLO));

        ArgumentCaptor<EstatisticaJogador> salva = ArgumentCaptor.forClass(EstatisticaJogador.class);
        verify(estatisticaRepository).save(salva.capture());
        EstatisticaJogador criada = salva.getValue();
        assertThat(criada.getJogador()).isSameAs(jogador);
        assertThat(criada.getTemporada()).isSameAs(temporada);
        assertThat(criada.getGols()).isEqualTo(1);
        assertThat(criada.getAssistencias()).isZero();
    }

    @Test
    void create_quandoChamado_retornaDtoDoEventoSalvo() {
        EventoPartidaResponseDto esperado = EventoPartidaResponseDto.builder().id(EVENTO_ID).build();
        Jogador jogador = jogador();
        stubCreateBase(partida(), jogador);
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.of(estatistica(jogador, temporada(), 0, 0, 0, 0)));
        when(mapper.toResponseDto(any(EventoPartida.class))).thenReturn(esperado);

        EventoPartidaResponseDto resultado = eventoPartidaService.create(PARTIDA_ID, requestDto(TipoEvento.GOLO));

        assertThat(resultado).isSameAs(esperado);
    }

    // ---------- findById ----------

    @Test
    void findById_quandoExiste_retornaDtoMapeado() {
        EventoPartida evento = evento(TipoEvento.GOLO);
        EventoPartidaResponseDto esperado = EventoPartidaResponseDto.builder().id(EVENTO_ID).build();
        when(eventoRepository.findById(EVENTO_ID)).thenReturn(Optional.of(evento));
        when(mapper.toResponseDto(evento)).thenReturn(esperado);

        EventoPartidaResponseDto resultado = eventoPartidaService.findById(EVENTO_ID);

        assertThat(resultado).isSameAs(esperado);
    }

    @Test
    void findById_quandoNaoExiste_lancaEntityNotFoundException() {
        when(eventoRepository.findById(EVENTO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventoPartidaService.findById(EVENTO_ID))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Evento não encontrado com ID: " + EVENTO_ID);
    }

    // ---------- findByPartida / findByJogadorAndTemporada ----------

    @Test
    void findByPartida_quandoHaEventos_retornaDtosNaOrdemDoRepositorio() {
        EventoPartida gol = evento(TipoEvento.GOLO);
        EventoPartida cartao = evento(TipoEvento.CARTAO_AMARELO);
        EventoPartidaResponseDto dtoGol = EventoPartidaResponseDto.builder().id(1L).build();
        EventoPartidaResponseDto dtoCartao = EventoPartidaResponseDto.builder().id(2L).build();
        when(eventoRepository.findByPartidaId(PARTIDA_ID)).thenReturn(List.of(gol, cartao));
        when(mapper.toResponseDto(gol)).thenReturn(dtoGol);
        when(mapper.toResponseDto(cartao)).thenReturn(dtoCartao);

        List<EventoPartidaResponseDto> resultado = eventoPartidaService.findByPartida(PARTIDA_ID);

        assertThat(resultado).containsExactly(dtoGol, dtoCartao);
    }

    @Test
    void findByPartida_quandoSemEventos_retornaListaVazia() {
        when(eventoRepository.findByPartidaId(PARTIDA_ID)).thenReturn(List.of());

        List<EventoPartidaResponseDto> resultado = eventoPartidaService.findByPartida(PARTIDA_ID);

        assertThat(resultado).isEmpty();
    }

    @Test
    void findByJogadorAndTemporada_quandoHaEventos_retornaDtosMapeados() {
        EventoPartida gol = evento(TipoEvento.GOLO);
        EventoPartidaResponseDto dto = EventoPartidaResponseDto.builder().id(1L).build();
        when(eventoRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID)).thenReturn(List.of(gol));
        when(mapper.toResponseDto(gol)).thenReturn(dto);

        List<EventoPartidaResponseDto> resultado =
                eventoPartidaService.findByJogadorAndTemporada(JOGADOR_ID, TEMPORADA_ID);

        assertThat(resultado).containsExactly(dto);
    }

    // ---------- delete ----------

    @Test
    void delete_quandoEventoNaoExiste_lancaEntityNotFoundException() {
        when(eventoRepository.findById(EVENTO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> eventoPartidaService.delete(EVENTO_ID))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Evento não encontrado");

        verify(eventoRepository, never()).delete(any());
        verifyNoInteractions(estatisticaRepository);
    }

    @Test
    void delete_quandoEventoDeGol_removeEventoEDecrementaGols() {
        EventoPartida gol = evento(TipoEvento.GOLO);
        EstatisticaJogador stats = estatistica(gol.getJogador(), gol.getTemporada(), 0, 3, 0, 0);
        when(eventoRepository.findById(EVENTO_ID)).thenReturn(Optional.of(gol));
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.of(stats));

        eventoPartidaService.delete(EVENTO_ID);

        verify(eventoRepository).delete(gol);
        assertThat(stats.getGols()).isEqualTo(2);
        verify(estatisticaRepository).save(stats);
    }

    @Test
    void delete_quandoEventoDeCartaoVermelho_decrementaCartoesVermelhos() {
        EventoPartida cartao = evento(TipoEvento.CARTAO_VERMELHO);
        EstatisticaJogador stats = estatistica(cartao.getJogador(), cartao.getTemporada(), 0, 0, 0, 1);
        when(eventoRepository.findById(EVENTO_ID)).thenReturn(Optional.of(cartao));
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.of(stats));

        eventoPartidaService.delete(EVENTO_ID);

        assertThat(stats.getCartoesVermelhos()).isZero();
    }

    @Test
    void delete_quandoContadorJaZerado_naoDeixaValorNegativo() {
        EventoPartida gol = evento(TipoEvento.GOLO);
        EstatisticaJogador stats = estatistica(gol.getJogador(), gol.getTemporada(), 0, 0, 0, 0);
        when(eventoRepository.findById(EVENTO_ID)).thenReturn(Optional.of(gol));
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.of(stats));

        eventoPartidaService.delete(EVENTO_ID);

        assertThat(stats.getGols()).isZero();
    }

    @Test
    void delete_quandoEstatisticaNaoExiste_removeEventoSemSalvarEstatistica() {
        EventoPartida gol = evento(TipoEvento.GOLO);
        when(eventoRepository.findById(EVENTO_ID)).thenReturn(Optional.of(gol));
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.empty());

        eventoPartidaService.delete(EVENTO_ID);

        verify(eventoRepository).delete(gol);
        verify(estatisticaRepository, never()).save(any());
    }

    // ---------- deletarEventosPorPartida ----------

    @Test
    void deletarEventosPorPartida_quandoHaEventos_removeEstatisticasEDeletaTodosOsEventos() {
        EventoPartida gol = evento(TipoEvento.GOLO);
        EventoPartida amarelo = evento(TipoEvento.CARTAO_AMARELO);
        List<EventoPartida> eventos = List.of(gol, amarelo);
        EstatisticaJogador stats = estatistica(gol.getJogador(), gol.getTemporada(), 0, 2, 0, 0);
        stats.setCartoesAmarelos(1);
        when(eventoRepository.findByPartidaId(PARTIDA_ID)).thenReturn(eventos);
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.of(stats));

        eventoPartidaService.deletarEventosPorPartida(PARTIDA_ID);

        assertThat(stats.getGols()).isEqualTo(1);
        assertThat(stats.getCartoesAmarelos()).isZero();
        verify(eventoRepository).deleteAll(eventos);
    }

    @Test
    void deletarEventosPorPartida_quandoSemEventos_naoAlteraEstatisticas() {
        when(eventoRepository.findByPartidaId(PARTIDA_ID)).thenReturn(List.of());

        eventoPartidaService.deletarEventosPorPartida(PARTIDA_ID);

        verifyNoInteractions(estatisticaRepository);
        verify(eventoRepository).deleteAll(List.of());
    }

    // ---------- auxiliares ----------

    /** Stubs comuns a create: partida e jogador existem e o save devolve a própria entidade. */
    private void stubCreateBase(Partida partida, Jogador jogador) {
        when(partidaRepository.findById(PARTIDA_ID)).thenReturn(Optional.of(partida));
        when(jogadorRepository.findById(JOGADOR_ID)).thenReturn(Optional.of(jogador));
        when(eventoRepository.save(any(EventoPartida.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private EventoPartidaRequestDto requestDto(TipoEvento tipo) {
        return EventoPartidaRequestDto.builder()
                .jogadorId(JOGADOR_ID)
                .tipo(tipo)
                .minuto(23)
                .descricao("Gol de cabeça")
                .build();
    }

    private Temporada temporada() {
        return Temporada.builder().id(TEMPORADA_ID).nome("2026").build();
    }

    private Jogador jogador() {
        return Jogador.builder().id(JOGADOR_ID).nome("Pedro").build();
    }

    private Partida partida() {
        return Partida.builder().id(PARTIDA_ID).temporada(temporada()).rodada(1).build();
    }

    private EventoPartida evento(TipoEvento tipo) {
        return EventoPartida.builder()
                .id(EVENTO_ID)
                .partida(partida())
                .jogador(jogador())
                .temporada(temporada())
                .tipo(tipo)
                .minuto(10)
                .build();
    }

    private EstatisticaJogador estatistica(Jogador jogador, Temporada temporada,
                                           int jogos, int gols, int assistencias, int cartoesVermelhos) {
        return EstatisticaJogador.builder()
                .jogador(jogador)
                .temporada(temporada)
                .jogos(jogos)
                .gols(gols)
                .assistencias(assistencias)
                .cartoesAmarelos(0)
                .cartoesVermelhos(cartoesVermelhos)
                .build();
    }
}
