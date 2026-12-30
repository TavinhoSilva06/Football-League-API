package com.example.Football_League_API.repository;

import com.example.Football_League_API.entity.Temporada;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TemporadaRepositoryTest {

    @Mock
    private TemporadaRepository temporadaRepository;

    @Test
    void findByCampeonatoId_quandoExistemTemporadas_retornaLista() {
        Temporada t2022 = Temporada.builder().id(1L).nome("2022").build();
        Temporada t2023 = Temporada.builder().id(2L).nome("2023").build();
        when(temporadaRepository.findByCampeonatoId(10L)).thenReturn(List.of(t2022, t2023));

        List<Temporada> resultado = temporadaRepository.findByCampeonatoId(10L);

        assertThat(resultado).containsExactly(t2022, t2023);
        verify(temporadaRepository).findByCampeonatoId(10L);
    }

    @Test
    void findByCampeonatoId_quandoNaoExistemTemporadas_retornaListaVazia() {
        when(temporadaRepository.findByCampeonatoId(anyLong())).thenReturn(List.of());

        List<Temporada> resultado = temporadaRepository.findByCampeonatoId(99L);

        assertThat(resultado).isEmpty();
        verify(temporadaRepository).findByCampeonatoId(99L);
    }

    @Test
    void findByCampeonatoIdAndNome_quandoExiste_retornaTemporada() {
        Temporada t2022 = Temporada.builder().id(1L).nome("2022").build();
        when(temporadaRepository.findByCampeonatoIdAndNome(10L, "2022")).thenReturn(Optional.of(t2022));

        Optional<Temporada> resultado = temporadaRepository.findByCampeonatoIdAndNome(10L, "2022");

        assertThat(resultado).contains(t2022);
        verify(temporadaRepository).findByCampeonatoIdAndNome(10L, "2022");
    }

    @Test
    void findByCampeonatoIdAndNome_quandoNaoExiste_retornaVazio() {
        when(temporadaRepository.findByCampeonatoIdAndNome(anyLong(), anyString())).thenReturn(Optional.empty());

        Optional<Temporada> resultado = temporadaRepository.findByCampeonatoIdAndNome(10L, "1999");

        assertThat(resultado).isEmpty();
        verify(temporadaRepository).findByCampeonatoIdAndNome(10L, "1999");
    }
}
