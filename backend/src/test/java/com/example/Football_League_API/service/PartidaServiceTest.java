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
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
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
    private PartidaService service;

    // ---------- create ----------

    @Test
    void create_quandoDadosValidosSemStatus_salvaPartidaAgendada() {
        PartidaRequestDto dto = requestDto(1, 10L, 20L, null);
        Temporada temporada = temporada(1L, 38);
        Time mandante = time(10L);
        Time visitante = time(20L);
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(timeRepository.findById(10L)).thenReturn(Optional.of(mandante));
        when(timeRepository.findById(20L)).thenReturn(Optional.of(visitante));
        when(mapper.toEntity(dto)).thenReturn(Partida.builder().rodada(1).build());
        when(repository.save(any(Partida.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(any(Partida.class))).thenReturn(PartidaResponseDto.builder().build());

        service.create(1L, dto);

        ArgumentCaptor<Partida> salva = ArgumentCaptor.forClass(Partida.class);
        verify(repository).save(salva.capture());
        assertThat(salva.getValue().getStatus()).isEqualTo(StatusPartida.AGENDADA);
        assertThat(salva.getValue().getTemporada()).isEqualTo(temporada);
        assertThat(salva.getValue().getTimeMandante()).isEqualTo(mandante);
        assertThat(salva.getValue().getTimeVisitante()).isEqualTo(visitante);
    }

    @Test
    void create_quandoStatusInformado_mantemStatusInformado() {
        PartidaRequestDto dto = requestDto(1, 10L, 20L, StatusPartida.ADIADA);
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(1L, 38)));
        when(timeRepository.findById(10L)).thenReturn(Optional.of(time(10L)));
        when(timeRepository.findById(20L)).thenReturn(Optional.of(time(20L)));
        when(mapper.toEntity(dto)).thenReturn(Partida.builder().rodada(1).status(StatusPartida.ADIADA).build());
        when(repository.save(any(Partida.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(any(Partida.class))).thenReturn(PartidaResponseDto.builder().build());

        service.create(1L, dto);

        ArgumentCaptor<Partida> salva = ArgumentCaptor.forClass(Partida.class);
        verify(repository).save(salva.capture());
        assertThat(salva.getValue().getStatus()).isEqualTo(StatusPartida.ADIADA);
    }

    @Test
    void create_quandoMandanteIgualAoVisitante_lancaIllegalArgumentException() {
        PartidaRequestDto dto = requestDto(1, 10L, 10L, null);

        assertThatThrownBy(() -> service.create(1L, dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Time mandante não pode ser igual ao time visitante");
        verify(temporadaRepository, never()).findById(any());
        verify(repository, never()).save(any());
    }

    @Test
    void create_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(1L, requestDto(1, 10L, 20L, null)))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Temporada não encontrada com ID: 1");
        verify(repository, never()).save(any());
    }

    @Test
    void create_quandoTimeMandanteNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(1L, 38)));
        when(timeRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(1L, requestDto(1, 10L, 20L, null)))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Time não encontrado com ID: 10");
        verify(repository, never()).save(any());
    }

    @Test
    void create_quandoTimeVisitanteNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(1L, 38)));
        when(timeRepository.findById(10L)).thenReturn(Optional.of(time(10L)));
        when(timeRepository.findById(20L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(1L, requestDto(1, 10L, 20L, null)))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Time não encontrado com ID: 20");
        verify(repository, never()).save(any());
    }

    @Test
    void create_quandoRodadaAcimaDoNumeroDeRodadas_lancaIllegalArgumentException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(1L, 38)));
        when(timeRepository.findById(10L)).thenReturn(Optional.of(time(10L)));
        when(timeRepository.findById(20L)).thenReturn(Optional.of(time(20L)));

        assertThatThrownBy(() -> service.create(1L, requestDto(39, 10L, 20L, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Rodada 39 não pode ser criada. Temporada tem apenas 38 rodadas.");
        verify(repository, never()).save(any());
    }

    @Test
    void create_quandoRodadaZero_lancaIllegalArgumentException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(1L, 38)));
        when(timeRepository.findById(10L)).thenReturn(Optional.of(time(10L)));
        when(timeRepository.findById(20L)).thenReturn(Optional.of(time(20L)));

        assertThatThrownBy(() -> service.create(1L, requestDto(0, 10L, 20L, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Rodada deve ser maior que 0");
        verify(repository, never()).save(any());
    }

    // ---------- findAll / findById ----------

    @Test
    void findAll_quandoNaoExistemPartidas_retornaListaVazia() {
        when(repository.findAll()).thenReturn(List.of());

        List<PartidaResponseDto> result = service.findAll();

        assertThat(result).isEmpty();
    }

    @Test
    void findAll_quandoExistemPartidas_retornaDtosMapeados() {
        Partida p1 = partida(1L, temporada(1L, 38), 1, StatusPartida.AGENDADA);
        Partida p2 = partida(2L, temporada(1L, 38), 2, StatusPartida.AGENDADA);
        when(repository.findAll()).thenReturn(List.of(p1, p2));
        when(mapper.toResponseDto(p1)).thenReturn(PartidaResponseDto.builder().id(1L).build());
        when(mapper.toResponseDto(p2)).thenReturn(PartidaResponseDto.builder().id(2L).build());

        List<PartidaResponseDto> result = service.findAll();

        assertThat(result).extracting(PartidaResponseDto::getId).containsExactly(1L, 2L);
    }

    @Test
    void findById_quandoExiste_retornaDto() {
        Partida partida = partida(1L, temporada(1L, 38), 1, StatusPartida.AGENDADA);
        PartidaResponseDto dto = PartidaResponseDto.builder().id(1L).build();
        when(repository.findById(1L)).thenReturn(Optional.of(partida));
        when(mapper.toResponseDto(partida)).thenReturn(dto);

        PartidaResponseDto result = service.findById(1L);

        assertThat(result).isSameAs(dto);
    }

    @Test
    void findById_quandoNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Partida não encontrada com ID: 1");
    }

    // ---------- consultas por temporada ----------

    @Test
    void findByTemporadaId_quandoTemporadaExiste_retornaPartidasDaTemporada() {
        Partida partida = partida(1L, temporada(1L, 38), 1, StatusPartida.AGENDADA);
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(1L, 38)));
        when(repository.findByTemporadaId(1L)).thenReturn(List.of(partida));
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().id(1L).build());

        List<PartidaResponseDto> result = service.findByTemporadaId(1L);

        assertThat(result).extracting(PartidaResponseDto::getId).containsExactly(1L);
    }

    @Test
    void findByTemporadaId_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByTemporadaId(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Temporada não encontrada com ID: 1");
        verify(repository, never()).findByTemporadaId(any());
    }

    @Test
    void findByTemporadaIdAndRodada_quandoTemporadaExiste_retornaPartidasDaRodada() {
        Partida partida = partida(1L, temporada(1L, 38), 3, StatusPartida.AGENDADA);
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(1L, 38)));
        when(repository.findByTemporadaIdAndRodada(1L, 3)).thenReturn(List.of(partida));
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().id(1L).rodada(3).build());

        List<PartidaResponseDto> result = service.findByTemporadaIdAndRodada(1L, 3);

        assertThat(result).extracting(PartidaResponseDto::getRodada).containsExactly(3);
    }

    @Test
    void findByTemporadaIdAndRodada_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByTemporadaIdAndRodada(1L, 3))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Temporada não encontrada com ID: 1");
        verify(repository, never()).findByTemporadaIdAndRodada(any(), any());
    }

    @Test
    void findByTemporadaIdAndStatus_quandoTemporadaExiste_retornaPartidasComStatus() {
        Partida partida = partida(1L, temporada(1L, 38), 1, StatusPartida.FINALIZADA);
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(1L, 38)));
        when(repository.findByTemporadaIdAndStatus(1L, StatusPartida.FINALIZADA)).thenReturn(List.of(partida));
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().status(StatusPartida.FINALIZADA).build());

        List<PartidaResponseDto> result = service.findByTemporadaIdAndStatus(1L, StatusPartida.FINALIZADA);

        assertThat(result).extracting(PartidaResponseDto::getStatus).containsExactly(StatusPartida.FINALIZADA);
    }

    @Test
    void findByTemporadaIdAndStatus_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByTemporadaIdAndStatus(1L, StatusPartida.FINALIZADA))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Temporada não encontrada com ID: 1");
        verify(repository, never()).findByTemporadaIdAndStatus(any(), any());
    }

    @Test
    void findByTemporadaIdAndRodadaAndStatus_quandoTemporadaExiste_retornaPartidasFiltradas() {
        Partida partida = partida(1L, temporada(1L, 38), 2, StatusPartida.AGENDADA);
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(1L, 38)));
        when(repository.findByTemporadaIdAndRodadaAndStatus(1L, 2, StatusPartida.AGENDADA)).thenReturn(List.of(partida));
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().id(1L).build());

        List<PartidaResponseDto> result = service.findByTemporadaIdAndRodadaAndStatus(1L, 2, StatusPartida.AGENDADA);

        assertThat(result).extracting(PartidaResponseDto::getId).containsExactly(1L);
    }

    @Test
    void findByTemporadaIdAndRodadaAndStatus_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByTemporadaIdAndRodadaAndStatus(1L, 2, StatusPartida.AGENDADA))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Temporada não encontrada com ID: 1");
        verify(repository, never()).findByTemporadaIdAndRodadaAndStatus(any(), any(), any());
    }

    // ---------- consultas por time ----------

    @Test
    void findByTimeId_quandoTimeExiste_retornaPartidasEmCasaOuFora() {
        Partida partida = partida(1L, temporada(1L, 38), 1, StatusPartida.AGENDADA);
        when(timeRepository.findById(10L)).thenReturn(Optional.of(time(10L)));
        when(repository.findByTimeMandanteIdOrTimeVisitanteId(10L, 10L)).thenReturn(List.of(partida));
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().id(1L).build());

        List<PartidaResponseDto> result = service.findByTimeId(10L);

        assertThat(result).extracting(PartidaResponseDto::getId).containsExactly(1L);
    }

    @Test
    void findByTimeId_quandoTimeNaoExiste_lancaEntityNotFoundException() {
        when(timeRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByTimeId(10L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Time não encontrado com ID: 10");
        verify(repository, never()).findByTimeMandanteIdOrTimeVisitanteId(any(), any());
    }

    @Test
    void findByTimeIdAndTemporadaId_quandoPartidaAparecePorDuasConsultas_retornaSemDuplicar() {
        Partida partida = partida(1L, temporada(1L, 38), 1, StatusPartida.AGENDADA);
        when(timeRepository.findById(10L)).thenReturn(Optional.of(time(10L)));
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(1L, 38)));
        when(repository.findByTimeMandanteIdAndTemporadaId(10L, 1L)).thenReturn(List.of(partida));
        when(repository.findByTimeVisitanteIdAndTemporadaId(10L, 1L)).thenReturn(List.of(partida));
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().id(1L).build());

        List<PartidaResponseDto> result = service.findByTimeIdAndTemporadaId(10L, 1L);

        assertThat(result).hasSize(1);
        verify(mapper, times(1)).toResponseDto(partida);
    }

    @Test
    void findByTimeIdAndTemporadaId_quandoTimeNaoExiste_lancaEntityNotFoundException() {
        when(timeRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByTimeIdAndTemporadaId(10L, 1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Time não encontrado com ID: 10");
        verify(repository, never()).findByTimeMandanteIdAndTemporadaId(any(), any());
    }

    @Test
    void findByTimeIdAndTemporadaId_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(timeRepository.findById(10L)).thenReturn(Optional.of(time(10L)));
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByTimeIdAndTemporadaId(10L, 1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Temporada não encontrada com ID: 1");
        verify(repository, never()).findByTimeMandanteIdAndTemporadaId(any(), any());
    }

    // ---------- update ----------

    @Test
    void update_quandoCamposInformados_atualizaPartidaESalva() {
        Partida partida = partida(1L, temporada(1L, 38), 1, StatusPartida.AGENDADA);
        PartidaRequestDto dto = PartidaRequestDto.builder()
                .rodada(5)
                .dataHora(LocalDateTime.of(2026, 5, 10, 16, 0))
                .golsMandante(2)
                .golsVisitante(1)
                .status(StatusPartida.FINALIZADA)
                .local("Estadio Central")
                .build();
        when(repository.findById(1L)).thenReturn(Optional.of(partida));
        when(repository.save(partida)).thenReturn(partida);
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().id(1L).build());

        service.update(1L, dto);

        assertThat(partida.getRodada()).isEqualTo(5);
        assertThat(partida.getDataHora()).isEqualTo(LocalDateTime.of(2026, 5, 10, 16, 0));
        assertThat(partida.getGolsMandante()).isEqualTo(2);
        assertThat(partida.getGolsVisitante()).isEqualTo(1);
        assertThat(partida.getStatus()).isEqualTo(StatusPartida.FINALIZADA);
        assertThat(partida.getLocal()).isEqualTo("Estadio Central");
        verify(repository).save(partida);
    }

    @Test
    void update_quandoCamposNulos_mantemValoresOriginais() {
        Partida partida = partida(1L, temporada(1L, 38), 4, StatusPartida.AGENDADA);
        partida.setLocal("Estadio Antigo");
        partida.setGolsMandante(1);
        LocalDateTime dataOriginal = LocalDateTime.of(2026, 4, 1, 20, 0);
        partida.setDataHora(dataOriginal);
        PartidaRequestDto dto = PartidaRequestDto.builder().build();
        when(repository.findById(1L)).thenReturn(Optional.of(partida));
        when(repository.save(partida)).thenReturn(partida);
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().id(1L).build());

        service.update(1L, dto);

        assertThat(partida.getRodada()).isEqualTo(4);
        assertThat(partida.getDataHora()).isEqualTo(dataOriginal);
        assertThat(partida.getGolsMandante()).isEqualTo(1);
        assertThat(partida.getGolsVisitante()).isNull();
        assertThat(partida.getStatus()).isEqualTo(StatusPartida.AGENDADA);
        assertThat(partida.getLocal()).isEqualTo("Estadio Antigo");
    }

    @Test
    void update_quandoPartidaNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(1L, PartidaRequestDto.builder().rodada(2).build()))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Partida não encontrada com ID: 1");
        verify(repository, never()).save(any());
    }

    // ---------- delete ----------

    @Test
    void delete_quandoPartidaExiste_removePartida() {
        Partida partida = partida(1L, temporada(1L, 38), 1, StatusPartida.AGENDADA);
        when(repository.findById(1L)).thenReturn(Optional.of(partida));

        service.delete(1L);

        verify(repository).delete(partida);
    }

    @Test
    void delete_quandoPartidaNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Partida não encontrada com ID: 1");
        verify(repository, never()).delete(any());
    }

    // ---------- registrarResultado ----------

    @Test
    void registrarResultado_quandoPartidaNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.registrarResultado(1L, resultado(2, 1)))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Partida não encontrada com ID: 1");
        verify(eventoRepository, never()).findByPartidaId(any());
    }

    @Test
    void registrarResultado_quandoPlacarBateComEventos_finalizaPartidaComOsGols() {
        Temporada temporada = temporada(1L, 38);
        Partida partida = partidaComTimes(1L, temporada);
        List<EventoPartida> eventos = List.of(
                gol(1L, partida, jogador(100L, time(10L)), temporada),
                gol(2L, partida, jogador(100L, time(10L)), temporada),
                gol(3L, partida, jogador(200L, time(20L)), temporada));
        when(repository.findById(1L)).thenReturn(Optional.of(partida));
        when(eventoRepository.findByPartidaId(1L)).thenReturn(eventos);
        when(repository.save(partida)).thenReturn(partida);
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().id(1L).build());

        service.registrarResultado(1L, resultado(2, 1));

        assertThat(partida.getGolsMandante()).isEqualTo(2);
        assertThat(partida.getGolsVisitante()).isEqualTo(1);
        assertThat(partida.getStatus()).isEqualTo(StatusPartida.FINALIZADA);
        verify(repository).save(partida);
    }

    @Test
    void registrarResultado_quandoPlacarNaoInformado_usaGolsDosEventos() {
        Temporada temporada = temporada(1L, 38);
        Partida partida = partidaComTimes(1L, temporada);
        List<EventoPartida> eventos = List.of(
                gol(1L, partida, jogador(100L, time(10L)), temporada),
                gol(2L, partida, jogador(100L, time(10L)), temporada),
                gol(3L, partida, jogador(200L, time(20L)), temporada));
        when(repository.findById(1L)).thenReturn(Optional.of(partida));
        when(eventoRepository.findByPartidaId(1L)).thenReturn(eventos);
        when(repository.save(partida)).thenReturn(partida);
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().id(1L).build());

        service.registrarResultado(1L, ResultadoRequestDto.builder().build());

        assertThat(partida.getGolsMandante()).isEqualTo(2);
        assertThat(partida.getGolsVisitante()).isEqualTo(1);
        assertThat(partida.getStatus()).isEqualTo(StatusPartida.FINALIZADA);
    }

    @Test
    void registrarResultado_quandoPlacarMandanteDivergeDosEventos_lancaIllegalArgumentException() {
        Temporada temporada = temporada(1L, 38);
        Partida partida = partidaComTimes(1L, temporada);
        List<EventoPartida> eventos = List.of(
                gol(1L, partida, jogador(100L, time(10L)), temporada),
                gol(2L, partida, jogador(100L, time(10L)), temporada));
        when(repository.findById(1L)).thenReturn(Optional.of(partida));
        when(eventoRepository.findByPartidaId(1L)).thenReturn(eventos);

        assertThatThrownBy(() -> service.registrarResultado(1L, resultado(3, 0)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Placar do mandante (3) não corresponde aos eventos registrados (2 gols)");
        verify(repository, never()).save(any());
    }

    @Test
    void registrarResultado_quandoPlacarVisitanteDivergeDosEventos_lancaIllegalArgumentException() {
        Temporada temporada = temporada(1L, 38);
        Partida partida = partidaComTimes(1L, temporada);
        List<EventoPartida> eventos = List.of(gol(1L, partida, jogador(200L, time(20L)), temporada));
        when(repository.findById(1L)).thenReturn(Optional.of(partida));
        when(eventoRepository.findByPartidaId(1L)).thenReturn(eventos);

        assertThatThrownBy(() -> service.registrarResultado(1L, resultado(0, 0)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Placar do visitante (0) não corresponde aos eventos registrados (1 gols)");
        verify(repository, never()).save(any());
    }

    @Test
    void registrarResultado_quandoJogadorComEstatistica_incrementaNumeroDeJogos() {
        Temporada temporada = temporada(1L, 38);
        Partida partida = partidaComTimes(1L, temporada);
        Jogador jogador = jogador(100L, time(10L));
        EstatisticaJogador stats = EstatisticaJogador.builder().id(7L).jogador(jogador).temporada(temporada).jogos(3).build();
        when(repository.findById(1L)).thenReturn(Optional.of(partida));
        when(eventoRepository.findByPartidaId(1L)).thenReturn(List.of(gol(1L, partida, jogador, temporada)));
        when(repository.save(partida)).thenReturn(partida);
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(100L, 1L)).thenReturn(Optional.of(stats));
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().id(1L).build());

        service.registrarResultado(1L, resultado(1, 0));

        assertThat(stats.getJogos()).isEqualTo(4);
        verify(estatisticaRepository).save(stats);
    }

    @Test
    void registrarResultado_quandoJogadorSemEstatistica_naoSalvaEstatistica() {
        Temporada temporada = temporada(1L, 38);
        Partida partida = partidaComTimes(1L, temporada);
        Jogador jogador = jogador(100L, time(10L));
        when(repository.findById(1L)).thenReturn(Optional.of(partida));
        when(eventoRepository.findByPartidaId(1L)).thenReturn(List.of(gol(1L, partida, jogador, temporada)));
        when(repository.save(partida)).thenReturn(partida);
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(100L, 1L)).thenReturn(Optional.empty());
        when(mapper.toResponseDto(partida)).thenReturn(PartidaResponseDto.builder().id(1L).build());

        service.registrarResultado(1L, resultado(1, 0));

        verify(estatisticaRepository, never()).save(any());
    }

    // ---------- helpers ----------

    private static PartidaRequestDto requestDto(Integer rodada, Long mandanteId, Long visitanteId, StatusPartida status) {
        return PartidaRequestDto.builder()
                .rodada(rodada)
                .timeMandanteId(mandanteId)
                .timeVisitanteId(visitanteId)
                .status(status)
                .build();
    }

    private static ResultadoRequestDto resultado(Integer golsMandante, Integer golsVisitante) {
        return ResultadoRequestDto.builder().golsMandante(golsMandante).golsVisitante(golsVisitante).build();
    }

    private static Temporada temporada(Long id, Integer numRodadas) {
        return Temporada.builder().id(id).nome("2024").numRodadas(numRodadas).build();
    }

    private static Time time(Long id) {
        return Time.builder().id(id).nome("Time " + id).build();
    }

    private static Partida partida(Long id, Temporada temporada, Integer rodada, StatusPartida status) {
        return Partida.builder()
                .id(id)
                .temporada(temporada)
                .rodada(rodada)
                .status(status)
                .timeMandante(time(id * 10))
                .timeVisitante(time(id * 10 + 1))
                .build();
    }

    private static Partida partidaComTimes(Long id, Temporada temporada) {
        return Partida.builder()
                .id(id)
                .temporada(temporada)
                .rodada(1)
                .status(StatusPartida.AGENDADA)
                .timeMandante(time(10L))
                .timeVisitante(time(20L))
                .build();
    }

    private static Jogador jogador(Long id, Time time) {
        return Jogador.builder().id(id).nome("Jogador " + id).time(time).build();
    }

    private static EventoPartida gol(Long id, Partida partida, Jogador jogador, Temporada temporada) {
        return EventoPartida.builder()
                .id(id)
                .partida(partida)
                .jogador(jogador)
                .temporada(temporada)
                .tipo(TipoEvento.GOLO)
                .build();
    }
}
