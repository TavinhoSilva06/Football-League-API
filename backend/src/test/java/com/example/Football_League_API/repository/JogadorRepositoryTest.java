package com.example.Football_League_API.repository;

import com.example.Football_League_API.entity.Jogador;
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
class JogadorRepositoryTest {

    @Mock
    private JogadorRepository jogadorRepository;

    @Test
    void findByTimeId_quandoExistemJogadores_retornaLista() {
        Jogador jogador = Jogador.builder().id(5L).nome("Atacante").build();
        when(jogadorRepository.findByTimeId(3L)).thenReturn(List.of(jogador));

        List<Jogador> resultado = jogadorRepository.findByTimeId(3L);

        assertThat(resultado).containsExactly(jogador);
        verify(jogadorRepository).findByTimeId(3L);
    }

    @Test
    void findByTimeId_quandoNaoExistemJogadores_retornaListaVazia() {
        when(jogadorRepository.findByTimeId(99L)).thenReturn(List.of());

        List<Jogador> resultado = jogadorRepository.findByTimeId(99L);

        assertThat(resultado).isEmpty();
        verify(jogadorRepository).findByTimeId(99L);
    }

    @Test
    void findByApiId_quandoExiste_retornaJogador() {
        Jogador jogador = Jogador.builder().id(5L).apiId(874).nome("Atacante").build();
        when(jogadorRepository.findByApiId(874)).thenReturn(Optional.of(jogador));

        Optional<Jogador> resultado = jogadorRepository.findByApiId(874);

        assertThat(resultado).contains(jogador);
        verify(jogadorRepository).findByApiId(874);
    }

    @Test
    void findByApiId_quandoNaoExiste_retornaVazio() {
        when(jogadorRepository.findByApiId(9999)).thenReturn(Optional.empty());

        Optional<Jogador> resultado = jogadorRepository.findByApiId(9999);

        assertThat(resultado).isEmpty();
        verify(jogadorRepository).findByApiId(9999);
    }
}
