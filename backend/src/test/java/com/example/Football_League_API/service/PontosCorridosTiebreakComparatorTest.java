package com.example.Football_League_API.service;

import com.example.Football_League_API.dto.response.ClassificacaoEntradaDto;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// Sem dependências a mockar: o comparador é puro, então não usa MockitoExtension.
class PontosCorridosTiebreakComparatorTest {

    private final PontosCorridosTiebreakComparator comparator = new PontosCorridosTiebreakComparator();

    @Test
    void compare_quandoPontosMaiores_colocaTimePrimeiro() {
        ClassificacaoEntradaDto a = entrada("Alpha", 10, 3, 2, 5);
        ClassificacaoEntradaDto b = entrada("Beta", 7, 5, 9, 9);

        assertThat(comparator.compare(a, b)).isNegative();
        assertThat(comparator.compare(b, a)).isPositive();
    }

    @Test
    void compare_quandoPontosIguaisEVitoriasMaiores_colocaTimePrimeiro() {
        ClassificacaoEntradaDto a = entrada("Alpha", 10, 4, 0, 5);
        ClassificacaoEntradaDto b = entrada("Beta", 10, 3, 9, 9);

        assertThat(comparator.compare(a, b)).isNegative();
    }

    @Test
    void compare_quandoPontosEVitoriasIguaisESaldoMaior_colocaTimePrimeiro() {
        ClassificacaoEntradaDto a = entrada("Alpha", 10, 3, 4, 5);
        ClassificacaoEntradaDto b = entrada("Beta", 10, 3, 1, 9);

        assertThat(comparator.compare(a, b)).isNegative();
    }

    @Test
    void compare_quandoAteSaldoIgualEGolsProMaiores_colocaTimePrimeiro() {
        ClassificacaoEntradaDto a = entrada("Alpha", 10, 3, 2, 8);
        ClassificacaoEntradaDto b = entrada("Beta", 10, 3, 2, 6);

        assertThat(comparator.compare(a, b)).isNegative();
    }

    @Test
    void compare_quandoTodosOsCriteriosIguais_ordenaPorNomeEmOrdemAlfabetica() {
        ClassificacaoEntradaDto alpha = entrada("Alpha", 10, 3, 2, 6);
        ClassificacaoEntradaDto beta = entrada("beta", 10, 3, 2, 6);

        assertThat(comparator.compare(alpha, beta)).isNegative();
        assertThat(comparator.compare(beta, alpha)).isPositive();
    }

    @Test
    void compare_quandoNomesDiferemSoNaCaixaETodosCriteriosIguais_retornaZero() {
        ClassificacaoEntradaDto a = entrada("Alpha", 10, 3, 2, 6);
        ClassificacaoEntradaDto b = entrada("ALPHA", 10, 3, 2, 6);

        assertThat(comparator.compare(a, b)).isZero();
    }

    private static ClassificacaoEntradaDto entrada(String nome, int pontos, int vitorias, int saldo, int golsPro) {
        return ClassificacaoEntradaDto.builder()
                .timeNome(nome)
                .pontos(pontos)
                .vitorias(vitorias)
                .saldoGols(saldo)
                .golsPro(golsPro)
                .build();
    }
}
