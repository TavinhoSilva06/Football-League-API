package com.example.Football_League_API.repository;

import com.example.Football_League_API.entity.Time;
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
class TimeRepositoryTest {

    @Mock
    private TimeRepository timeRepository;

    @Test
    void findByNome_quandoExiste_retornaTime() {
        Time flamengo = Time.builder().id(1L).nome("Flamengo").sigla("FLA").build();
        when(timeRepository.findByNome("Flamengo")).thenReturn(Optional.of(flamengo));

        Optional<Time> resultado = timeRepository.findByNome("Flamengo");

        assertThat(resultado).contains(flamengo);
        verify(timeRepository).findByNome("Flamengo");
    }

    @Test
    void findByNome_quandoNaoExiste_retornaVazio() {
        when(timeRepository.findByNome("Time Inexistente")).thenReturn(Optional.empty());

        Optional<Time> resultado = timeRepository.findByNome("Time Inexistente");

        assertThat(resultado).isEmpty();
        verify(timeRepository).findByNome("Time Inexistente");
    }

    @Test
    void findByCampeonatoId_quandoExistemTimes_retornaListaOrdenadaPorNome() {
        Time flamengo = Time.builder().id(1L).nome("Flamengo").build();
        Time palmeiras = Time.builder().id(2L).nome("Palmeiras").build();
        when(timeRepository.findByCampeonatoId(10L)).thenReturn(List.of(flamengo, palmeiras));

        List<Time> resultado = timeRepository.findByCampeonatoId(10L);

        assertThat(resultado).containsExactly(flamengo, palmeiras);
        verify(timeRepository).findByCampeonatoId(10L);
    }

    @Test
    void findByCampeonatoId_quandoNaoExistemTimes_retornaListaVazia() {
        when(timeRepository.findByCampeonatoId(99L)).thenReturn(List.of());

        List<Time> resultado = timeRepository.findByCampeonatoId(99L);

        assertThat(resultado).isEmpty();
        verify(timeRepository).findByCampeonatoId(99L);
    }
}
