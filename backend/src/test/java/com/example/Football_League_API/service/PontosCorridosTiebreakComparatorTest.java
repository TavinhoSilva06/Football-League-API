package com.example.Football_League_API.service;

import com.example.Football_League_API.dto.response.ClassificacaoEntradaDto;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PontosCorridosTiebreakComparatorTest {

    private final PontosCorridosTiebreakComparator comparator = new PontosCorridosTiebreakComparator();

    @Test
    void compare_quandoPontosMaiores_colocaTimePrimeiro() {
        ClassificacaoEntradaDto a = linha("Alpha", 10, 3, 0, 5);
        ClassificacaoEntradaDto b = linha("Bravo", 7, 5, 9, 12);

        assertThat(comparator.compare(a, b)).isNegative();
        assertThat(comparator.compare(b, a)).isPositive();
    }

    @Test
    void compare_quandoPontosIguaisEVitoriasMaiores_colocaTimePrimeiro() {
        ClassificacaoEntradaDto a = linha("Alpha", 10, 4, -2, 8);
        ClassificacaoEntradaDto b = linha("Bravo", 10, 3, 6, 20);

        assertThat(comparator.compare(a, b)).isNegative();
    }

    @Test
    void compare_quandoPontosVitoriasIguaisESaldoMaior_colocaTimePrimeiro() {
        ClassificacaoEntradaDto a = linha("Alpha", 10, 3, 4, 5);
        ClassificacaoEntradaDto b = linha("Bravo", 10, 3, 1, 15);

        assertThat(comparator.compare(a, b)).isNegative();
    }

    @Test
    void compare_quandoAteSaldoIgualEGolsProMaiores_colocaTimePrimeiro() {
        ClassificacaoEntradaDto a = linha("Alpha", 10, 3, 2, 12);
        ClassificacaoEntradaDto b = linha("Bravo", 10, 3, 2, 9);

        assertThat(comparator.compare(a, b)).isNegative();
        assertThat(comparator.compare(b, a)).isPositive();
    }

    @Test
    void compare_quandoTodosOsCriteriosIguais_ordenaPorNomeEmOrdemAlfabetica() {
        ClassificacaoEntradaDto ajax = linha("Ajax", 10, 3, 2, 9);
        ClassificacaoEntradaDto bahia = linha("Bahia", 10, 3, 2, 9);

        assertThat(comparator.compare(ajax, bahia)).isNegative();
        assertThat(comparator.compare(bahia, ajax)).isPositive();
    }

    @Test
    void compare_quandoNomesDiferemSoNaCaixaETodosCriteriosIguais_retornaZero() {
        ClassificacaoEntradaDto minusculo = linha("flamengo", 10, 3, 2, 9);
        ClassificacaoEntradaDto maiusculo = linha("FLAMENGO", 10, 3, 2, 9);

        assertThat(comparator.compare(minusculo, maiusculo)).isZero();
    }

    private ClassificacaoEntradaDto linha(String nome, int pontos, int vitorias, int saldo, int golsPro) {
        return ClassificacaoEntradaDto.builder()
                .timeNome(nome)
                .pontos(pontos)
                .vitorias(vitorias)
                .saldoGols(saldo)
                .golsPro(golsPro)
                .build();
    }
}
