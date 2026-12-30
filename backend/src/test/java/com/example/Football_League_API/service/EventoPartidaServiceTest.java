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

import java.util.ArrayList;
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

    private static final Long PARTIDA_ID = 10L;
    private static final Long JOGADOR_ID = 1L;
    private static final Long TEMPORADA_ID = 2L;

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
    private EventoPartidaService service;

    // ---------- create ----------

    @Test
    void create_quandoPartidaNaoExiste_lancaEntityNotFoundException() {
        when(partidaRepository.findById(PARTIDA_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(PARTIDA_ID, dtoGol()))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Partida não encontrada com ID: 10");

        verifyNoInteractions(eventoRepository, jogadorRepository, estatisticaRepository);
    }

    @Test
    void create_quandoJogadorNaoExiste_lancaEntityNotFoundExceptionSemSalvar() {
        when(partidaRepository.findById(PARTIDA_ID)).thenReturn(Optional.of(partida()));
        when(jogadorRepository.findById(JOGADOR_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(PARTIDA_ID, dtoGol()))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Jogador não encontrado com ID: 1");

        verify(eventoRepository, never()).save(any());
        verifyNoInteractions(estatisticaRepository);
    }

    @Test
    void create_quandoDadosValidos_salvaEventoComPartidaJogadorETemporada() {
        Partida partida = partida();
        Jogador jogador = jogador();
        stubPartidaEJogador(partida, jogador);
        stubEstatistica(estatistica(100L, jogador, 0, 0, 0, 0));
        when(eventoRepository.save(any(EventoPartida.class))).thenAnswer(inv -> inv.getArgument(0));

        service.create(PARTIDA_ID, dtoGol());

        ArgumentCaptor<EventoPartida> captor = ArgumentCaptor.forClass(EventoPartida.class);
        verify(eventoRepository).save(captor.capture());
        EventoPartida salvo = captor.getValue();
        assertThat(salvo.getPartida()).isSameAs(partida);
        assertThat(salvo.getJogador()).isSameAs(jogador);
        assertThat(salvo.getTemporada()).isSameAs(partida.getTemporada());
        assertThat(salvo.getTipo()).isEqualTo(TipoEvento.GOLO);
        assertThat(salvo.getMinuto()).isEqualTo(23);
        assertThat(salvo.getDescricao()).isEqualTo("Chute de fora da área");
    }

    @Test
    void create_quandoChamado_retornaDtoDoEventoSalvo() {
        EventoPartidaResponseDto dto = EventoPartidaResponseDto.builder().id(5L).build();
        Jogador jogador = jogador();
        stubPartidaEJogador(partida(), jogador);
        stubEstatistica(estatistica(100L, jogador, 0, 0, 0, 0));
        when(eventoRepository.save(any(EventoPartida.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(any(EventoPartida.class))).thenReturn(dto);

        EventoPartidaResponseDto resultado = service.create(PARTIDA_ID, dtoGol());

        assertThat(resultado).isSameAs(dto);
    }

    @Test
    void create_quandoTipoGolo_incrementaGolsDaEstatistica() {
        Jogador jogador = jogador();
        EstatisticaJogador stats = estatistica(100L, jogador, 0, 2, 0, 0);
        stubPartidaEJogador(partida(), jogador);
        stubEstatistica(stats);
        when(eventoRepository.save(any(EventoPartida.class))).thenAnswer(inv -> inv.getArgument(0));

        service.create(PARTIDA_ID, dtoComTipo(TipoEvento.GOLO));

        assertThat(stats.getGols()).isEqualTo(3);
        verify(estatisticaRepository).save(stats);
    }

    @Test
    void create_quandoTipoAssistencia_incrementaAssistencias() {
        Jogador jogador = jogador();
        EstatisticaJogador stats = estatistica(100L, jogador, 0, 0, 0, 0);
        stubPartidaEJogador(partida(), jogador);
        stubEstatistica(stats);
        when(eventoRepository.save(any(EventoPartida.class))).thenAnswer(inv -> inv.getArgument(0));

        service.create(PARTIDA_ID, dtoComTipo(TipoEvento.ASSISTENCIA));

        assertThat(stats.getAssistencias()).isEqualTo(1);
        assertThat(stats.getGols()).isZero();
    }

    @Test
    void create_quandoTipoCartaoAmarelo_incrementaCartoesAmarelos() {
        Jogador jogador = jogador();
        EstatisticaJogador stats = estatistica(100L, jogador, 0, 0, 0, 0);
        stubPartidaEJogador(partida(), jogador);
        stubEstatistica(stats);
        when(eventoRepository.save(any(EventoPartida.class))).thenAnswer(inv -> inv.getArgument(0));

        service.create(PARTIDA_ID, dtoComTipo(TipoEvento.CARTAO_AMARELO));

        assertThat(stats.getCartoesAmarelos()).isEqualTo(1);
        assertThat(stats.getCartoesVermelhos()).isZero();
    }

    @Test
    void create_quandoTipoCartaoVermelho_incrementaCartoesVermelhos() {
        Jogador jogador = jogador();
        EstatisticaJogador stats = estatistica(100L, jogador, 0, 0, 0, 0);
        stubPartidaEJogador(partida(), jogador);
        stubEstatistica(stats);
        when(eventoRepository.save(any(EventoPartida.class))).thenAnswer(inv -> inv.getArgument(0));

        service.create(PARTIDA_ID, dtoComTipo(TipoEvento.CARTAO_VERMELHO));

        assertThat(stats.getCartoesVermelhos()).isEqualTo(1);
        assertThat(stats.getCartoesAmarelos()).isZero();
    }

    @Test
    void create_quandoEstatisticaNaoExiste_criaEstatisticaComGolUnico() {
        Partida partida = partida();
        Jogador jogador = jogador();
        Temporada temporada = partida.getTemporada();
        stubPartidaEJogador(partida, jogador);
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.empty());
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.of(temporada));
        when(eventoRepository.save(any(EventoPartida.class))).thenAnswer(inv -> inv.getArgument(0));

        service.create(PARTIDA_ID, dtoComTipo(TipoEvento.GOLO));

        ArgumentCaptor<EstatisticaJogador> captor = ArgumentCaptor.forClass(EstatisticaJogador.class);
        verify(estatisticaRepository).save(captor.capture());
        EstatisticaJogador criada = captor.getValue();
        assertThat(criada.getJogador()).isSameAs(jogador);
        assertThat(criada.getTemporada()).isSameAs(temporada);
        assertThat(criada.getGols()).isEqualTo(1);
        assertThat(criada.getAssistencias()).isZero();
    }

    // ---------- findById / listagens ----------

    @Test
    void findById_quandoExiste_retornaDtoMapeado() {
        EventoPartida evento = evento(5L, TipoEvento.GOLO, jogador(), partida(), temporada());
        EventoPartidaResponseDto dto = EventoPartidaResponseDto.builder().id(5L).build();
        when(eventoRepository.findById(5L)).thenReturn(Optional.of(evento));
        when(mapper.toResponseDto(evento)).thenReturn(dto);

        EventoPartidaResponseDto resultado = service.findById(5L);

        assertThat(resultado).isSameAs(dto);
    }

    @Test
    void findById_quandoNaoExiste_lancaEntityNotFoundException() {
        when(eventoRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(9L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Evento não encontrado com ID: 9");
    }

    @Test
    void findByPartida_quandoHaEventos_retornaDtosNaOrdemDoRepositorio() {
        EventoPartida primeiro = evento(1L, TipoEvento.GOLO, jogador(), partida(), temporada());
        EventoPartida segundo = evento(2L, TipoEvento.CARTAO_AMARELO, jogador(), partida(), temporada());
        EventoPartidaResponseDto dtoPrimeiro = EventoPartidaResponseDto.builder().id(1L).build();
        EventoPartidaResponseDto dtoSegundo = EventoPartidaResponseDto.builder().id(2L).build();
        when(eventoRepository.findByPartidaId(PARTIDA_ID)).thenReturn(List.of(primeiro, segundo));
        when(mapper.toResponseDto(primeiro)).thenReturn(dtoPrimeiro);
        when(mapper.toResponseDto(segundo)).thenReturn(dtoSegundo);

        List<EventoPartidaResponseDto> resultado = service.findByPartida(PARTIDA_ID);

        assertThat(resultado).containsExactly(dtoPrimeiro, dtoSegundo);
    }

    @Test
    void findByPartida_quandoSemEventos_retornaListaVazia() {
        when(eventoRepository.findByPartidaId(PARTIDA_ID)).thenReturn(List.of());

        List<EventoPartidaResponseDto> resultado = service.findByPartida(PARTIDA_ID);

        assertThat(resultado).isEmpty();
    }

    @Test
    void findByJogadorAndTemporada_quandoHaEventos_retornaDtosMapeados() {
        EventoPartida evento = evento(3L, TipoEvento.ASSISTENCIA, jogador(), partida(), temporada());
        EventoPartidaResponseDto dto = EventoPartidaResponseDto.builder().id(3L).build();
        when(eventoRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID)).thenReturn(List.of(evento));
        when(mapper.toResponseDto(evento)).thenReturn(dto);

        List<EventoPartidaResponseDto> resultado = service.findByJogadorAndTemporada(JOGADOR_ID, TEMPORADA_ID);

        assertThat(resultado).containsExactly(dto);
    }

    // ---------- delete ----------

    @Test
    void delete_quandoEventoNaoExiste_lancaEntityNotFoundSemRemover() {
        when(eventoRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(5L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Evento não encontrado com ID: 5");

        verify(eventoRepository, never()).delete(any());
        verifyNoInteractions(estatisticaRepository);
    }

    @Test
    void delete_quandoEventoDeGol_removeEventoEDecrementaGols() {
        Jogador jogador = jogador();
        EventoPartida evento = evento(5L, TipoEvento.GOLO, jogador, partida(), temporada());
        EstatisticaJogador stats = estatistica(100L, jogador, 0, 3, 0, 0);
        when(eventoRepository.findById(5L)).thenReturn(Optional.of(evento));
        stubEstatistica(stats);

        service.delete(5L);

        verify(eventoRepository).delete(evento);
        assertThat(stats.getGols()).isEqualTo(2);
        verify(estatisticaRepository).save(stats);
    }

    @Test
    void delete_quandoEventoDeCartaoVermelho_decrementaCartoesVermelhos() {
        Jogador jogador = jogador();
        EventoPartida evento = evento(6L, TipoEvento.CARTAO_VERMELHO, jogador, partida(), temporada());
        EstatisticaJogador stats = estatistica(100L, jogador, 0, 0, 0, 2);
        when(eventoRepository.findById(6L)).thenReturn(Optional.of(evento));
        stubEstatistica(stats);

        service.delete(6L);

        assertThat(stats.getCartoesVermelhos()).isEqualTo(1);
        assertThat(stats.getCartoesAmarelos()).isZero();
    }

    @Test
    void delete_quandoContadorJaZerado_naoDeixaValorNegativo() {
        Jogador jogador = jogador();
        EventoPartida evento = evento(7L, TipoEvento.GOLO, jogador, partida(), temporada());
        EstatisticaJogador stats = estatistica(100L, jogador, 0, 0, 0, 0);
        when(eventoRepository.findById(7L)).thenReturn(Optional.of(evento));
        stubEstatistica(stats);

        service.delete(7L);

        assertThat(stats.getGols()).isZero();
    }

    @Test
    void delete_quandoEstatisticaNaoExiste_removeEventoSemSalvarEstatistica() {
        EventoPartida evento = evento(8L, TipoEvento.GOLO, jogador(), partida(), temporada());
        when(eventoRepository.findById(8L)).thenReturn(Optional.of(evento));
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.empty());

        service.delete(8L);

        verify(eventoRepository).delete(evento);
        verify(estatisticaRepository, never()).save(any());
    }

    // ---------- deletarEventosPorPartida ----------

    @Test
    void deletarEventosPorPartida_quandoHaEventos_removeEstatisticasEDeletaTodosOsEventos() {
        Jogador goleador = jogador(1L);
        Jogador disciplinado = jogador(2L);
        EventoPartida gol = evento(1L, TipoEvento.GOLO, goleador, partida(), temporada());
        EventoPartida amarelo = evento(2L, TipoEvento.CARTAO_AMARELO, disciplinado, partida(), temporada());
        EstatisticaJogador statsGol = estatistica(100L, goleador, 0, 2, 0, 0);
        EstatisticaJogador statsAmarelo = estatistica(101L, disciplinado, 0, 0, 1, 0);
        List<EventoPartida> eventos = List.of(gol, amarelo);
        when(eventoRepository.findByPartidaId(PARTIDA_ID)).thenReturn(eventos);
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(1L, TEMPORADA_ID)).thenReturn(Optional.of(statsGol));
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(2L, TEMPORADA_ID)).thenReturn(Optional.of(statsAmarelo));

        service.deletarEventosPorPartida(PARTIDA_ID);

        assertThat(statsGol.getGols()).isEqualTo(1);
        assertThat(statsAmarelo.getCartoesAmarelos()).isZero();
        verify(eventoRepository).deleteAll(eventos);
    }

    @Test
    void deletarEventosPorPartida_quandoSemEventos_naoAlteraEstatisticas() {
        when(eventoRepository.findByPartidaId(PARTIDA_ID)).thenReturn(new ArrayList<>());

        service.deletarEventosPorPartida(PARTIDA_ID);

        verifyNoInteractions(estatisticaRepository);
        verify(eventoRepository).deleteAll(new ArrayList<>());
    }

    // ---------- helpers ----------

    private void stubPartidaEJogador(Partida partida, Jogador jogador) {
        when(partidaRepository.findById(PARTIDA_ID)).thenReturn(Optional.of(partida));
        when(jogadorRepository.findById(JOGADOR_ID)).thenReturn(Optional.of(jogador));
    }

    private void stubEstatistica(EstatisticaJogador stats) {
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.of(stats));
    }

    private EventoPartidaRequestDto dtoGol() {
        return dtoComTipo(TipoEvento.GOLO);
    }

    private EventoPartidaRequestDto dtoComTipo(TipoEvento tipo) {
        return EventoPartidaRequestDto.builder()
                .jogadorId(JOGADOR_ID)
                .tipo(tipo)
                .minuto(23)
                .descricao("Chute de fora da área")
                .build();
    }

    private Jogador jogador() {
        return jogador(JOGADOR_ID);
    }

    private Jogador jogador(Long id) {
        return Jogador.builder().id(id).nome("Jogador " + id).build();
    }

    private Temporada temporada() {
        return Temporada.builder().id(TEMPORADA_ID).nome("2026").build();
    }

    private Partida partida() {
        return Partida.builder().id(PARTIDA_ID).temporada(temporada()).rodada(1).build();
    }

    private EventoPartida evento(Long id, TipoEvento tipo, Jogador jogador, Partida partida, Temporada temporada) {
        return EventoPartida.builder()
                .id(id)
                .tipo(tipo)
                .jogador(jogador)
                .partida(partida)
                .temporada(temporada)
                .minuto(10)
                .build();
    }

    private EstatisticaJogador estatistica(Long id, Jogador jogador, int jogos, int gols,
                                           int cartoesAmarelos, int cartoesVermelhos) {
        return EstatisticaJogador.builder()
                .id(id)
                .jogador(jogador)
                .temporada(temporada())
                .jogos(jogos)
                .gols(gols)
                .assistencias(0)
                .cartoesAmarelos(cartoesAmarelos)
                .cartoesVermelhos(cartoesVermelhos)
                .build();
    }
}
