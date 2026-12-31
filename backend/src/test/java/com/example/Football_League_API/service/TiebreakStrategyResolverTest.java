package com.example.Football_League_API.service;

import com.example.Football_League_API.entity.Campeonato;
import com.example.Football_League_API.enu.FormatoCampeonato;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Método estático sem dependências: não há o que mockar, então não usa MockitoExtension.
class TiebreakStrategyResolverTest {

    @Test
    void resolve_quandoFormatoPontosCorridos_retornaComparadorDePontosCorridos() {
        Campeonato campeonato = Campeonato.builder().formato(FormatoCampeonato.PONTOS_CORRIDOS).build();

        var comparator = TiebreakStrategyResolver.resolve(campeonato);

        assertThat(comparator).isInstanceOf(PontosCorridosTiebreakComparator.class);
    }

    @Test
    void resolve_quandoFormatoMataMata_lancaIllegalArgumentException() {
        Campeonato campeonato = Campeonato.builder().formato(FormatoCampeonato.MATA_MATA).build();

        assertThatThrownBy(() -> TiebreakStrategyResolver.resolve(campeonato))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("MATA_MATA")
                .hasMessageContaining("/temporadas/{temporadaId}/confrontos");
    }

    @Test
    void resolve_quandoFormatoNulo_lancaIllegalArgumentException() {
        Campeonato campeonato = Campeonato.builder().formato(null).build();

        assertThatThrownBy(() -> TiebreakStrategyResolver.resolve(campeonato))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Formato de campeonato desconhecido");
    }
}
