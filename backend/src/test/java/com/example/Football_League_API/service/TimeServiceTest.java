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

    @Test
    void findAll_quandoExistemTimes_retornaDtosDeTodosOsTimes() {
        Time flamengo = time(1L, "Flamengo");
        Time palmeiras = time(2L, "Palmeiras");
        TimeResponseDto dtoFlamengo = dto(1L, "Flamengo");
        TimeResponseDto dtoPalmeiras = dto(2L, "Palmeiras");

        when(repository.findAll()).thenReturn(List.of(flamengo, palmeiras));
        when(mapper.toResponseDto(flamengo)).thenReturn(dtoFlamengo);
        when(mapper.toResponseDto(palmeiras)).thenReturn(dtoPalmeiras);

        List<TimeResponseDto> resultado = timeService.findAll();

        assertThat(resultado).containsExactly(dtoFlamengo, dtoPalmeiras);
    }

    @Test
    void findAll_quandoNaoExistemTimes_retornaListaVazia() {
        when(repository.findAll()).thenReturn(List.of());

        List<TimeResponseDto> resultado = timeService.findAll();

        assertThat(resultado).isEmpty();
        verify(mapper, never()).toResponseDto(any());
    }

    @Test
    void findById_quandoExiste_retornaDto() {
        Time time = time(1L, "Flamengo");
        TimeResponseDto dto = dto(1L, "Flamengo");

        when(repository.findById(1L)).thenReturn(Optional.of(time));
        when(mapper.toResponseDto(time)).thenReturn(dto);

        TimeResponseDto resultado = timeService.findById(1L);

        assertThat(resultado).isSameAs(dto);
    }

    @Test
    void findById_quandoNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> timeService.findById(99L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("99");
        verify(mapper, never()).toResponseDto(any());
    }

    @Test
    void findByCampeonatoId_quandoExistemTimesNoCampeonato_retornaDtos() {
        Time flamengo = time(1L, "Flamengo");
        TimeResponseDto dto = dto(1L, "Flamengo");

        when(repository.findByCampeonatoId(10L)).thenReturn(List.of(flamengo));
        when(mapper.toResponseDto(flamengo)).thenReturn(dto);

        List<TimeResponseDto> resultado = timeService.findByCampeonatoId(10L);

        assertThat(resultado).containsExactly(dto);
    }

    @Test
    void findByCampeonatoId_quandoNaoExistemTimesNoCampeonato_retornaListaVazia() {
        when(repository.findByCampeonatoId(10L)).thenReturn(List.of());

        List<TimeResponseDto> resultado = timeService.findByCampeonatoId(10L);

        assertThat(resultado).isEmpty();
    }

    @Test
    void create_quandoDadosValidos_salvaTimeERetornaDto() {
        TimeRequestDto request = TimeRequestDto.builder().nome("Flamengo").sigla("FLA").build();
        Time novo = time(null, "Flamengo");
        Time salvo = time(1L, "Flamengo");
        TimeResponseDto dto = dto(1L, "Flamengo");

        when(mapper.toEntity(request)).thenReturn(novo);
        when(repository.save(novo)).thenReturn(salvo);
        when(mapper.toResponseDto(salvo)).thenReturn(dto);

        TimeResponseDto resultado = timeService.create(request);

        assertThat(resultado).isSameAs(dto);
        verify(repository).save(novo);
    }

    @Test
    void update_quandoTimeExiste_atualizaEntidadeESalva() {
        TimeRequestDto request = TimeRequestDto.builder().nome("Flamengo RJ").estadio("Maracanã").build();
        Time existente = time(1L, "Flamengo");
        TimeResponseDto dto = dto(1L, "Flamengo RJ");

        when(repository.findById(1L)).thenReturn(Optional.of(existente));
        when(repository.save(any(Time.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(existente)).thenReturn(dto);

        TimeResponseDto resultado = timeService.update(1L, request);

        assertThat(resultado).isSameAs(dto);
        verify(mapper).updateEntity(request, existente);
        verify(repository).save(existente);
    }

    @Test
    void update_quandoTimeNaoExiste_lancaEntityNotFoundException() {
        TimeRequestDto request = TimeRequestDto.builder().nome("Fantasma").build();

        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> timeService.update(99L, request))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("99");
        verify(mapper, never()).updateEntity(any(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void delete_quandoTimeExiste_removeTime() {
        Time time = time(1L, "Flamengo");

        when(repository.findById(1L)).thenReturn(Optional.of(time));

        timeService.delete(1L);

        verify(repository).delete(time);
    }

    @Test
    void delete_quandoTimeNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> timeService.delete(99L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("99");
        verify(repository, never()).delete(any());
    }

    private Time time(Long id, String nome) {
        return Time.builder()
                .id(id)
                .nome(nome)
                .sigla(nome.substring(0, 3).toUpperCase())
                .pais("Brasil")
                .build();
    }

    private TimeResponseDto dto(Long id, String nome) {
        return TimeResponseDto.builder().id(id).nome(nome).build();
    }
}
