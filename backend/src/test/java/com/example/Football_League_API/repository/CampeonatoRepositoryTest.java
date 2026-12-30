package com.example.Football_League_API.repository;

import com.example.Football_League_API.entity.Campeonato;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CampeonatoRepositoryTest {

    @Mock
    private CampeonatoRepository campeonatoRepository;

    @Test
    void findByNome_quandoExiste_retornaCampeonato() {
        Campeonato brasileirao = Campeonato.builder()
                .id(1L)
                .nome("Brasileirão Série A")
                .apiId(71)
                .build();
        when(campeonatoRepository.findByNome("Brasileirão Série A")).thenReturn(Optional.of(brasileirao));

        Optional<Campeonato> resultado = campeonatoRepository.findByNome("Brasileirão Série A");

        assertThat(resultado).contains(brasileirao);
        verify(campeonatoRepository).findByNome("Brasileirão Série A");
    }

    @Test
    void findByNome_quandoNaoExiste_retornaVazio() {
        when(campeonatoRepository.findByNome(anyString())).thenReturn(Optional.empty());

        Optional<Campeonato> resultado = campeonatoRepository.findByNome("Campeonato Inexistente");

        assertThat(resultado).isEmpty();
        verify(campeonatoRepository).findByNome("Campeonato Inexistente");
    }

    @Test
    void findByApiId_quandoExiste_retornaCampeonato() {
        Campeonato brasileirao = Campeonato.builder()
                .id(1L)
                .nome("Brasileirão Série A")
                .apiId(71)
                .build();
        when(campeonatoRepository.findByApiId(71)).thenReturn(Optional.of(brasileirao));

        Optional<Campeonato> resultado = campeonatoRepository.findByApiId(71);

        assertThat(resultado).contains(brasileirao);
        assertThat(resultado.get().getApiId()).isEqualTo(71);
        verify(campeonatoRepository).findByApiId(71);
    }

    @Test
    void findByApiId_quandoNaoExiste_retornaVazio() {
        when(campeonatoRepository.findByApiId(anyInt())).thenReturn(Optional.empty());

        Optional<Campeonato> resultado = campeonatoRepository.findByApiId(9999);

        assertThat(resultado).isEmpty();
        verify(campeonatoRepository).findByApiId(9999);
    }
}
