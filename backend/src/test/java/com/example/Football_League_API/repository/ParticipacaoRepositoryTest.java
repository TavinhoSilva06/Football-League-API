package com.example.Football_League_API.repository;

import com.example.Football_League_API.entity.Participacao;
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
class ParticipacaoRepositoryTest {

    @Mock
    private ParticipacaoRepository participacaoRepository;

    @Test
    void findByTemporadaId_quandoExistem_retornaLista() {
        Participacao participacao = Participacao.builder().id(1L).build();
        when(participacaoRepository.findByTemporadaId(10L)).thenReturn(List.of(participacao));

        List<Participacao> resultado = participacaoRepository.findByTemporadaId(10L);

        assertThat(resultado).containsExactly(participacao);
        verify(participacaoRepository).findByTemporadaId(10L);
    }

    @Test
    void findByTemporadaId_quandoNaoExistem_retornaListaVazia() {
        when(participacaoRepository.findByTemporadaId(99L)).thenReturn(List.of());

        List<Participacao> resultado = participacaoRepository.findByTemporadaId(99L);

        assertThat(resultado).isEmpty();
        verify(participacaoRepository).findByTemporadaId(99L);
    }

    @Test
    void findByTemporadaIdAndTimeId_quandoExiste_retornaParticipacao() {
        Participacao participacao = Participacao.builder().id(1L).build();
        when(participacaoRepository.findByTemporadaIdAndTimeId(10L, 3L)).thenReturn(Optional.of(participacao));

        Optional<Participacao> resultado = participacaoRepository.findByTemporadaIdAndTimeId(10L, 3L);

        assertThat(resultado).contains(participacao);
        verify(participacaoRepository).findByTemporadaIdAndTimeId(10L, 3L);
    }

    @Test
    void findByTemporadaIdAndTimeId_quandoNaoExiste_retornaVazio() {
        when(participacaoRepository.findByTemporadaIdAndTimeId(10L, 99L)).thenReturn(Optional.empty());

        Optional<Participacao> resultado = participacaoRepository.findByTemporadaIdAndTimeId(10L, 99L);

        assertThat(resultado).isEmpty();
        verify(participacaoRepository).findByTemporadaIdAndTimeId(10L, 99L);
    }
}
