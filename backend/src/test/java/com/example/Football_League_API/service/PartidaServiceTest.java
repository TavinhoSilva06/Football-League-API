package com.example.Football_League_API.service;

import com.example.Football_League_API.dto.request.PartidaRequestDto;
import com.example.Football_League_API.dto.request.ResultadoRequestDto;
import com.example.Football_League_API.dto.response.PartidaResponseDto;
import com.example.Football_League_API.entity.EstatisticaJogador;
import com.example.Football_League_API.entity.EventoPartida;
import com.example.Football_League_API.entity.Jogador;
import com.example.Football_League_API.entity.Partida;
import com.example.Football_League_API.entity.Temporada;
import com.example.Football_League_API.entity.Time;
import com.example.Football_League_API.enu.StatusPartida;
import com.example.Football_League_API.enu.TipoEvento;
import com.example.Football_League_API.exception.EntityNotFoundException;
import com.example.Football_League_API.mapper.PartidaMapper;
import com.example.Football_League_API.repository.EstatisticaJogadorRepository;
import com.example.Football_League_API.repository.EventoPartidaRepository;
import com.example.Football_League_API.repository.PartidaRepository;
import com.example.Football_League_API.repository.TemporadaRepository;
import com.example.Football_League_API.repository.TimeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PartidaServiceTest {

    @Mock
    private PartidaRepository repository;

    @Mock
    private PartidaMapper mapper;

    @Mock
    private TemporadaRepository temporadaRepository;

    @Mock
    private TimeRepository timeRepository;

    @Mock
    private EventoPartidaRepository eventoRepository;

    @Mock
    private EstatisticaJogadorRepository estatisticaRepository;

    @InjectMocks
    private PartidaService partidaService;

    // ---------- create ----------

    @Test
    void create_quandoMandanteIgualAoVisitante_lancaIllegalArgumentException() {
        PartidaRequestDto dto = PartidaRequestDto.builder()
                .rodada(1).timeMandanteId(10L).timeVisitanteId(10L).build();

        assertThatThrownBy(() -> partidaService.create(1L, dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("mandante não pode ser igual");

        verify(repository, never()).save(any(Partida.class));
    }

    @Test
    void create_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        PartidaRequestDto dto = PartidaRequestDto.builder()
                .rodada(1).timeMandanteId(10L).timeVisitanteId(20L).build();
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> partidaService.create(1L, dto))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Temporada não encontrada");

        verify(repository, never()).save(any(Partida.class));
    }

    @Test
    void create_quandoTimeMandanteNaoExiste_lancaEntityNotFoundException() {
        PartidaRequestDto dto = PartidaRequestDto.builder()
                .rodada(1).timeMandanteId(10L).timeVisitanteId(20L).build();
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(1L, 38)));
        when(timeRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> partidaService.create(1L, dto))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Time não encontrado com ID: 10");

        verify(repository, never()).save(any(Partida.class));
    }

    @Test
    void create_quandoTimeVisitanteNaoExiste_lancaEntityNotFoundException() {
        PartidaRequestDto dto = PartidaRequestDto.builder()
                .rodada(1).timeMandanteId(10L).timeVisitanteId(20L).build();
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(1L, 38)));
        when(timeRepository.findById(10L)).thenReturn(Optional.of(time(10L, "Alpha")));
        when(timeRepository.findById(20L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> partidaService.create(1L, dto))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Time não encontrado com ID: 20");

        verify(repository, never()).save(any(Partida.class));
    }

    @Test
    void create_quandoRodadaAcimaDoNumeroDeRodadas_lancaIllegalArgumentException() {
        PartidaRequestDto dto = PartidaRequestDto.builder()
                .rodada(39).timeMandanteId(10L).timeVisitanteId(20L).build();
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(1L, 38)));
        when(timeRepository.findById(10L)).thenReturn(Optional.of(time(10L, "Alpha")));
        when(timeRepository.findById(20L)).thenReturn(Optional.of(time(20L, "Beta")));

        assertThatThrownBy(() -> partidaService.create(1L, dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Rodada 39 não pode ser criada");

        verify(repository, never()).save(any(Partida.class));
    }

    @Test
    void create_quandoRodadaZero_lancaIllegalArgumentException() {
        PartidaRequestDto dto = PartidaRequestDto.builder()
                .rodada(0).timeMandanteId(10L).timeVisitanteId(20L).build();
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(1L, 38)));
        when(timeRepository.findById(10L)).thenReturn(Optional.of(time(10L, "Alpha")));
        when(timeRepository.findById(20L)).thenReturn(Optional.of(time(20L, "Beta")));

        assertThatThrownBy(() -> partidaService.create(1L, dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Rodada deve ser maior que 0");

        verify(repository, never()).save(any(Partida.class));
    }

    @Test
    void create_quandoDadosValidosSemStatus_salvaPartidaAgendada() {
        Temporada temporada = temporada(1L, 38);
        Time mandante = time(10L, "Alpha");
        Time visitante = time(20L, "Beta");
        PartidaRequestDto dto = PartidaRequestDto.builder()
                .rodada(1).timeMandanteId(10L).timeVisitanteId(20L).build();

        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(timeRepository.findById(10L)).thenReturn(Optional.of(mandante));
        when(timeRepository.findById(20L)).thenReturn(Optional.of(visitante));
        when(mapper.toEntity(dto)).thenReturn(Partida.builder().rodada(1).build());
        when(repository.save(any(Partida.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(any(Partida.class))).thenReturn(PartidaResponseDto.builder().id(99L).build());

        PartidaResponseDto resultado = partidaService.create(1L, dto);

        assertThat(resultado.getId()).isEqualTo(99L);
        verify(repository).save(org.mockito.ArgumentMatchers.argThat((Partida p) ->
                p.getStatus() == StatusPartida.AGENDADA
                        && p.getTemporada() == temporada
                        && p.getTimeMandante() == mandante
                        && p.getTimeVisitante() == visitante));
    }

    @Test
    void create_quandoStatusInformado_mantemStatusInformado() {
        Temporada temporada = temporada(1L, 38);
        PartidaRequestDto dto = PartidaRequestDto.builder()
                .rodada(1).timeMandanteId(10L).timeVisitanteId(20L).build();

        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(timeRepository.findById(10L)).thenReturn(Optional.of(time(10L, "Alpha")));
        when(timeRepository.findById(20L)).thenReturn(Optional.of(time(20L, "Beta")));
        when(mapper.toEntity(dto)).thenReturn(Partida.builder().rodada(1).status(StatusPartida.ADIADA).build());
        when(repository.save(any(Partida.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(any(Partida.class))).thenReturn(PartidaResponseDto.builder().build());

        partidaService.create(1L, dto);

        verify(repository).save(org.mockito.ArgumentMatchers.argThat((Partida p) -> p.getStatus() == StatusPartida.ADIADA));
    }

    // ---------- findAll / findById ----------

    @Test
    void findAll_quandoNaoExistemPartidas_retornaListaVazia() {
        when(repository.findAll()).thenReturn(List.of());

        assertThat(partidaService.findAll()).isEmpty();
    }

    @Test
    void findById_quandoExiste_retornaDto() {
        Partida partida = Partida.builder().id(5L).rodada(3).build();
        when(repository.findById(5L)).thenReturn(Optional.of(partida));
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().id(5L).rodada(3).build());

        PartidaResponseDto resultado = partidaService.findById(5L);

        assertThat(resultado.getId()).isEqualTo(5L);
        assertThat(resultado.getRodada()).isEqualTo(3);
    }

    @Test
    void findById_quandoNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> partidaService.findById(5L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Partida não encontrada com ID: 5");
    }

    // ---------- consultas por temporada ----------

    @Test
    void findByTemporadaId_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> partidaService.findByTemporadaId(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Temporada não encontrada");
    }

    @Test
    void findByTemporadaId_quandoTemporadaExiste_retornaPartidasDaTemporada() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(1L, 38)));
        Partida partida = Partida.builder().id(7L).build();
        when(repository.findByTemporadaId(1L)).thenReturn(List.of(partida));
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().id(7L).build());

        List<PartidaResponseDto> resultado = partidaService.findByTemporadaId(1L);

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getId()).isEqualTo(7L);
    }

    @Test
    void findByTemporadaIdAndRodada_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> partidaService.findByTemporadaIdAndRodada(1L, 2))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void findByTemporadaIdAndRodada_quandoTemporadaExiste_retornaPartidasDaRodada() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(1L, 38)));
        Partida partida = Partida.builder().id(8L).rodada(2).build();
        when(repository.findByTemporadaIdAndRodada(1L, 2)).thenReturn(List.of(partida));
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().id(8L).build());

        List<PartidaResponseDto> resultado = partidaService.findByTemporadaIdAndRodada(1L, 2);

        assertThat(resultado).extracting(PartidaResponseDto::getId).containsExactly(8L);
    }

    @Test
    void findByTemporadaIdAndStatus_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> partidaService.findByTemporadaIdAndStatus(1L, StatusPartida.AGENDADA))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void findByTemporadaIdAndStatus_quandoTemporadaExiste_retornaPartidasComStatus() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(1L, 38)));
        Partida partida = Partida.builder().id(9L).status(StatusPartida.FINALIZADA).build();
        when(repository.findByTemporadaIdAndStatus(1L, StatusPartida.FINALIZADA)).thenReturn(List.of(partida));
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().id(9L).build());

        List<PartidaResponseDto> resultado = partidaService.findByTemporadaIdAndStatus(1L, StatusPartida.FINALIZADA);

        assertThat(resultado).extracting(PartidaResponseDto::getId).containsExactly(9L);
    }

    @Test
    void findByTemporadaIdAndRodadaAndStatus_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> partidaService.findByTemporadaIdAndRodadaAndStatus(1L, 2, StatusPartida.AGENDADA))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void findByTemporadaIdAndRodadaAndStatus_quandoTemporadaExiste_retornaPartidasFiltradas() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(1L, 38)));
        Partida partida = Partida.builder().id(10L).build();
        when(repository.findByTemporadaIdAndRodadaAndStatus(1L, 2, StatusPartida.AGENDADA)).thenReturn(List.of(partida));
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().id(10L).build());

        List<PartidaResponseDto> resultado =
                partidaService.findByTemporadaIdAndRodadaAndStatus(1L, 2, StatusPartida.AGENDADA);

        assertThat(resultado).extracting(PartidaResponseDto::getId).containsExactly(10L);
    }

    // ---------- consultas por time ----------

    @Test
    void findByTimeId_quandoTimeNaoExiste_lancaEntityNotFoundException() {
        when(timeRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> partidaService.findByTimeId(10L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Time não encontrado com ID: 10");
    }

    @Test
    void findByTimeId_quandoTimeExiste_retornaPartidasEmCasaOuFora() {
        when(timeRepository.findById(10L)).thenReturn(Optional.of(time(10L, "Alpha")));
        Partida partida = Partida.builder().id(11L).build();
        when(repository.findByTimeMandanteIdOrTimeVisitanteId(10L, 10L)).thenReturn(List.of(partida));
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().id(11L).build());

        List<PartidaResponseDto> resultado = partidaService.findByTimeId(10L);

        assertThat(resultado).extracting(PartidaResponseDto::getId).containsExactly(11L);
    }

    @Test
    void findByTimeIdAndTemporadaId_quandoTimeNaoExiste_lancaEntityNotFoundException() {
        when(timeRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> partidaService.findByTimeIdAndTemporadaId(10L, 1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Time não encontrado com ID: 10");
    }

    @Test
    void findByTimeIdAndTemporadaId_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(timeRepository.findById(10L)).thenReturn(Optional.of(time(10L, "Alpha")));
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> partidaService.findByTimeIdAndTemporadaId(10L, 1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Temporada não encontrada");
    }

    @Test
    void findByTimeIdAndTemporadaId_quandoPartidaAparecePorDuasConsultas_retornaSemDuplicar() {
        when(timeRepository.findById(10L)).thenReturn(Optional.of(time(10L, "Alpha")));
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(1L, 38)));
        Partida partida = Partida.builder().id(12L).build();
        when(repository.findByTimeMandanteIdAndTemporadaId(10L, 1L)).thenReturn(List.of(partida));
        when(repository.findByTimeVisitanteIdAndTemporadaId(10L, 1L)).thenReturn(List.of(partida));
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().id(12L).build());

        List<PartidaResponseDto> resultado = partidaService.findByTimeIdAndTemporadaId(10L, 1L);

        assertThat(resultado).hasSize(1);
    }

    // ---------- update ----------

    @Test
    void update_quandoPartidaNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> partidaService.update(5L, PartidaRequestDto.builder().build()))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Partida não encontrada com ID: 5");

        verify(repository, never()).save(any(Partida.class));
    }

    @Test
    void update_quandoCamposInformados_atualizaPartidaESalva() {
        Partida partida = Partida.builder().id(5L).rodada(3).local("Antigo").status(StatusPartida.AGENDADA).build();
        when(repository.findById(5L)).thenReturn(Optional.of(partida));
        when(repository.save(partida)).thenReturn(partida);
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().build());
        PartidaRequestDto dto = PartidaRequestDto.builder()
                .rodada(4).golsMandante(2).golsVisitante(1)
                .status(StatusPartida.FINALIZADA).local("Novo").build();

        partidaService.update(5L, dto);

        assertThat(partida.getRodada()).isEqualTo(4);
        assertThat(partida.getGolsMandante()).isEqualTo(2);
        assertThat(partida.getGolsVisitante()).isEqualTo(1);
        assertThat(partida.getStatus()).isEqualTo(StatusPartida.FINALIZADA);
        assertThat(partida.getLocal()).isEqualTo("Novo");
        verify(repository).save(partida);
    }

    @Test
    void update_quandoCamposNulos_mantemValoresOriginais() {
        Partida partida = Partida.builder().id(5L).rodada(3).local("Antigo").status(StatusPartida.AGENDADA).build();
        when(repository.findById(5L)).thenReturn(Optional.of(partida));
        when(repository.save(partida)).thenReturn(partida);
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().build());

        partidaService.update(5L, PartidaRequestDto.builder().build());

        assertThat(partida.getRodada()).isEqualTo(3);
        assertThat(partida.getLocal()).isEqualTo("Antigo");
        assertThat(partida.getStatus()).isEqualTo(StatusPartida.AGENDADA);
    }

    // ---------- delete ----------

    @Test
    void delete_quandoPartidaNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> partidaService.delete(5L))
                .isInstanceOf(EntityNotFoundException.class);

        verify(repository, never()).delete(any(Partida.class));
    }

    @Test
    void delete_quandoPartidaExiste_removePartida() {
        Partida partida = Partida.builder().id(5L).build();
        when(repository.findById(5L)).thenReturn(Optional.of(partida));

        partidaService.delete(5L);

        verify(repository).delete(partida);
    }

    // ---------- registrarResultado ----------

    @Test
    void registrarResultado_quandoPartidaNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> partidaService.registrarResultado(5L, ResultadoRequestDto.builder()
                .golsMandante(1).golsVisitante(0).build()))
                .isInstanceOf(EntityNotFoundException.class);

        verify(repository, never()).save(any(Partida.class));
    }

    @Test
    void registrarResultado_quandoPlacarMandanteDivergeDosEventos_lancaIllegalArgumentException() {
        Temporada temporada = temporada(1L, 38);
        Time mandante = time(10L, "Alpha");
        Time visitante = time(20L, "Beta");
        Partida partida = partida(5L, temporada, mandante, visitante);
        when(repository.findById(5L)).thenReturn(Optional.of(partida));
        when(eventoRepository.findByPartidaId(5L)).thenReturn(List.of(
                golo(jogador(100L, mandante))));

        assertThatThrownBy(() -> partidaService.registrarResultado(5L, ResultadoRequestDto.builder()
                .golsMandante(3).golsVisitante(0).build()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Placar do mandante (3)");

        verify(repository, never()).save(any(Partida.class));
    }

    @Test
    void registrarResultado_quandoPlacarVisitanteDivergeDosEventos_lancaIllegalArgumentException() {
        Temporada temporada = temporada(1L, 38);
        Time mandante = time(10L, "Alpha");
        Time visitante = time(20L, "Beta");
        Partida partida = partida(5L, temporada, mandante, visitante);
        when(repository.findById(5L)).thenReturn(Optional.of(partida));
        when(eventoRepository.findByPartidaId(5L)).thenReturn(List.of());

        assertThatThrownBy(() -> partidaService.registrarResultado(5L, ResultadoRequestDto.builder()
                .golsMandante(0).golsVisitante(2).build()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Placar do visitante (2)");

        verify(repository, never()).save(any(Partida.class));
    }

    @Test
    void registrarResultado_quandoPlacarBateComEventos_finalizaPartidaComOsGols() {
        Temporada temporada = temporada(1L, 38);
        Time mandante = time(10L, "Alpha");
        Time visitante = time(20L, "Beta");
        Partida partida = partida(5L, temporada, mandante, visitante);
        Jogador atacante = jogador(100L, mandante);
        when(repository.findById(5L)).thenReturn(Optional.of(partida));
        when(eventoRepository.findByPartidaId(5L)).thenReturn(List.of(golo(atacante), golo(atacante)));
        when(repository.save(partida)).thenReturn(partida);
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().build());

        partidaService.registrarResultado(5L, ResultadoRequestDto.builder()
                .golsMandante(2).golsVisitante(0).build());

        assertThat(partida.getGolsMandante()).isEqualTo(2);
        assertThat(partida.getGolsVisitante()).isEqualTo(0);
        assertThat(partida.getStatus()).isEqualTo(StatusPartida.FINALIZADA);
        verify(repository).save(partida);
    }

    @Test
    void registrarResultado_quandoPlacarNaoInformado_usaGolsDosEventos() {
        Temporada temporada = temporada(1L, 38);
        Time mandante = time(10L, "Alpha");
        Time visitante = time(20L, "Beta");
        Partida partida = partida(5L, temporada, mandante, visitante);
        when(repository.findById(5L)).thenReturn(Optional.of(partida));
        when(eventoRepository.findByPartidaId(5L)).thenReturn(List.of(golo(jogador(100L, visitante))));
        when(repository.save(partida)).thenReturn(partida);
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().build());

        partidaService.registrarResultado(5L, ResultadoRequestDto.builder().build());

        assertThat(partida.getGolsMandante()).isEqualTo(0);
        assertThat(partida.getGolsVisitante()).isEqualTo(1);
        assertThat(partida.getStatus()).isEqualTo(StatusPartida.FINALIZADA);
    }

    @Test
    void registrarResultado_quandoJogadorComEstatistica_incrementaNumeroDeJogos() {
        Temporada temporada = temporada(1L, 38);
        Time mandante = time(10L, "Alpha");
        Time visitante = time(20L, "Beta");
        Partida partida = partida(5L, temporada, mandante, visitante);
        Jogador jogador = jogador(100L, mandante);
        EstatisticaJogador estatistica = EstatisticaJogador.builder()
                .jogador(jogador).temporada(temporada).jogos(4).gols(0).build();
        when(repository.findById(5L)).thenReturn(Optional.of(partida));
        when(eventoRepository.findByPartidaId(5L)).thenReturn(List.of(golo(jogador)));
        when(repository.save(partida)).thenReturn(partida);
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().build());
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(100L, 1L)).thenReturn(Optional.of(estatistica));

        partidaService.registrarResultado(5L, ResultadoRequestDto.builder()
                .golsMandante(1).golsVisitante(0).build());

        assertThat(estatistica.getJogos()).isEqualTo(5);
        verify(estatisticaRepository).save(estatistica);
    }

    @Test
    void registrarResultado_quandoJogadorSemEstatistica_naoSalvaEstatistica() {
        Temporada temporada = temporada(1L, 38);
        Time mandante = time(10L, "Alpha");
        Time visitante = time(20L, "Beta");
        Partida partida = partida(5L, temporada, mandante, visitante);
        Jogador jogador = jogador(100L, mandante);
        when(repository.findById(5L)).thenReturn(Optional.of(partida));
        when(eventoRepository.findByPartidaId(5L)).thenReturn(List.of(golo(jogador)));
        when(repository.save(partida)).thenReturn(partida);
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().build());
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(100L, 1L)).thenReturn(Optional.empty());

        partidaService.registrarResultado(5L, ResultadoRequestDto.builder()
                .golsMandante(1).golsVisitante(0).build());

        verify(estatisticaRepository, never()).save(any(EstatisticaJogador.class));
    }

    // ---------- helpers ----------

    private static Temporada temporada(Long id, Integer numRodadas) {
        return Temporada.builder().id(id).numRodadas(numRodadas).build();
    }

    private static Time time(Long id, String nome) {
        return Time.builder().id(id).nome(nome).build();
    }

    private static Jogador jogador(Long id, Time time) {
        return Jogador.builder().id(id).time(time).nome("Jogador " + id).build();
    }

    private static Partida partida(Long id, Temporada temporada, Time mandante, Time visitante) {
        return Partida.builder()
                .id(id)
                .temporada(temporada)
                .timeMandante(mandante)
                .timeVisitante(visitante)
                .status(StatusPartida.AGENDADA)
                .build();
    }

    private static EventoPartida golo(Jogador jogador) {
        return EventoPartida.builder().jogador(jogador).tipo(TipoEvento.GOLO).build();
    }
}
