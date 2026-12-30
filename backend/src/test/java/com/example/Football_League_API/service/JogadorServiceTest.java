package com.example.Football_League_API.service;

import com.example.Football_League_API.dto.request.JogadorRequestDto;
import com.example.Football_League_API.dto.response.JogadorResponseDto;
import com.example.Football_League_API.entity.Jogador;
import com.example.Football_League_API.entity.Temporada;
import com.example.Football_League_API.entity.Time;
import com.example.Football_League_API.exception.EntityNotFoundException;
import com.example.Football_League_API.mapper.JogadorMapper;
import com.example.Football_League_API.repository.JogadorRepository;
import com.example.Football_League_API.repository.TemporadaRepository;
import com.example.Football_League_API.repository.TimeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JogadorServiceTest {

    @Mock
    private JogadorRepository repository;

    @Mock
    private TimeRepository timeRepository;

    @Mock
    private TemporadaRepository temporadaRepository;

    @Mock
    private JogadorMapper mapper;

    @InjectMocks
    private JogadorService service;

    // ---------- findById ----------

    @Test
    void findById_quandoExiste_retornaDtoMapeado() {
        Jogador jogador = Jogador.builder().id(1L).nome("Ana").build();
        JogadorResponseDto dto = JogadorResponseDto.builder().id(1L).nome("Ana").build();
        when(repository.findById(1L)).thenReturn(Optional.of(jogador));
        when(mapper.toResponseDto(jogador)).thenReturn(dto);

        JogadorResponseDto result = service.findById(1L);

        assertThat(result).isSameAs(dto);
    }

    @Test
    void findById_quandoNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Jogador não encontrado com id: 99");
        verify(mapper, never()).toResponseDto(any(Jogador.class));
    }

    // ---------- findByTimeId ----------

    @Test
    void findByTimeId_quandoTimeNaoExiste_lancaEntityNotFoundException() {
        when(timeRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByTimeId(5L, null))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Time não encontrado com id: 5");
        verify(repository, never()).findByTimeId(any());
    }

    @Test
    void findByTimeId_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        Time time = Time.builder().id(5L).nome("Time A").build();
        when(timeRepository.findById(5L)).thenReturn(Optional.of(time));
        when(temporadaRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByTimeId(5L, 7L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Temporada não encontrada com id: 7");
        verify(repository, never()).findByTimeId(any());
    }

    @Test
    void findByTimeId_quandoTimeTemJogadores_retornaDtosMapeados() {
        Time time = Time.builder().id(5L).nome("Time A").build();
        Jogador j1 = Jogador.builder().id(1L).nome("Ana").time(time).build();
        Jogador j2 = Jogador.builder().id(2L).nome("Bruno").time(time).build();
        when(timeRepository.findById(5L)).thenReturn(Optional.of(time));
        when(repository.findByTimeId(5L)).thenReturn(List.of(j1, j2));
        when(mapper.toResponseDto(any(Jogador.class), any(LocalDate.class)))
                .thenAnswer(inv -> JogadorResponseDto.builder()
                        .id(((Jogador) inv.getArgument(0)).getId())
                        .build());

        List<JogadorResponseDto> result = service.findByTimeId(5L, null);

        assertThat(result).extracting(JogadorResponseDto::getId).containsExactly(1L, 2L);
    }

    @Test
    void findByTimeId_quandoTimeSemJogadores_retornaListaVazia() {
        Time time = Time.builder().id(5L).nome("Time A").build();
        when(timeRepository.findById(5L)).thenReturn(Optional.of(time));
        when(repository.findByTimeId(5L)).thenReturn(List.of());

        List<JogadorResponseDto> result = service.findByTimeId(5L, null);

        assertThat(result).isEmpty();
        verify(mapper, never()).toResponseDto(any(Jogador.class), any(LocalDate.class));
    }

    @Test
    void findByTimeId_quandoSemTemporada_usaDataDeHojeComoReferenciaDaIdade() {
        Time time = Time.builder().id(5L).nome("Time A").build();
        Jogador jogador = Jogador.builder().id(1L).nome("Ana").time(time).build();
        when(timeRepository.findById(5L)).thenReturn(Optional.of(time));
        when(repository.findByTimeId(5L)).thenReturn(List.of(jogador));
        when(mapper.toResponseDto(any(Jogador.class), any(LocalDate.class))).thenReturn(JogadorResponseDto.builder().build());

        service.findByTimeId(5L, null);

        ArgumentCaptor<LocalDate> referencia = ArgumentCaptor.forClass(LocalDate.class);
        verify(mapper).toResponseDto(any(Jogador.class), referencia.capture());
        assertThat(referencia.getValue()).isEqualTo(LocalDate.now());
        verify(temporadaRepository, never()).findById(any());
    }

    @Test
    void findByTimeId_quandoTemporadaComDataInicio_usaDataInicioComoReferenciaDaIdade() {
        Time time = Time.builder().id(5L).nome("Time A").build();
        Jogador jogador = Jogador.builder().id(1L).nome("Ana").time(time).build();
        LocalDate dataInicio = LocalDate.of(2024, 3, 1);
        Temporada temporada = Temporada.builder().id(7L).nome("2024").dataInicio(dataInicio).build();
        when(timeRepository.findById(5L)).thenReturn(Optional.of(time));
        when(temporadaRepository.findById(7L)).thenReturn(Optional.of(temporada));
        when(repository.findByTimeId(5L)).thenReturn(List.of(jogador));
        when(mapper.toResponseDto(any(Jogador.class), any(LocalDate.class))).thenReturn(JogadorResponseDto.builder().build());

        service.findByTimeId(5L, 7L);

        ArgumentCaptor<LocalDate> referencia = ArgumentCaptor.forClass(LocalDate.class);
        verify(mapper).toResponseDto(any(Jogador.class), referencia.capture());
        assertThat(referencia.getValue()).isEqualTo(dataInicio);
    }

    @Test
    void findByTimeId_quandoTemporadaSemDataInicio_usaDataDeHojeComoReferenciaDaIdade() {
        Time time = Time.builder().id(5L).nome("Time A").build();
        Jogador jogador = Jogador.builder().id(1L).nome("Ana").time(time).build();
        Temporada temporada = Temporada.builder().id(7L).nome("2024").dataInicio(null).build();
        when(timeRepository.findById(5L)).thenReturn(Optional.of(time));
        when(temporadaRepository.findById(7L)).thenReturn(Optional.of(temporada));
        when(repository.findByTimeId(5L)).thenReturn(List.of(jogador));
        when(mapper.toResponseDto(any(Jogador.class), any(LocalDate.class))).thenReturn(JogadorResponseDto.builder().build());

        service.findByTimeId(5L, 7L);

        ArgumentCaptor<LocalDate> referencia = ArgumentCaptor.forClass(LocalDate.class);
        verify(mapper).toResponseDto(any(Jogador.class), referencia.capture());
        assertThat(referencia.getValue()).isEqualTo(LocalDate.now());
    }

    // ---------- create ----------

    @Test
    void create_quandoTimeIdExiste_criaJogadorVinculadoAoTimeESalva() {
        JogadorRequestDto dto = JogadorRequestDto.builder().nome("Carlos").timeId(3L).build();
        Time time = Time.builder().id(3L).nome("Time C").build();
        Jogador entity = Jogador.builder().nome("Carlos").time(time).build();
        Jogador saved = Jogador.builder().id(10L).nome("Carlos").time(time).build();
        JogadorResponseDto responseDto = JogadorResponseDto.builder().id(10L).nome("Carlos").build();
        when(timeRepository.findById(3L)).thenReturn(Optional.of(time));
        when(mapper.toEntity(dto, time)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(saved);
        when(mapper.toResponseDto(saved)).thenReturn(responseDto);

        JogadorResponseDto result = service.create(dto);

        assertThat(result).isSameAs(responseDto);
        verify(repository).save(entity);
    }

    @Test
    void create_quandoSemTimeId_criaJogadorSemTimeESalva() {
        JogadorRequestDto dto = JogadorRequestDto.builder().nome("Diego").timeId(null).build();
        Jogador entity = Jogador.builder().nome("Diego").build();
        Jogador saved = Jogador.builder().id(11L).nome("Diego").build();
        JogadorResponseDto responseDto = JogadorResponseDto.builder().id(11L).nome("Diego").build();
        when(mapper.toEntity(dto, null)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(saved);
        when(mapper.toResponseDto(saved)).thenReturn(responseDto);

        JogadorResponseDto result = service.create(dto);

        assertThat(result).isSameAs(responseDto);
        verify(timeRepository, never()).findById(any());
        verify(repository).save(entity);
    }

    @Test
    void create_quandoTimeIdNaoExiste_lancaEntityNotFoundException() {
        JogadorRequestDto dto = JogadorRequestDto.builder().nome("Eduardo").timeId(8L).build();
        when(timeRepository.findById(8L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(dto))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Time não encontrado com id: 8");
        verify(repository, never()).save(any());
    }

    // ---------- update ----------

    @Test
    void update_quandoJogadorNaoExiste_lancaEntityNotFoundException() {
        JogadorRequestDto dto = JogadorRequestDto.builder().nome("Fabio").build();
        when(repository.findById(4L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(4L, dto))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Jogador não encontrado com id: 4");
        verify(mapper, never()).updateEntity(any(), any(), any());
    }

    @Test
    void update_quandoTimeIdNaoExiste_lancaEntityNotFoundExceptionSemSalvar() {
        Jogador entity = Jogador.builder().id(1L).nome("Gabriel").build();
        JogadorRequestDto dto = JogadorRequestDto.builder().nome("Gabriel").timeId(9L).build();
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        when(timeRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(1L, dto))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Time não encontrado com id: 9");
        verify(mapper, never()).updateEntity(any(), any(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void update_quandoTimeIdExiste_atualizaJogadorComTimeESalva() {
        Time time = Time.builder().id(2L).nome("Time B").build();
        Jogador entity = Jogador.builder().id(1L).nome("Antigo").build();
        JogadorRequestDto dto = JogadorRequestDto.builder().nome("Novo").timeId(2L).build();
        JogadorResponseDto responseDto = JogadorResponseDto.builder().id(1L).nome("Novo").build();
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        when(timeRepository.findById(2L)).thenReturn(Optional.of(time));
        when(repository.save(entity)).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(entity)).thenReturn(responseDto);

        JogadorResponseDto result = service.update(1L, dto);

        assertThat(result).isSameAs(responseDto);
        verify(mapper).updateEntity(dto, entity, time);
        verify(repository).save(entity);
    }

    @Test
    void update_quandoTimeIdNulo_desassociaJogadorDoTime() {
        Jogador entity = Jogador.builder().id(1L).nome("Hugo").build();
        JogadorRequestDto dto = JogadorRequestDto.builder().nome("Hugo").timeId(null).build();
        JogadorResponseDto responseDto = JogadorResponseDto.builder().id(1L).nome("Hugo").build();
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(entity)).thenReturn(responseDto);

        service.update(1L, dto);

        verify(timeRepository, never()).findById(any());
        verify(mapper).updateEntity(dto, entity, null);
    }

    // ---------- delete ----------

    @Test
    void delete_quandoJogadorExiste_removeEntidadeDoRepositorio() {
        Jogador entity = Jogador.builder().id(1L).nome("Ivan").build();
        when(repository.findById(1L)).thenReturn(Optional.of(entity));

        service.delete(1L);

        verify(repository).delete(entity);
    }

    @Test
    void delete_quandoJogadorNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Jogador não encontrado com id: 1");
        verify(repository, never()).delete(any());
    }
}
