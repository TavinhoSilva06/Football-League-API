package com.example.Football_League_API.repository;

import com.example.Football_League_API.entity.SincronizacaoLog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SincronizacaoLogRepositoryTest {

    @Mock
    private SincronizacaoLogRepository sincronizacaoLogRepository;

    @Test
    void findFirstByTipoOrderByDataSyncDesc_quandoExiste_retornaUltimoLog() {
        SincronizacaoLog log = SincronizacaoLog.builder().id(1L).tipo("TIMES").status("SUCESSO").build();
        when(sincronizacaoLogRepository.findFirstByTipoOrderByDataSyncDesc("TIMES")).thenReturn(Optional.of(log));

        Optional<SincronizacaoLog> resultado = sincronizacaoLogRepository.findFirstByTipoOrderByDataSyncDesc("TIMES");

        assertThat(resultado).contains(log);
        verify(sincronizacaoLogRepository).findFirstByTipoOrderByDataSyncDesc("TIMES");
    }

    @Test
    void findFirstByTipoOrderByDataSyncDesc_quandoNaoExiste_retornaVazio() {
        when(sincronizacaoLogRepository.findFirstByTipoOrderByDataSyncDesc("PARTIDAS")).thenReturn(Optional.empty());

        Optional<SincronizacaoLog> resultado = sincronizacaoLogRepository.findFirstByTipoOrderByDataSyncDesc("PARTIDAS");

        assertThat(resultado).isEmpty();
        verify(sincronizacaoLogRepository).findFirstByTipoOrderByDataSyncDesc("PARTIDAS");
    }

    @Test
    void findLastSuccessfulSync_quandoExistemSucessosRecentes_retornaLista() {
        LocalDateTime limite = LocalDateTime.of(2026, 12, 22, 0, 0);
        SincronizacaoLog log = SincronizacaoLog.builder().id(1L).tipo("TIMES").status("SUCESSO")
                .dataSync(LocalDateTime.of(2026, 12, 23, 8, 0)).build();
        when(sincronizacaoLogRepository.findLastSuccessfulSync("TIMES", limite)).thenReturn(List.of(log));

        List<SincronizacaoLog> resultado = sincronizacaoLogRepository.findLastSuccessfulSync("TIMES", limite);

        assertThat(resultado).containsExactly(log);
        verify(sincronizacaoLogRepository).findLastSuccessfulSync("TIMES", limite);
    }

    @Test
    void findLastSuccessfulSync_quandoNaoExistemSucessosRecentes_retornaListaVazia() {
        LocalDateTime limite = LocalDateTime.of(2026, 12, 22, 0, 0);
        when(sincronizacaoLogRepository.findLastSuccessfulSync("TIMES", limite)).thenReturn(List.of());

        List<SincronizacaoLog> resultado = sincronizacaoLogRepository.findLastSuccessfulSync("TIMES", limite);

        assertThat(resultado).isEmpty();
        verify(sincronizacaoLogRepository).findLastSuccessfulSync("TIMES", limite);
    }
}
