package com.example.Football_League_API.service;

import com.example.Football_League_API.dto.request.TemporadaRequestDto;
import com.example.Football_League_API.dto.response.TemporadaResponseDto;
import com.example.Football_League_API.entity.Campeonato;
import com.example.Football_League_API.entity.Partida;
import com.example.Football_League_API.entity.Temporada;
import com.example.Football_League_API.enu.StatusPartida;
import com.example.Football_League_API.enu.StatusTemporada;
import com.example.Football_League_API.exception.EntityNotFoundException;
import com.example.Football_League_API.mapper.TemporadaMapper;
import com.example.Football_League_API.repository.CampeonatoRepository;
import com.example.Football_League_API.repository.PartidaRepository;
import com.example.Football_League_API.repository.TemporadaRepository;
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
class TemporadaServiceTest {

    @Mock
    private TemporadaRepository repository;

    @Mock
    private CampeonatoRepository campeonatoRepository;

    @Mock
    private PartidaRepository partidaRepository;

    @Mock
    private TemporadaMapper mapper;

    @InjectMocks
    private TemporadaService temporadaService;

    @Test
    void findAll_quandoExistemTemporadas_retornaDtosDeTodas() {
        Temporada t2025 = temporada(1L, "2025", StatusTemporada.ENCERRADA, 38);
        Temporada t2026 = temporada(2L, "2026", StatusTemporada.EM_ANDAMENTO, 38);
        TemporadaResponseDto dto2025 = dto(1L, "2025");
        TemporadaResponseDto dto2026 = dto(2L, "2026");

        when(repository.findAll()).thenReturn(List.of(t2025, t2026));
        when(mapper.toResponseDto(t2025)).thenReturn(dto2025);
        when(mapper.toResponseDto(t2026)).thenReturn(dto2026);

        List<TemporadaResponseDto> resultado = temporadaService.findAll();

        assertThat(resultado).containsExactly(dto2025, dto2026);
    }

    @Test
    void findAll_quandoNaoExistemTemporadas_retornaListaVazia() {
        when(repository.findAll()).thenReturn(List.of());

        List<TemporadaResponseDto> resultado = temporadaService.findAll();

        assertThat(resultado).isEmpty();
    }

    @Test
    void findByCampeonato_quandoCampeonatoExiste_retornaTemporadasDoCampeonato() {
        Campeonato campeonato = campeonato(1L);
        Temporada temporada = temporada(10L, "2026", StatusTemporada.EM_ANDAMENTO, 38);
        TemporadaResponseDto dto = dto(10L, "2026");

        when(campeonatoRepository.findById(1L)).thenReturn(Optional.of(campeonato));
        when(repository.findByCampeonatoId(1L)).thenReturn(List.of(temporada));
        when(mapper.toResponseDto(temporada)).thenReturn(dto);

        List<TemporadaResponseDto> resultado = temporadaService.findByCampeonato(1L);

        assertThat(resultado).containsExactly(dto);
    }

