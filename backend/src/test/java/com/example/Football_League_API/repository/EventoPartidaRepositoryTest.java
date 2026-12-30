package com.example.Football_League_API.repository;

import com.example.Football_League_API.entity.EventoPartida;
import com.example.Football_League_API.enu.TipoEvento;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventoPartidaRepositoryTest {

    @Mock
    private EventoPartidaRepository eventoPartidaRepository;

    @Test
    void findByPartidaId_quandoExistemEventos_retornaLista() {
        EventoPartida gol = EventoPartida.builder().id(1L).tipo(TipoEvento.GOLO).minuto(12).build();
        when(eventoPartidaRepository.findByPartidaId(7L)).thenReturn(List.of(gol));

        List<EventoPartida> resultado = eventoPartidaRepository.findByPartidaId(7L);

        assertThat(resultado).containsExactly(gol);
        verify(eventoPartidaRepository).findByPartidaId(7L);
    }

    @Test
    void findByPartidaId_quandoNaoExistemEventos_retornaListaVazia() {
        when(eventoPartidaRepository.findByPartidaId(99L)).thenReturn(List.of());

        List<EventoPartida> resultado = eventoPartidaRepository.findByPartidaId(99L);

        assertThat(resultado).isEmpty();
        verify(eventoPartidaRepository).findByPartidaId(99L);
    }

    @Test
    void deleteByTemporadaId_quandoExistem_retornaQuantidadeRemovida() {
        when(eventoPartidaRepository.deleteByTemporadaId(10L)).thenReturn(4);

        int removidos = eventoPartidaRepository.deleteByTemporadaId(10L);

        assertThat(removidos).isEqualTo(4);
        verify(eventoPartidaRepository).deleteByTemporadaId(10L);
    }

    @Test
    void findByJogadorIdAndTemporadaId_quandoExistem_retornaLista() {
        EventoPartida gol = EventoPartida.builder().id(1L).tipo(TipoEvento.GOLO).build();
        when(eventoPartidaRepository.findByJogadorIdAndTemporadaId(5L, 10L)).thenReturn(List.of(gol));

        List<EventoPartida> resultado = eventoPartidaRepository.findByJogadorIdAndTemporadaId(5L, 10L);

        assertThat(resultado).containsExactly(gol);
        verify(eventoPartidaRepository).findByJogadorIdAndTemporadaId(5L, 10L);
    }

    @Test
    void findByTemporadaIdAndTipo_quandoExistem_retornaLista() {
        EventoPartida cartao = EventoPartida.builder().id(2L).tipo(TipoEvento.CARTAO_AMARELO).build();
        when(eventoPartidaRepository.findByTemporadaIdAndTipo(10L, TipoEvento.CARTAO_AMARELO)).thenReturn(List.of(cartao));

        List<EventoPartida> resultado = eventoPartidaRepository.findByTemporadaIdAndTipo(10L, TipoEvento.CARTAO_AMARELO);

        assertThat(resultado).containsExactly(cartao);
        verify(eventoPartidaRepository).findByTemporadaIdAndTipo(10L, TipoEvento.CARTAO_AMARELO);
    }

    @Test
    void findByJogadorIdAndTemporadaIdAndTipo_quandoNaoExistem_retornaListaVazia() {
        when(eventoPartidaRepository.findByJogadorIdAndTemporadaIdAndTipo(5L, 10L, TipoEvento.GOLO)).thenReturn(List.of());

        List<EventoPartida> resultado = eventoPartidaRepository.findByJogadorIdAndTemporadaIdAndTipo(5L, 10L, TipoEvento.GOLO);

        assertThat(resultado).isEmpty();
        verify(eventoPartidaRepository).findByJogadorIdAndTemporadaIdAndTipo(5L, 10L, TipoEvento.GOLO);
    }
}
