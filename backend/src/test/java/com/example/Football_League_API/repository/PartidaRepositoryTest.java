package com.example.Football_League_API.repository;

import com.example.Football_League_API.entity.Partida;
import com.example.Football_League_API.enu.StatusPartida;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PartidaRepositoryTest {

    @Mock
    private PartidaRepository partidaRepository;

    @Test
    void findByTemporadaId_quandoExistem_retornaLista() {
        Partida partida = Partida.builder().id(1L).rodada(1).build();
        when(partidaRepository.findByTemporadaId(10L)).thenReturn(List.of(partida));

        List<Partida> resultado = partidaRepository.findByTemporadaId(10L);

        assertThat(resultado).containsExactly(partida);
        verify(partidaRepository).findByTemporadaId(10L);
    }

    @Test
    void findFirstByTemporadaIdAndStatusOrderByRodadaAsc_quandoExiste_retornaPrimeiraPartida() {
        Partida partida = Partida.builder().id(1L).rodada(1).status(StatusPartida.AGENDADA).build();
        when(partidaRepository.findFirstByTemporadaIdAndStatusOrderByRodadaAsc(10L, StatusPartida.AGENDADA))
                .thenReturn(Optional.of(partida));

        Optional<Partida> resultado = partidaRepository.findFirstByTemporadaIdAndStatusOrderByRodadaAsc(10L, StatusPartida.AGENDADA);

        assertThat(resultado).contains(partida);
        verify(partidaRepository).findFirstByTemporadaIdAndStatusOrderByRodadaAsc(10L, StatusPartida.AGENDADA);
    }

    @Test
    void findFirstByTemporadaIdAndStatusAndDataLimitePalpiteNotNullOrderByRodadaAsc_quandoNaoExiste_retornaVazio() {
        when(partidaRepository.findFirstByTemporadaIdAndStatusAndDataLimitePalpiteNotNullOrderByRodadaAsc(10L, StatusPartida.AGENDADA))
                .thenReturn(Optional.empty());

        Optional<Partida> resultado = partidaRepository
                .findFirstByTemporadaIdAndStatusAndDataLimitePalpiteNotNullOrderByRodadaAsc(10L, StatusPartida.AGENDADA);

        assertThat(resultado).isEmpty();
        verify(partidaRepository).findFirstByTemporadaIdAndStatusAndDataLimitePalpiteNotNullOrderByRodadaAsc(10L, StatusPartida.AGENDADA);
    }

    @Test
    void findTemporadaIdsComPrazoExpirado_quandoExistem_retornaIdsDasTemporadas() {
        LocalDateTime limite = LocalDateTime.of(2022, 5, 1, 12, 0);
        when(partidaRepository.findTemporadaIdsComPrazoExpirado(StatusPartida.AGENDADA, limite)).thenReturn(List.of(10L, 11L));

        List<Long> resultado = partidaRepository.findTemporadaIdsComPrazoExpirado(StatusPartida.AGENDADA, limite);

        assertThat(resultado).containsExactly(10L, 11L);
        verify(partidaRepository).findTemporadaIdsComPrazoExpirado(StatusPartida.AGENDADA, limite);
    }

    @Test
    void findByTemporadaIdAndRodada_quandoExistem_retornaLista() {
        Partida partida = Partida.builder().id(1L).rodada(5).build();
        when(partidaRepository.findByTemporadaIdAndRodada(10L, 5)).thenReturn(List.of(partida));

        List<Partida> resultado = partidaRepository.findByTemporadaIdAndRodada(10L, 5);

        assertThat(resultado).containsExactly(partida);
        verify(partidaRepository).findByTemporadaIdAndRodada(10L, 5);
    }

    @Test
    void findByTemporadaIdAndStatus_quandoNaoExistem_retornaListaVazia() {
        when(partidaRepository.findByTemporadaIdAndStatus(10L, StatusPartida.FINALIZADA)).thenReturn(List.of());

        List<Partida> resultado = partidaRepository.findByTemporadaIdAndStatus(10L, StatusPartida.FINALIZADA);

        assertThat(resultado).isEmpty();
        verify(partidaRepository).findByTemporadaIdAndStatus(10L, StatusPartida.FINALIZADA);
    }

    @Test
    void findByTemporadaIdAndRodadaAndStatus_quandoExistem_retornaLista() {
        Partida partida = Partida.builder().id(1L).rodada(5).status(StatusPartida.FINALIZADA).build();
        when(partidaRepository.findByTemporadaIdAndRodadaAndStatus(10L, 5, StatusPartida.FINALIZADA))
                .thenReturn(List.of(partida));

        List<Partida> resultado = partidaRepository.findByTemporadaIdAndRodadaAndStatus(10L, 5, StatusPartida.FINALIZADA);

        assertThat(resultado).containsExactly(partida);
        verify(partidaRepository).findByTemporadaIdAndRodadaAndStatus(10L, 5, StatusPartida.FINALIZADA);
    }

    @Test
    void deleteByTemporadaId_quandoExistem_retornaQuantidadeRemovida() {
        when(partidaRepository.deleteByTemporadaId(10L)).thenReturn(38);

        int removidas = partidaRepository.deleteByTemporadaId(10L);

        assertThat(removidas).isEqualTo(38);
        verify(partidaRepository).deleteByTemporadaId(10L);
    }

    @Test
    void findByTimeMandanteIdOrTimeVisitanteId_quandoExistem_retornaLista() {
        Partida partida = Partida.builder().id(1L).build();
        when(partidaRepository.findByTimeMandanteIdOrTimeVisitanteId(3L, 3L)).thenReturn(List.of(partida));

        List<Partida> resultado = partidaRepository.findByTimeMandanteIdOrTimeVisitanteId(3L, 3L);

        assertThat(resultado).containsExactly(partida);
        verify(partidaRepository).findByTimeMandanteIdOrTimeVisitanteId(3L, 3L);
    }

    @Test
    void findByTimeMandanteIdAndTemporadaId_quandoNaoExistem_retornaListaVazia() {
        when(partidaRepository.findByTimeMandanteIdAndTemporadaId(3L, 10L)).thenReturn(List.of());

        List<Partida> resultado = partidaRepository.findByTimeMandanteIdAndTemporadaId(3L, 10L);

        assertThat(resultado).isEmpty();
        verify(partidaRepository).findByTimeMandanteIdAndTemporadaId(3L, 10L);
    }

    @Test
    void findByTimeVisitanteIdAndTemporadaId_quandoExistem_retornaLista() {
        Partida partida = Partida.builder().id(2L).build();
        when(partidaRepository.findByTimeVisitanteIdAndTemporadaId(4L, 10L)).thenReturn(List.of(partida));

        List<Partida> resultado = partidaRepository.findByTimeVisitanteIdAndTemporadaId(4L, 10L);

        assertThat(resultado).containsExactly(partida);
        verify(partidaRepository).findByTimeVisitanteIdAndTemporadaId(4L, 10L);
    }
}
