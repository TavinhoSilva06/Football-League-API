package com.example.Football_League_API.repository;

import com.example.Football_League_API.entity.EstatisticaJogador;
import com.example.Football_League_API.entity.Jogador;
import com.example.Football_League_API.entity.Temporada;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EstatisticaJogadorRepositoryTest {

    @Mock
    private EstatisticaJogadorRepository estatisticaJogadorRepository;

    @Test
    void findByJogadorIdAndTemporadaId_quandoExiste_retornaEstatistica() {
        EstatisticaJogador estatistica = EstatisticaJogador.builder().id(1L).build();
        when(estatisticaJogadorRepository.findByJogadorIdAndTemporadaId(5L, 10L)).thenReturn(Optional.of(estatistica));

        Optional<EstatisticaJogador> resultado = estatisticaJogadorRepository.findByJogadorIdAndTemporadaId(5L, 10L);

        assertThat(resultado).contains(estatistica);
        verify(estatisticaJogadorRepository).findByJogadorIdAndTemporadaId(5L, 10L);
    }

    @Test
    void findByJogadorIdAndTemporadaId_quandoNaoExiste_retornaVazio() {
        when(estatisticaJogadorRepository.findByJogadorIdAndTemporadaId(5L, 99L)).thenReturn(Optional.empty());

        Optional<EstatisticaJogador> resultado = estatisticaJogadorRepository.findByJogadorIdAndTemporadaId(5L, 99L);

        assertThat(resultado).isEmpty();
        verify(estatisticaJogadorRepository).findByJogadorIdAndTemporadaId(5L, 99L);
    }

    @Test
    void findByTemporadaIdAndJogadorIdIn_quandoExistem_retornaLista() {
        EstatisticaJogador estatistica = EstatisticaJogador.builder().id(1L).build();
        when(estatisticaJogadorRepository.findByTemporadaIdAndJogadorIdIn(10L, List.of(5L, 6L)))
                .thenReturn(List.of(estatistica));

        List<EstatisticaJogador> resultado = estatisticaJogadorRepository.findByTemporadaIdAndJogadorIdIn(10L, List.of(5L, 6L));

        assertThat(resultado).containsExactly(estatistica);
        verify(estatisticaJogadorRepository).findByTemporadaIdAndJogadorIdIn(10L, List.of(5L, 6L));
    }

    @Test
    void deleteByTemporadaId_quandoExistem_retornaQuantidadeRemovida() {
        when(estatisticaJogadorRepository.deleteByTemporadaId(10L)).thenReturn(3);

        int removidas = estatisticaJogadorRepository.deleteByTemporadaId(10L);

        assertThat(removidas).isEqualTo(3);
        verify(estatisticaJogadorRepository).deleteByTemporadaId(10L);
    }

    @Test
    void findByTemporadaIdOrderByGolsDesc_quandoExistem_retornaLista() {
        Jogador jogador = Jogador.builder().id(5L).nome("Artilheiro").build();
        Temporada temporada = Temporada.builder().id(10L).nome("2022").build();
        EstatisticaJogador estatistica = EstatisticaJogador.builder().id(1L).jogador(jogador).temporada(temporada).build();
        when(estatisticaJogadorRepository.findByTemporadaIdOrderByGolsDesc(10L)).thenReturn(List.of(estatistica));

        List<EstatisticaJogador> resultado = estatisticaJogadorRepository.findByTemporadaIdOrderByGolsDesc(10L);

        assertThat(resultado).containsExactly(estatistica);
        verify(estatisticaJogadorRepository).findByTemporadaIdOrderByGolsDesc(10L);
    }

    @Test
    void findByTemporadaIdOrderByAssistenciasDesc_quandoExistem_retornaLista() {
        EstatisticaJogador estatistica = EstatisticaJogador.builder().id(2L).build();
        when(estatisticaJogadorRepository.findByTemporadaIdOrderByAssistenciasDesc(10L)).thenReturn(List.of(estatistica));

        List<EstatisticaJogador> resultado = estatisticaJogadorRepository.findByTemporadaIdOrderByAssistenciasDesc(10L);

        assertThat(resultado).containsExactly(estatistica);
        verify(estatisticaJogadorRepository).findByTemporadaIdOrderByAssistenciasDesc(10L);
    }

    @Test
    void findArtilharia_quandoExistem_retornaListaPaginada() {
        EstatisticaJogador estatistica = EstatisticaJogador.builder().id(1L).build();
        when(estatisticaJogadorRepository.findArtilharia(10L, PageRequest.of(0, 10))).thenReturn(List.of(estatistica));

        List<EstatisticaJogador> resultado = estatisticaJogadorRepository.findArtilharia(10L, PageRequest.of(0, 10));

        assertThat(resultado).containsExactly(estatistica);
        verify(estatisticaJogadorRepository).findArtilharia(10L, PageRequest.of(0, 10));
    }

    @Test
    void findAssistencias_quandoNaoExistem_retornaListaVazia() {
        when(estatisticaJogadorRepository.findAssistencias(10L, PageRequest.of(0, 10))).thenReturn(List.of());

        List<EstatisticaJogador> resultado = estatisticaJogadorRepository.findAssistencias(10L, PageRequest.of(0, 10));

        assertThat(resultado).isEmpty();
        verify(estatisticaJogadorRepository).findAssistencias(10L, PageRequest.of(0, 10));
    }

    @Test
    void findCartoes_quandoExistem_retornaListaPaginada() {
        EstatisticaJogador estatistica = EstatisticaJogador.builder().id(3L).build();
        when(estatisticaJogadorRepository.findCartoes(10L, PageRequest.of(0, 10))).thenReturn(List.of(estatistica));

        List<EstatisticaJogador> resultado = estatisticaJogadorRepository.findCartoes(10L, PageRequest.of(0, 10));

        assertThat(resultado).containsExactly(estatistica);
        verify(estatisticaJogadorRepository).findCartoes(10L, PageRequest.of(0, 10));
    }
}
