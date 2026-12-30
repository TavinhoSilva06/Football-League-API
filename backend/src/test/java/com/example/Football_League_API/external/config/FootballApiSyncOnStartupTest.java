package com.example.Football_League_API.external.config;

import com.example.Football_League_API.external.service.FootballApiSyncService;
import com.example.Football_League_API.external.service.FootballApiSyncService.SyncResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FootballApiSyncOnStartupTest {

    @Mock
    private FootballApiSyncService syncService;

    @InjectMocks
    private FootballApiSyncOnStartup syncOnStartup;

    @BeforeEach
    void setUp() {
        // Campo com @Value não passa pelo construtor, então é habilitado aqui
        ReflectionTestUtils.setField(syncOnStartup, "syncOnStartup", true);
    }

    @Test
    void syncOnApplicationReady_quandoDesabilitadoNaConfiguracao_naoChamaSyncService() {
        ReflectionTestUtils.setField(syncOnStartup, "syncOnStartup", false);

        syncOnStartup.syncOnApplicationReady();

        verifyNoInteractions(syncService);
    }

    @Test
    void syncOnApplicationReady_quandoHabilitado_chamaSyncAll() {
        when(syncService.syncAll()).thenReturn(new SyncResult());

        syncOnStartup.syncOnApplicationReady();

        verify(syncService).syncAll();
    }

    @Test
    void syncOnApplicationReady_quandoDadosJaAtualizados_finalizaSemErro() {
        SyncResult pulado = new SyncResult();
        pulado.setSkipped(true);
        when(syncService.syncAll()).thenReturn(pulado);

        assertThatCode(() -> syncOnStartup.syncOnApplicationReady()).doesNotThrowAnyException();
        verify(syncService).syncAll();
    }

    @Test
    void syncOnApplicationReady_quandoAPIIndisponivel_finalizaSemDerrubarAplicacao() {
        SyncResult falha = new SyncResult();
        falha.setApiAvailable(false);
        when(syncService.syncAll()).thenReturn(falha);

        assertThatCode(() -> syncOnStartup.syncOnApplicationReady()).doesNotThrowAnyException();
    }

    @Test
    void syncOnApplicationReady_quandoSyncServiceLancaExcecao_naoPropagaExcecao() {
        when(syncService.syncAll()).thenThrow(new RuntimeException("falha inesperada"));

        assertThatCode(() -> syncOnStartup.syncOnApplicationReady()).doesNotThrowAnyException();
    }
}
