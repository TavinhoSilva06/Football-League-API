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
class FootballApiScheduledSyncTest {

    @Mock
    private FootballApiSyncService syncService;

    @InjectMocks
    private FootballApiScheduledSync scheduledSync;

    @BeforeEach
    void setUp() {
        // Campo com @Value não passa pelo construtor, então é habilitado aqui
        ReflectionTestUtils.setField(scheduledSync, "scheduledSyncEnabled", true);
    }

    @Test
    void syncDailyAtTwoAm_quandoSincronizacaoDesabilitada_naoChamaSyncService() {
        ReflectionTestUtils.setField(scheduledSync, "scheduledSyncEnabled", false);

        scheduledSync.syncDailyAtTwoAm();

        verifyNoInteractions(syncService);
    }

    @Test
    void syncDailyAtTwoAm_quandoHabilitada_chamaSyncAllSemForcar() {
        when(syncService.syncAll(false)).thenReturn(new SyncResult());

        scheduledSync.syncDailyAtTwoAm();

        verify(syncService).syncAll(false);
    }

    @Test
    void syncDailyAtTwoAm_quandoDadosJaAtualizados_finalizaSemErro() {
        SyncResult pulado = new SyncResult();
        pulado.setSkipped(true);
        when(syncService.syncAll(false)).thenReturn(pulado);

        assertThatCode(() -> scheduledSync.syncDailyAtTwoAm()).doesNotThrowAnyException();
        verify(syncService).syncAll(false);
    }

    @Test
    void syncDailyAtTwoAm_quandoSyncServiceLancaExcecao_naoPropagaExcecao() {
        when(syncService.syncAll(false)).thenThrow(new RuntimeException("falha na API"));

        assertThatCode(() -> scheduledSync.syncDailyAtTwoAm()).doesNotThrowAnyException();
    }
}
