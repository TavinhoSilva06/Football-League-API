package com.example.Football_League_API.repository;

import com.example.Football_League_API.entity.Palpite;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PalpiteRepositoryTest {

    @Mock
    private PalpiteRepository palpiteRepository;

    @Test
    void findByUsuarioIdAndPartidaId_quandoExiste_retornaPalpite() {
        Palpite palpite = Palpite.builder().id(1L).golsMandante(2).golsVisitante(1).build();
        when(palpiteRepository.findByUsuarioIdAndPartidaId(3L, 7L)).thenReturn(Optional.of(palpite));

        Optional<Palpite> resultado = palpiteRepository.findByUsuarioIdAndPartidaId(3L, 7L);

        assertThat(resultado).contains(palpite);
        verify(palpiteRepository).findByUsuarioIdAndPartidaId(3L, 7L);
    }

    @Test
    void findByUsuarioIdAndPartidaId_quandoNaoExiste_retornaVazio() {
        when(palpiteRepository.findByUsuarioIdAndPartidaId(3L, 99L)).thenReturn(Optional.empty());

        Optional<Palpite> resultado = palpiteRepository.findByUsuarioIdAndPartidaId(3L, 99L);

        assertThat(resultado).isEmpty();
        verify(palpiteRepository).findByUsuarioIdAndPartidaId(3L, 99L);
    }

    @Test
    void deleteByTemporadaId_quandoExistem_retornaQuantidadeRemovida() {
        when(palpiteRepository.deleteByTemporadaId(10L)).thenReturn(6);

        int removidos = palpiteRepository.deleteByTemporadaId(10L);

        assertThat(removidos).isEqualTo(6);
        verify(palpiteRepository).deleteByTemporadaId(10L);
    }

    @Test
    void findByPartidaId_quandoExistem_retornaLista() {
        Palpite palpite = Palpite.builder().id(1L).build();
        when(palpiteRepository.findByPartidaId(7L)).thenReturn(List.of(palpite));

        List<Palpite> resultado = palpiteRepository.findByPartidaId(7L);

        assertThat(resultado).containsExactly(palpite);
        verify(palpiteRepository).findByPartidaId(7L);
    }

    @Test
    void findByPartida_Temporada_IdAndPartida_Rodada_quandoExistem_retornaLista() {
        Palpite palpite = Palpite.builder().id(1L).build();
        when(palpiteRepository.findByPartida_Temporada_IdAndPartida_Rodada(10L, 5)).thenReturn(List.of(palpite));

        List<Palpite> resultado = palpiteRepository.findByPartida_Temporada_IdAndPartida_Rodada(10L, 5);

        assertThat(resultado).containsExactly(palpite);
        verify(palpiteRepository).findByPartida_Temporada_IdAndPartida_Rodada(10L, 5);
    }

    @Test
    void findByUsuarioIdAndPartida_Temporada_Id_quandoNaoExistem_retornaListaVazia() {
        when(palpiteRepository.findByUsuarioIdAndPartida_Temporada_Id(3L, 10L)).thenReturn(List.of());

        List<Palpite> resultado = palpiteRepository.findByUsuarioIdAndPartida_Temporada_Id(3L, 10L);

        assertThat(resultado).isEmpty();
        verify(palpiteRepository).findByUsuarioIdAndPartida_Temporada_Id(3L, 10L);
    }

    @Test
    void findByUsuarioIdAndPartida_Temporada_IdAndPartida_Rodada_quandoExistem_retornaLista() {
        Palpite palpite = Palpite.builder().id(2L).build();
        when(palpiteRepository.findByUsuarioIdAndPartida_Temporada_IdAndPartida_Rodada(3L, 10L, 5))
                .thenReturn(List.of(palpite));

        List<Palpite> resultado = palpiteRepository.findByUsuarioIdAndPartida_Temporada_IdAndPartida_Rodada(3L, 10L, 5);

        assertThat(resultado).containsExactly(palpite);
        verify(palpiteRepository).findByUsuarioIdAndPartida_Temporada_IdAndPartida_Rodada(3L, 10L, 5);
    }
}
