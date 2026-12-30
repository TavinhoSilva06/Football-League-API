package com.example.Football_League_API.external.service;

import com.example.Football_League_API.entity.Campeonato;
import com.example.Football_League_API.entity.Jogador;
import com.example.Football_League_API.entity.SincronizacaoLog;
import com.example.Football_League_API.entity.Temporada;
import com.example.Football_League_API.entity.Time;
import com.example.Football_League_API.enu.PosicaoJogador;
import com.example.Football_League_API.external.client.FootballApiClient;
import com.example.Football_League_API.external.dto.FootballApiCompetitionDto;
import com.example.Football_League_API.external.dto.FootballApiPlayerDto;
import com.example.Football_League_API.external.dto.FootballApiSeasonDto;
import com.example.Football_League_API.external.dto.FootballApiTeamDto;
import com.example.Football_League_API.external.exception.FootballApiException;
import com.example.Football_League_API.external.service.FootballApiSyncService.SyncResult;
import com.example.Football_League_API.repository.CampeonatoRepository;
import com.example.Football_League_API.repository.JogadorRepository;
import com.example.Football_League_API.repository.SincronizacaoLogRepository;
import com.example.Football_League_API.repository.TemporadaRepository;
import com.example.Football_League_API.repository.TimeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FootballApiSyncServiceTest {

    @Mock
    private FootballApiClient footballApiClient;

    @Mock
    private CampeonatoRepository campeonatoRepository;

    @Mock
    private TemporadaRepository temporadaRepository;

    @Mock
    private TimeRepository timeRepository;

    @Mock
    private JogadorRepository jogadorRepository;

    @Mock
    private SincronizacaoLogRepository syncLogRepository;

    @InjectMocks
    private FootballApiSyncService syncService;

    @BeforeEach
    void setUp() {
        // Campos com @Value não passam pelo construtor, então são preenchidos aqui
        ReflectionTestUtils.setField(syncService, "syncIntervalHours", 24);
        ReflectionTestUtils.setField(syncService, "leagueIds", List.of(71, 135));
        ReflectionTestUtils.setField(syncService, "minSeason", 2022);
        ReflectionTestUtils.setField(syncService, "maxSeason", 2024);
    }

    @Test
    void syncAll_quandoUltimaSincronizacaoAindaDentroDoIntervalo_pulaSemChamarApi() {
        when(syncLogRepository.findLastSuccessfulSync(eq("GERAL"), any(LocalDateTime.class)))
                .thenReturn(List.of(SincronizacaoLog.builder().tipo("GERAL").status("SUCESSO").build()));

        SyncResult resultado = syncService.syncAll();

        assertThat(resultado.isSkipped()).isTrue();
        verifyNoInteractions(footballApiClient);
        verify(syncLogRepository, never()).save(any(SincronizacaoLog.class));
    }

    @Test
    void syncAll_quandoForcado_ignoraJanelaEExecutaSincronizacao() {
        when(footballApiClient.getCompetitions()).thenReturn(List.of());

        SyncResult resultado = syncService.syncAll(true);

        assertThat(resultado.isSkipped()).isFalse();
        assertThat(resultado.getWarnings()).containsKey("Campeonatos");
        verify(syncLogRepository, never()).findLastSuccessfulSync(anyString(), any(LocalDateTime.class));
    }

    @Test
    void syncAll_quandoFluxoCompleto_sincronizaCamposERegistraLogComSucesso() {
        Campeonato campeonatoSalvo = Campeonato.builder().id(1L).nome("Brasileirão Série A").build();
        Temporada temporadaPendente = temporadaPendente(campeonatoSalvo);
        Time timeSalvo = Time.builder().id(5L).nome("Liverpool").build();

        when(footballApiClient.getCompetitions())
                .thenReturn(List.of(competicao(71, "Serie A", "Brazil", seasonDto(2023))));
        when(campeonatoRepository.findByApiId(71)).thenReturn(Optional.empty());
        when(campeonatoRepository.save(any(Campeonato.class))).thenReturn(campeonatoSalvo);
        when(temporadaRepository.findByCampeonatoIdAndNome(1L, "2023"))
                .thenReturn(Optional.empty(), Optional.of(temporadaPendente));
        when(footballApiClient.getTeams(71, 2023)).thenReturn(List.of(timeDto(40, "Liverpool")));
        when(timeRepository.findByNome("Liverpool")).thenReturn(Optional.empty());
        when(timeRepository.save(any(Time.class))).thenReturn(timeSalvo);
        when(footballApiClient.getPlayers(40, 2023)).thenReturn(List.of(jogadorDto(9, 40, 71, 90)));

        SyncResult resultado = syncService.syncAll(true);

        assertThat(resultado.getCompeticoesSincronizadas()).isEqualTo(1);
        assertThat(resultado.getTemporadasSincronizadas()).isEqualTo(1);
        assertThat(resultado.getTimesSincronizados()).isEqualTo(1);
        assertThat(resultado.getJogadoresSincronizados()).isEqualTo(1);
        assertThat(resultado.getErrors()).isEmpty();
        assertThat(temporadaPendente.getDataSyncElenco()).isNotNull();
        verify(temporadaRepository).save(temporadaPendente);

        ArgumentCaptor<SincronizacaoLog> logCaptor = ArgumentCaptor.forClass(SincronizacaoLog.class);
        verify(syncLogRepository).save(logCaptor.capture());
        assertThat(logCaptor.getValue().getStatus()).isEqualTo("SUCESSO");
        assertThat(logCaptor.getValue().getQuantidadeSincronizada()).isEqualTo(4);
    }

    @Test
    void syncAll_quandoFalhaDaApiAoBuscarCompeticoes_marcaApiIndisponivelERegistraErroNoLog() {
        when(footballApiClient.getCompetitions()).thenThrow(new FootballApiException("API fora do ar"));

        SyncResult resultado = syncService.syncAll(true);

        assertThat(resultado.isApiAvailable()).isFalse();
        assertThat(resultado.getErrors()).containsKey("API-Football");

        ArgumentCaptor<SincronizacaoLog> logCaptor = ArgumentCaptor.forClass(SincronizacaoLog.class);
        verify(syncLogRepository).save(logCaptor.capture());
        assertThat(logCaptor.getValue().getStatus()).isEqualTo("ERRO");
    }

    @Test
    void syncAll_quandoErroInesperado_registraErroSemDerrubarChamador() {
        when(footballApiClient.getCompetitions()).thenThrow(new IllegalStateException("falha inesperada"));

        SyncResult resultado = syncService.syncAll(true);

        assertThat(resultado.getErrors()).containsKey("Sincronizacao");
        assertThat(resultado.isApiAvailable()).isTrue();
        verify(syncLogRepository).save(any(SincronizacaoLog.class));
    }

    @Test
    void syncAll_quandoCompeticaoNaoConfigurada_naoGravaCampeonato() {
        when(footballApiClient.getCompetitions())
                .thenReturn(List.of(competicao(99, "Outra Liga", "Chile")));

        SyncResult resultado = syncService.syncAll(true);

        assertThat(resultado.getCompeticoesSincronizadas()).isZero();
        verify(campeonatoRepository, never()).save(any(Campeonato.class));
    }

    @Test
    void syncAll_quandoCompeticaoComDadosIncompletos_adicionaAvisoESemGravar() {
        when(footballApiClient.getCompetitions())
                .thenReturn(List.of(competicao(71, "   ", "Brazil")));

        SyncResult resultado = syncService.syncAll(true);

        assertThat(resultado.getWarnings()).containsKey("Campeonato");
        verify(campeonatoRepository, never()).save(any(Campeonato.class));
    }

    @Test
    void syncAll_quandoCampeonatoJaExiste_naoRegravaCampeonato() {
        when(footballApiClient.getCompetitions())
                .thenReturn(List.of(competicao(71, "Serie A", "Brazil")));
        when(campeonatoRepository.findByApiId(71))
                .thenReturn(Optional.of(Campeonato.builder().id(1L).apiId(71).nome("Brasileirão Série A").build()));

        SyncResult resultado = syncService.syncAll(true);

        assertThat(resultado.getCompeticoesSincronizadas()).isEqualTo(1);
        verify(campeonatoRepository, never()).save(any(Campeonato.class));
    }

    @Test
    void syncAll_quandoLigaComNomePersonalizado_usaNomeBrasileirao() {
        stubCampeonatoNovo();
        when(footballApiClient.getCompetitions())
                .thenReturn(List.of(competicao(71, "Serie A", "Brazil")));

        syncService.syncAll(true);

        ArgumentCaptor<Campeonato> captor = ArgumentCaptor.forClass(Campeonato.class);
        verify(campeonatoRepository).save(captor.capture());
        assertThat(captor.getValue().getNome()).isEqualTo("Brasileirão Série A");
        assertThat(captor.getValue().getApiId()).isEqualTo(71);
    }

    @Test
    void syncAll_quandoLigaSemNomePersonalizado_usaNomeSeguidoDoPais() {
        stubCampeonatoNovo();
        when(footballApiClient.getCompetitions())
                .thenReturn(List.of(competicao(135, "Serie A", "Italy")));

        syncService.syncAll(true);

        ArgumentCaptor<Campeonato> captor = ArgumentCaptor.forClass(Campeonato.class);
        verify(campeonatoRepository).save(captor.capture());
        assertThat(captor.getValue().getNome()).isEqualTo("Serie A (Italy)");
    }

    @Test
    void syncAll_quandoTemporadaForaDaFaixaPermitida_naoBuscaElenco() {
        Campeonato campeonatoSalvo = stubCampeonatoNovo();
        when(footballApiClient.getCompetitions())
                .thenReturn(List.of(competicao(71, "Serie A", "Brazil", seasonDto(2019))));
        when(temporadaRepository.findByCampeonatoIdAndNome(1L, "2019"))
                .thenReturn(Optional.of(temporadaPendente(campeonatoSalvo)));

        syncService.syncAll(true);

        verify(footballApiClient, never()).getTeams(any(), any());
    }

    @Test
    void syncAll_quandoTemporadaJaTemElenco_naoBuscaElenco() {
        Campeonato campeonatoSalvo = stubCampeonatoNovo();
        Temporada jaSincronizada = temporadaPendente(campeonatoSalvo);
        jaSincronizada.setDataSyncElenco(LocalDateTime.now());
        when(footballApiClient.getCompetitions())
                .thenReturn(List.of(competicao(71, "Serie A", "Brazil", seasonDto(2023))));
        when(temporadaRepository.findByCampeonatoIdAndNome(1L, "2023"))
                .thenReturn(Optional.of(jaSincronizada));

        syncService.syncAll(true);

        verify(footballApiClient, never()).getTeams(any(), any());
    }

    @Test
    void syncAll_quandoElencoIncompleto_naoMarcaTemporadaComoSincronizada() {
        Campeonato campeonatoSalvo = stubCampeonatoNovo();
        Temporada pendente = temporadaPendente(campeonatoSalvo);
        when(footballApiClient.getCompetitions())
                .thenReturn(List.of(competicao(71, "Serie A", "Brazil", seasonDto(2023))));
        when(temporadaRepository.findByCampeonatoIdAndNome(1L, "2023"))
                .thenReturn(Optional.of(pendente));
        when(footballApiClient.getTeams(71, 2023)).thenReturn(List.of(timeDto(40, "Liverpool")));
        when(timeRepository.findByNome("Liverpool"))
                .thenReturn(Optional.of(Time.builder().id(5L).nome("Liverpool").build()));
        when(footballApiClient.getPlayers(40, 2023)).thenThrow(new FootballApiException("limite atingido"));

        SyncResult resultado = syncService.syncAll(true);

        assertThat(resultado.getWarnings()).containsKey("Jogadores");
        assertThat(pendente.getDataSyncElenco()).isNull();
        verify(temporadaRepository, never()).save(any(Temporada.class));
    }

    @Test
    void syncAll_quandoFalhaAoBuscarTimes_registraAvisoETemporadaFicaPendente() {
        Campeonato campeonatoSalvo = stubCampeonatoNovo();
        Temporada pendente = temporadaPendente(campeonatoSalvo);
        when(footballApiClient.getCompetitions())
                .thenReturn(List.of(competicao(71, "Serie A", "Brazil", seasonDto(2023))));
        when(temporadaRepository.findByCampeonatoIdAndNome(1L, "2023"))
                .thenReturn(Optional.of(pendente));
        when(footballApiClient.getTeams(71, 2023)).thenThrow(new FootballApiException("API indisponivel"));

        SyncResult resultado = syncService.syncAll(true);

        assertThat(resultado.getWarnings()).containsKey("Times");
        assertThat(pendente.getDataSyncElenco()).isNull();
        verify(temporadaRepository, never()).save(any(Temporada.class));
    }

    @Test
    void syncAll_quandoJogadorAtuaEmDoisTimes_vinculaAoTimeComMaisMinutos() {
        Campeonato campeonatoSalvo = stubCampeonatoNovo();
        Temporada pendente = temporadaPendente(campeonatoSalvo);
        Time liverpool = Time.builder().id(5L).nome("Liverpool").build();
        Time everton = Time.builder().id(6L).nome("Everton").build();

        when(footballApiClient.getCompetitions())
                .thenReturn(List.of(competicao(71, "Serie A", "Brazil", seasonDto(2023))));
        when(temporadaRepository.findByCampeonatoIdAndNome(1L, "2023"))
                .thenReturn(Optional.of(pendente));
        when(footballApiClient.getTeams(71, 2023))
                .thenReturn(List.of(timeDto(40, "Liverpool"), timeDto(41, "Everton")));
        when(timeRepository.findByNome("Liverpool")).thenReturn(Optional.of(liverpool));
        when(timeRepository.findByNome("Everton")).thenReturn(Optional.of(everton));
        when(footballApiClient.getPlayers(40, 2023)).thenReturn(List.of(jogadorDto(9, 40, 71, 10)));
        when(footballApiClient.getPlayers(41, 2023)).thenReturn(List.of(jogadorDto(9, 41, 71, 90)));
        when(jogadorRepository.findByApiId(9)).thenReturn(Optional.empty());

        SyncResult resultado = syncService.syncAll(true);

        ArgumentCaptor<Jogador> captor = ArgumentCaptor.forClass(Jogador.class);
        verify(jogadorRepository).save(captor.capture());
        assertThat(resultado.getJogadoresSincronizados()).isEqualTo(1);
        assertThat(captor.getValue().getApiId()).isEqualTo(9);
        assertThat(captor.getValue().getTime()).isSameAs(everton);
        assertThat(captor.getValue().getPosicao()).isEqualTo(PosicaoJogador.ATACANTE);
        assertThat(captor.getValue().getNumeroCamisa()).isEqualTo(9);
    }

    @Test
    void syncAll_quandoViolaIntegridadeAoSalvarCampeonato_naoRegistraErroNoResultado() {
        when(footballApiClient.getCompetitions())
                .thenReturn(List.of(competicao(71, "Serie A", "Brazil", seasonDto(2023))));
        when(campeonatoRepository.save(any(Campeonato.class)))
                .thenThrow(new DataIntegrityViolationException("nome duplicado"));

        SyncResult resultado = syncService.syncAll(true);

        assertThat(resultado.getErrors()).isEmpty();
        verifyNoInteractions(temporadaRepository);
    }

    @Test
    void syncAll_quandoFalhaAoRegistrarLog_naoPropagaExcecao() {
        when(footballApiClient.getCompetitions()).thenReturn(List.of());
        when(syncLogRepository.save(any(SincronizacaoLog.class)))
                .thenThrow(new RuntimeException("banco indisponivel"));

        assertThatCode(() -> {
            SyncResult resultado = syncService.syncAll(true);
            assertThat(resultado.isSkipped()).isFalse();
        }).doesNotThrowAnyException();
    }

    // Stubs para uma competição nova (sem temporadas) que passa pela gravação do campeonato
    private Campeonato stubCampeonatoNovo() {
        Campeonato salvo = Campeonato.builder().id(1L).build();
        when(campeonatoRepository.findByApiId(anyInt())).thenReturn(Optional.empty());
        when(campeonatoRepository.save(any(Campeonato.class))).thenReturn(salvo);
        return salvo;
    }

    private static Temporada temporadaPendente(Campeonato campeonato) {
        return Temporada.builder().id(10L).nome("2023").campeonato(campeonato).build();
    }

    private static FootballApiCompetitionDto competicao(int id, String nome, String pais, FootballApiSeasonDto... seasons) {
        FootballApiCompetitionDto.LeagueInfo liga = new FootballApiCompetitionDto.LeagueInfo();
        liga.setId(id);
        liga.setName(nome);
        FootballApiCompetitionDto.CountryInfo infoPais = new FootballApiCompetitionDto.CountryInfo();
        infoPais.setName(pais);
        return FootballApiCompetitionDto.builder()
                .league(liga)
                .country(infoPais)
                .seasons(List.of(seasons))
                .build();
    }

    private static FootballApiSeasonDto seasonDto(int ano) {
        return FootballApiSeasonDto.builder()
                .year(ano)
                .start(ano + "-04-01")
                .end((ano + 1) + "-12-01")
                .build();
    }

    private static FootballApiTeamDto timeDto(int id, String nome) {
        FootballApiTeamDto.TeamInfo time = new FootballApiTeamDto.TeamInfo();
        time.setId(id);
        time.setName(nome);
        return FootballApiTeamDto.builder().team(time).build();
    }

    private static FootballApiPlayerDto jogadorDto(int id, int teamId, int leagueId, int minutos) {
        FootballApiPlayerDto.PlayerInfo info = new FootballApiPlayerDto.PlayerInfo();
        info.setId(id);
        info.setName("Jogador " + id);

        FootballApiPlayerDto.TeamRef time = new FootballApiPlayerDto.TeamRef();
        time.setId(teamId);
        FootballApiPlayerDto.LeagueRef liga = new FootballApiPlayerDto.LeagueRef();
        liga.setId(leagueId);
        FootballApiPlayerDto.Games jogos = new FootballApiPlayerDto.Games();
        jogos.setMinutes(minutos);
        jogos.setPosition("Attacker");
        jogos.setNumber(9);

        FootballApiPlayerDto.Statistic estatistica = new FootballApiPlayerDto.Statistic();
        estatistica.setTeam(time);
        estatistica.setLeague(liga);
        estatistica.setGames(jogos);

        return FootballApiPlayerDto.builder()
                .player(info)
                .statistics(List.of(estatistica))
                .build();
    }
}
