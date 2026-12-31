package com.example.Football_League_API.service;

import com.example.Football_League_API.dto.request.TimeRequestDto;
import com.example.Football_League_API.dto.response.TimeResponseDto;
import com.example.Football_League_API.entity.Time;
import com.example.Football_League_API.exception.EntityNotFoundException;
import com.example.Football_League_API.mapper.TimeMapper;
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
class TimeServiceTest {

    @Mock
    private TimeRepository repository;

    @Mock
    private TimeMapper mapper;

    @InjectMocks
    private TimeService timeService;

    // ---------- findAll / findById ----------

    @Test
    void findAll_quandoExistemTimes_retornaDtosDeTodosOsTimes() {
        Time alpha = Time.builder().id(1L).nome("Alpha").build();
        Time beta = Time.builder().id(2L).nome("Beta").build();
        when(repository.findAll()).thenReturn(List.of(alpha, beta));
        when(mapper.toResponseDto(alpha)).thenReturn(TimeResponseDto.builder().id(1L).nome("Alpha").build());
        when(mapper.toResponseDto(beta)).thenReturn(TimeResponseDto.builder().id(2L).nome("Beta").build());

        List<TimeResponseDto> resultado = timeService.findAll();

        assertThat(resultado).extracting(TimeResponseDto::getNome).containsExactly("Alpha", "Beta");
    }

    @Test
    void findAll_quandoNaoExistemTimes_retornaListaVazia() {
        when(repository.findAll()).thenReturn(List.of());

        assertThat(timeService.findAll()).isEmpty();
    }

    @Test
    void findById_quandoExiste_retornaDto() {
        Time time = Time.builder().id(1L).nome("Alpha").build();
        when(repository.findById(1L)).thenReturn(Optional.of(time));
        when(mapper.toResponseDto(time)).thenReturn(TimeResponseDto.builder().id(1L).nome("Alpha").build());

        TimeResponseDto resultado = timeService.findById(1L);

        assertThat(resultado.getId()).isEqualTo(1L);
        assertThat(resultado.getNome()).isEqualTo("Alpha");
    }

    @Test
    void findById_quandoNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> timeService.findById(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Time não encontrado com id: 1");
    }

    // ---------- findByCampeonatoId ----------

    @Test
    void findByCampeonatoId_quandoExistemTimesNoCampeonato_retornaDtos() {
        Time alpha = Time.builder().id(1L).nome("Alpha").build();
        when(repository.findByCampeonatoId(7L)).thenReturn(List.of(alpha));
        when(mapper.toResponseDto(alpha)).thenReturn(TimeResponseDto.builder().id(1L).nome("Alpha").build());

        List<TimeResponseDto> resultado = timeService.findByCampeonatoId(7L);

        assertThat(resultado).extracting(TimeResponseDto::getId).containsExactly(1L);
    }

    @Test
    void findByCampeonatoId_quandoNaoExistemTimesNoCampeonato_retornaListaVazia() {
        when(repository.findByCampeonatoId(7L)).thenReturn(List.of());

        assertThat(timeService.findByCampeonatoId(7L)).isEmpty();
    }

    // ---------- create ----------

    @Test
    void create_quandoDadosValidos_salvaTimeERetornaDto() {
        TimeRequestDto dto = TimeRequestDto.builder().nome("Alpha").sigla("ALP").build();
        Time entity = Time.builder().nome("Alpha").build();
        Time saved = Time.builder().id(1L).nome("Alpha").build();
        when(mapper.toEntity(dto)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(saved);
        when(mapper.toResponseDto(saved)).thenReturn(TimeResponseDto.builder().id(1L).nome("Alpha").build());

        TimeResponseDto resultado = timeService.create(dto);

        assertThat(resultado.getId()).isEqualTo(1L);
        verify(repository).save(entity);
    }

    // ---------- update ----------

    @Test
    void update_quandoTimeNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> timeService.update(1L, TimeRequestDto.builder().nome("Novo").build()))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Time não encontrado com id: 1");

        verify(repository, never()).save(any(Time.class));
    }

    @Test
    void update_quandoTimeExiste_atualizaEntidadeESalva() {
        TimeRequestDto dto = TimeRequestDto.builder().nome("Novo").build();
        Time entity = Time.builder().id(1L).nome("Antigo").build();
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponseDto(entity)).thenReturn(TimeResponseDto.builder().id(1L).nome("Novo").build());

        TimeResponseDto resultado = timeService.update(1L, dto);

        verify(mapper).updateEntity(dto, entity);
        verify(repository).save(entity);
        assertThat(resultado.getNome()).isEqualTo("Novo");
    }

    // ---------- delete ----------

    @Test
    void delete_quandoTimeNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> timeService.delete(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Time não encontrado com id: 1");

        verify(repository, never()).delete(any(Time.class));
    }

    @Test
    void delete_quandoTimeExiste_removeTime() {
        Time entity = Time.builder().id(1L).nome("Alpha").build();
        when(repository.findById(1L)).thenReturn(Optional.of(entity));

        timeService.delete(1L);

        verify(repository).delete(entity);
    }
}