    @Test
    void findByCampeonato_quandoCampeonatoNaoExiste_lancaEntityNotFoundException() {
        when(campeonatoRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> temporadaService.findByCampeonato(9L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("9");
        verify(repository, never()).findByCampeonatoId(any());
    }

    @Test
    void findById_quandoExiste_retornaDto() {
        Temporada temporada = temporada(1L, "2026", StatusTemporada.EM_ANDAMENTO, 38);
        TemporadaResponseDto dto = dto(1L, "2026");

        when(repository.findById(1L)).thenReturn(Optional.of(temporada));
        when(mapper.toResponseDto(temporada)).thenReturn(dto);

        TemporadaResponseDto resultado = temporadaService.findById(1L);

        assertThat(resultado).isSameAs(dto);
    }

    @Test
    void findById_quandoNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> temporadaService.findById(99L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("99");
        verify(mapper, never()).toResponseDto(any());
    }

    @Test
    void create_quandoCampeonatoExiste_salvaTemporadaERetornaDto() {
        Campeonato campeonato = campeonato(1L);
        TemporadaRequestDto request = TemporadaRequestDto.builder().nome("2026").numRodadas(38).build();
        Temporada novaEntidade = temporada(null, "2026", StatusTemporada.PLANEJADA, 38);
        Temporada salva = temporada(5L, "2026", StatusTemporada.PLANEJADA, 38);
        TemporadaResponseDto dto = dto(5L, "2026");

        when(campeonatoRepository.findById(1L)).thenReturn(Optional.of(campeonato));
        when(mapper.toEntity(request, campeonato)).thenReturn(novaEntidade);
        when(repository.save(novaEntidade)).thenReturn(salva);
        when(mapper.toResponseDto(salva)).thenReturn(dto);

        TemporadaResponseDto resultado = temporadaService.create(1L, request);

        assertThat(resultado).isSameAs(dto);
        verify(repository).save(novaEntidade);
    }

    @Test
    void create_quandoCampeonatoNaoExiste_lancaEntityNotFoundException() {
        TemporadaRequestDto request = TemporadaRequestDto.builder().nome("2026").build();

        when(campeonatoRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> temporadaService.create(9L, request))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("9");
        verify(repository, never()).save(any());
    }

    @Test
    void update_quandoTemporadaExiste_atualizaEntidadeESalva() {
        Temporada existente = temporada(1L, "2025", StatusTemporada.PLANEJADA, 38);
        TemporadaRequestDto request = TemporadaRequestDto.builder()
                .nome("2026").status(StatusTemporada.EM_ANDAMENTO).build();
        TemporadaResponseDto dto = dto(1L, "2026");

        when(repository.findById(1L)).thenReturn(Optional.of(existente));
        when(repository.save(any(Temporada.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(existente)).thenReturn(dto);

        TemporadaResponseDto resultado = temporadaService.update(1L, request);

        assertThat(resultado).isSameAs(dto);
        verify(mapper).updateEntity(request, existente);
        verify(repository).save(existente);
    }

    @Test
    void update_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        TemporadaRequestDto request = TemporadaRequestDto.builder().nome("2026").build();

        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> temporadaService.update(99L, request))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("99");
        verify(mapper, never()).updateEntity(any(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void delete_quandoTemporadaExiste_removeTemporada() {
        Temporada temporada = temporada(1L, "2026", StatusTemporada.EM_ANDAMENTO, 38);

        when(repository.findById(1L)).thenReturn(Optional.of(temporada));

        temporadaService.delete(1L);

        verify(repository).delete(temporada);
    }

    @Test
    void delete_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> temporadaService.delete(99L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("99");
        verify(repository, never()).delete(any());
    }

    @Test
    void isCompleta_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> temporadaService.isCompleta(99L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void isCompleta_quandoNumRodadasNulo_retornaFalso() {
        Temporada temporada = temporada(1L, "2026", StatusTemporada.EM_ANDAMENTO, null);
        temporada.setPartidas(List.of(partida(1, StatusPartida.FINALIZADA)));

        when(repository.findById(1L)).thenReturn(Optional.of(temporada));

        assertThat(temporadaService.isCompleta(1L)).isFalse();
    }

    @Test
    void isCompleta_quandoNumRodadasZero_retornaFalso() {
        Temporada temporada = temporada(1L, "2026", StatusTemporada.EM_ANDAMENTO, 0);
        temporada.setPartidas(List.of(partida(1, StatusPartida.FINALIZADA)));

        when(repository.findById(1L)).thenReturn(Optional.of(temporada));

        assertThat(temporadaService.isCompleta(1L)).isFalse();
    }

    @Test
    void isCompleta_quandoListaDePartidasNula_retornaFalso() {
        Temporada temporada = temporada(1L, "2026", StatusTemporada.EM_ANDAMENTO, 2);
        temporada.setPartidas(null);

        when(repository.findById(1L)).thenReturn(Optional.of(temporada));

        assertThat(temporadaService.isCompleta(1L)).isFalse();
    }

    @Test
    void isCompleta_quandoSemPartidas_retornaFalso() {
        Temporada temporada = temporada(1L, "2026", StatusTemporada.EM_ANDAMENTO, 2);
        temporada.setPartidas(List.of());

        when(repository.findById(1L)).thenReturn(Optional.of(temporada));

        assertThat(temporadaService.isCompleta(1L)).isFalse();
    }

    @Test
    void isCompleta_quandoRodadaMaximaDiferenteDeNumRodadas_retornaFalso() {
        Temporada temporada = temporada(1L, "2026", StatusTemporada.EM_ANDAMENTO, 3);
        temporada.setPartidas(List.of(
                partida(1, StatusPartida.FINALIZADA),
                partida(2, StatusPartida.FINALIZADA)));

        when(repository.findById(1L)).thenReturn(Optional.of(temporada));

        assertThat(temporadaService.isCompleta(1L)).isFalse();
    }

    @Test
    void isCompleta_quandoExistePartidaNaoFinalizada_retornaFalso() {
        Temporada temporada = temporada(1L, "2026", StatusTemporada.EM_ANDAMENTO, 2);
        temporada.setPartidas(List.of(
                partida(1, StatusPartida.FINALIZADA),
                partida(2, StatusPartida.AGENDADA)));

        when(repository.findById(1L)).thenReturn(Optional.of(temporada));

        assertThat(temporadaService.isCompleta(1L)).isFalse();
    }

    @Test
    void isCompleta_quandoTodasAsPartidasFinalizadasAteUltimaRodada_retornaVerdadeiro() {
        Temporada temporada = temporada(1L, "2026", StatusTemporada.EM_ANDAMENTO, 2);
        temporada.setPartidas(List.of(
                partida(1, StatusPartida.FINALIZADA),
                partida(2, StatusPartida.FINALIZADA)));

        when(repository.findById(1L)).thenReturn(Optional.of(temporada));

        assertThat(temporadaService.isCompleta(1L)).isTrue();
    }

    @Test
    void encerrar_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> temporadaService.encerrar(99L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("99");
        verify(repository, never()).save(any());
    }

    @Test
    void encerrar_quandoTemporadaCompleta_mudaStatusParaEncerradaESalva() {
        Temporada temporada = temporada(1L, "2026", StatusTemporada.EM_ANDAMENTO, 1);
        temporada.setPartidas(List.of(partida(1, StatusPartida.FINALIZADA)));
        TemporadaResponseDto dto = dto(1L, "2026");

        when(repository.findById(1L)).thenReturn(Optional.of(temporada));
        when(repository.save(any(Temporada.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(temporada)).thenReturn(dto);

        TemporadaResponseDto resultado = temporadaService.encerrar(1L);

        assertThat(temporada.getStatus()).isEqualTo(StatusTemporada.ENCERRADA);
        assertThat(resultado).isSameAs(dto);
        verify(repository).save(temporada);
    }

    @Test
    void encerrar_quandoTemporadaNaoCompleta_lancaIllegalArgumentExceptionSemSalvar() {
        Temporada temporada = temporada(1L, "2026", StatusTemporada.EM_ANDAMENTO, 1);
        temporada.setPartidas(List.of(partida(1, StatusPartida.AGENDADA)));

        when(repository.findById(1L)).thenReturn(Optional.of(temporada));

        assertThatThrownBy(() -> temporadaService.encerrar(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("não pode ser encerrada");
        assertThat(temporada.getStatus()).isEqualTo(StatusTemporada.EM_ANDAMENTO);
        verify(repository, never()).save(any());
    }

    @Test
    void findTemporadaAtualByCampeonato_quandoNaoExistemTemporadas_lancaEntityNotFoundException() {
        when(repository.findByCampeonatoId(1L)).thenReturn(List.of());

        assertThatThrownBy(() -> temporadaService.findTemporadaAtualByCampeonato(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("1");
    }

    @Test
    void findTemporadaAtualByCampeonato_quandoHaTemporadaEmAndamento_retornaEssaTemporada() {
        Temporada encerrada = temporada(1L, "2025", StatusTemporada.ENCERRADA, 38);
        Temporada emAndamento = temporada(2L, "2026", StatusTemporada.EM_ANDAMENTO, 38);

        when(repository.findByCampeonatoId(1L)).thenReturn(List.of(encerrada, emAndamento));

        Long resultado = temporadaService.findTemporadaAtualByCampeonato(1L);

        assertThat(resultado).isEqualTo(2L);
    }

    @Test
    void findTemporadaAtualByCampeonato_quandoNenhumaEmAndamento_retornaUltimaDaLista() {
        Temporada encerrada = temporada(1L, "2025", StatusTemporada.ENCERRADA, 38);
        Temporada planejada = temporada(2L, "2026", StatusTemporada.PLANEJADA, 38);

        when(repository.findByCampeonatoId(1L)).thenReturn(List.of(encerrada, planejada));

        Long resultado = temporadaService.findTemporadaAtualByCampeonato(1L);

        assertThat(resultado).isEqualTo(2L);
    }

    private Campeonato campeonato(Long id) {
        return Campeonato.builder().id(id).nome("Brasileirão").build();
    }

    private Temporada temporada(Long id, String nome, StatusTemporada status, Integer numRodadas) {
        return Temporada.builder()
                .id(id)
                .nome(nome)
                .status(status)
                .numRodadas(numRodadas)
                .build();
    }

    private Partida partida(Integer rodada, StatusPartida status) {
        return Partida.builder().rodada(rodada).status(status).build();
    }

    private TemporadaResponseDto dto(Long id, String nome) {
        return TemporadaResponseDto.builder().id(id).nome(nome).build();
    }
}
