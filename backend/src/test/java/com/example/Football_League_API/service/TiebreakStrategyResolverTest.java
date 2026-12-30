package com.example.Football_League_API.service;

import com.example.Football_League_API.entity.Campeonato;
import com.example.Football_League_API.enu.FormatoCampeonato;
import org.junit.jupiter.api.Test;

import java.util.Comparator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TiebreakStrategyResolverTest {

    @Test
    void resolve_quandoFormatoPontosCorridos_retornaComparadorDePontosCorridos() {
        Campeonato campeonato = Campeonato.builder()
                .id(1L)
                .nome("Brasileirão")
                .formato(FormatoCampeonato.PONTOS_CORRIDOS)
                .build();

        Comparator<?> comparator = TiebreakStrategyResolver.resolve(campeonato);

        assertThat(comparator).isInstanceOf(PontosCorridosTiebreakComparator.class);
    }

    @Test
    void resolve_quandoFormatoMataMata_lancaIllegalArgumentException() {
        Campeonato campeonato = Campeonato.builder()
                .id(2L)
                .nome("Copa")
                .formato(FormatoCampeonato.MATA_MATA)
                .build();

        assertThatThrownBy(() -> TiebreakStrategyResolver.resolve(campeonato))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("MATA_MATA");
    }

    @Test
    void resolve_quandoFormatoNulo_lancaIllegalArgumentException() {
        Campeonato campeonato = Campeonato.builder()
                .id(3L)
                .nome("Sem formato")
                .formato(null)
                .build();

        assertThatThrownBy(() -> TiebreakStrategyResolver.resolve(campeonato))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("desconhecido");
    }
}
