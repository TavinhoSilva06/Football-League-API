package com.example.Football_League_API.service;

import com.example.Football_League_API.dto.request.ParticipacaoRequestDto;
import com.example.Football_League_API.dto.response.ParticipacaoResponseDto;
import com.example.Football_League_API.entity.Participacao;
import com.example.Football_League_API.entity.Temporada;
import com.example.Football_League_API.entity.Time;
import com.example.Football_League_API.exception.EntityNotFoundException;
import com.example.Football_League_API.mapper.ParticipacaoMapper;
import com.example.Football_League_API.repository.ParticipacaoRepository;
import com.example.Football_League_API.repository.TemporadaRepository;
import com.example.Football_League_API.repository.TimeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ParticipacaoServiceTest {

    @Mock
    private ParticipacaoRepository repository;

    @Mock
    private TemporadaRepository temporadaRepository;

    @Mock
    private TimeRepository timeRepository;

    @Mock
    private ParticipacaoMapper mapper;

    @InjectMocks
    private ParticipacaoService service;

    // ---------- findByTemporadaId ----------

    @Test
    void findByTemporadaId_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByTemporadaId(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Temporada não encontrada com id: 1");
        verify(repository, never()).findByTemporadaId(any());
    }

    @Test
    void findByTemporadaId_quandoHaParticipacoes_retornaDtosMapeados() {
        Temporada temporada = Temporada.builder().id(1L).nome("2024").build();
        Participacao p1 = Participacao.builder().id(10L).temporada(temporada).time(Time.builder().id(2L).nome("Time A").build()).build();
        Participacao p2 = Participacao.builder().id(11L).temporada(temporada).time(Time.builder().id(3L).nome("Time B").build()).build();
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(repository.findByTemporadaId(1L)).thenReturn(List.of(p1, p2));
        when(mapper.toResponseDto(p1)).thenReturn(ParticipacaoResponseDto.builder().id(10L).timeId(2L).build());
        when(mapper.toResponseDto(p2)).thenReturn(ParticipacaoResponseDto.builder().id(11L).timeId(3L).build());

        List<ParticipacaoResponseDto> result = service.findByTemporadaId(1L);

        assertThat(result).extracting(ParticipacaoResponseDto::getId).containsExactly(10L, 11L);
    }

    @Test
    void findByTemporadaId_quandoSemParticipacoes_retornaListaVazia() {
        Temporada temporada = Temporada.builder().id(1L).nome("2024").build();
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(repository.findByTemporadaId(1L)).thenReturn(List.of());

        List<ParticipacaoResponseDto> result = service.findByTemporadaId(1L);

        assertThat(result).isEmpty();
        verify(mapper, never()).toResponseDto(any(Participacao.class));
    }

    // ---------- create ----------

    @Test
    void create_quandoValido_salvaParticipacaoComTemporadaETime() {
        Temporada temporada = Temporada.builder().id(1L).nome("2024").build();
        Time time = Time.builder().id(2L).nome("Time A").build();
        ParticipacaoRequestDto dto = ParticipacaoRequestDto.builder().timeId(2L).build();
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(timeRepository.findById(2L)).thenReturn(Optional.of(time));
        when(repository.findByTemporadaIdAndTimeId(1L, 2L)).thenReturn(Optional.empty());
        when(repository.save(any(Participacao.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(any(Participacao.class))).thenReturn(ParticipacaoResponseDto.builder().build());

        service.create(1L, dto);

        ArgumentCaptor<Participacao> salva = ArgumentCaptor.forClass(Participacao.class);
        verify(repository).save(salva.capture());
        assertThat(salva.getValue().getTemporada()).isEqualTo(temporada);
        assertThat(salva.getValue().getTime()).isEqualTo(time);
    }

    @Test
    void create_quandoValido_retornaDtoDaParticipacaoSalva() {
        Temporada temporada = Temporada.builder().id(1L).nome("2024").build();
        Time time = Time.builder().id(2L).nome("Time A").build();
        ParticipacaoRequestDto dto = ParticipacaoRequestDto.builder().timeId(2L).build();
        ParticipacaoResponseDto responseDto = ParticipacaoResponseDto.builder().id(10L).build();
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(timeRepository.findById(2L)).thenReturn(Optional.of(time));
        when(repository.findByTemporadaIdAndTimeId(1L, 2L)).thenReturn(Optional.empty());
        when(repository.save(any(Participacao.class))).thenAnswer(inv -> {
            Participacao p = inv.getArgument(0);
            p.setId(10L);
            return p;
        });
        when(mapper.toResponseDto(any(Participacao.class))).thenReturn(responseDto);

        ParticipacaoResponseDto result = service.create(1L, dto);

        assertThat(result).isSameAs(responseDto);
    }

    @Test
    void create_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(1L, ParticipacaoRequestDto.builder().timeId(2L).build()))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Temporada não encontrada com id: 1");
        verify(timeRepository, never()).findById(any());
        verify(repository, never()).save(any());
    }

    @Test
    void create_quandoTimeNaoExiste_lancaEntityNotFoundException() {
        Temporada temporada = Temporada.builder().id(1L).nome("2024").build();
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(timeRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(1L, ParticipacaoRequestDto.builder().timeId(2L).build()))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Time não encontrado com id: 2");
        verify(repository, never()).save(any());
    }

    @Test
    void create_quandoTimeJaParticipa_lancaDataIntegrityViolationException() {
        Temporada temporada = Temporada.builder().id(1L).nome("2024").build();
        Time time = Time.builder().id(2L).nome("Time A").build();
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(timeRepository.findById(2L)).thenReturn(Optional.of(time));
        when(repository.findByTemporadaIdAndTimeId(1L, 2L))
                .thenReturn(Optional.of(Participacao.builder().id(10L).temporada(temporada).time(time).build()));

        assertThatThrownBy(() -> service.create(1L, ParticipacaoRequestDto.builder().timeId(2L).build()))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessage("Este time já está participando desta temporada");
        verify(repository, never()).save(any());
    }

    // ---------- delete ----------

    @Test
    void delete_quandoParticipacaoExiste_removeEntidadeDoRepositorio() {
        Participacao entity = Participacao.builder().id(10L).build();
        when(repository.findById(10L)).thenReturn(Optional.of(entity));

        service.delete(10L);

        verify(repository).delete(entity);
    }

    @Test
    void delete_quandoParticipacaoNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(10L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Participação não encontrada com id: 10");
        verify(repository, never()).delete(any());
    }
}
