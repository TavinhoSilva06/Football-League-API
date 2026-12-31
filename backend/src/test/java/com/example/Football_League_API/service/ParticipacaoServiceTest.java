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
import static org.mockito.Mockito.verifyNoInteractions;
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
    private ParticipacaoService participacaoService;

    private static final Long TEMPORADA_ID = 1L;
    private static final Long TIME_ID = 5L;
    private static final Long PARTICIPACAO_ID = 9L;

    // ---------- findByTemporadaId ----------

    @Test
    void findByTemporadaId_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> participacaoService.findByTemporadaId(TEMPORADA_ID))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Temporada não encontrada com id: " + TEMPORADA_ID);

        verifyNoInteractions(repository);
    }

    @Test
    void findByTemporadaId_quandoHaParticipacoes_retornaDtosMapeados() {
        Participacao primeira = participacao(1L, time(5L, "Flamengo"));
        Participacao segunda = participacao(2L, time(6L, "Vasco"));
        ParticipacaoResponseDto dtoPrimeira = ParticipacaoResponseDto.builder().id(1L).build();
        ParticipacaoResponseDto dtoSegunda = ParticipacaoResponseDto.builder().id(2L).build();
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.of(temporada()));
        when(repository.findByTemporadaId(TEMPORADA_ID)).thenReturn(List.of(primeira, segunda));
        when(mapper.toResponseDto(primeira)).thenReturn(dtoPrimeira);
        when(mapper.toResponseDto(segunda)).thenReturn(dtoSegunda);

        List<ParticipacaoResponseDto> resultado = participacaoService.findByTemporadaId(TEMPORADA_ID);

        assertThat(resultado).containsExactly(dtoPrimeira, dtoSegunda);
    }

    @Test
    void findByTemporadaId_quandoSemParticipacoes_retornaListaVazia() {
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.of(temporada()));
        when(repository.findByTemporadaId(TEMPORADA_ID)).thenReturn(List.of());

        List<ParticipacaoResponseDto> resultado = participacaoService.findByTemporadaId(TEMPORADA_ID);

        assertThat(resultado).isEmpty();
        verifyNoInteractions(mapper);
    }

    // ---------- create ----------

    @Test
    void create_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> participacaoService.create(TEMPORADA_ID, requestDto(TIME_ID)))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Temporada não encontrada com id: " + TEMPORADA_ID);

        verifyNoInteractions(timeRepository, repository);
    }

    @Test
    void create_quandoTimeNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.of(temporada()));
        when(timeRepository.findById(TIME_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> participacaoService.create(TEMPORADA_ID, requestDto(TIME_ID)))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Time não encontrado com id: " + TIME_ID);

        verify(repository, never()).save(any());
    }

    @Test
    void create_quandoTimeJaParticipa_lancaDataIntegrityViolationException() {
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.of(temporada()));
        when(timeRepository.findById(TIME_ID)).thenReturn(Optional.of(time(TIME_ID, "Flamengo")));
        when(repository.findByTemporadaIdAndTimeId(TEMPORADA_ID, TIME_ID))
                .thenReturn(Optional.of(participacao(1L, time(TIME_ID, "Flamengo"))));

        assertThatThrownBy(() -> participacaoService.create(TEMPORADA_ID, requestDto(TIME_ID)))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessage("Este time já está participando desta temporada");

        verify(repository, never()).save(any());
    }

    @Test
    void create_quandoValido_salvaParticipacaoComTemporadaETime() {
        Temporada temporada = temporada();
        Time time = time(TIME_ID, "Flamengo");
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.of(temporada));
        when(timeRepository.findById(TIME_ID)).thenReturn(Optional.of(time));
        when(repository.findByTemporadaIdAndTimeId(TEMPORADA_ID, TIME_ID)).thenReturn(Optional.empty());

        participacaoService.create(TEMPORADA_ID, requestDto(TIME_ID));

        ArgumentCaptor<Participacao> salva = ArgumentCaptor.forClass(Participacao.class);
        verify(repository).save(salva.capture());
        assertThat(salva.getValue().getTemporada()).isSameAs(temporada);
        assertThat(salva.getValue().getTime()).isSameAs(time);
    }

    @Test
    void create_quandoValido_retornaDtoDaParticipacaoSalva() {
        Participacao salva = participacao(1L, time(TIME_ID, "Flamengo"));
        ParticipacaoResponseDto esperado = ParticipacaoResponseDto.builder().id(1L).build();
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.of(temporada()));
        when(timeRepository.findById(TIME_ID)).thenReturn(Optional.of(time(TIME_ID, "Flamengo")));
        when(repository.findByTemporadaIdAndTimeId(TEMPORADA_ID, TIME_ID)).thenReturn(Optional.empty());
        when(repository.save(any(Participacao.class))).thenReturn(salva);
        when(mapper.toResponseDto(salva)).thenReturn(esperado);

        ParticipacaoResponseDto resultado = participacaoService.create(TEMPORADA_ID, requestDto(TIME_ID));

        assertThat(resultado).isSameAs(esperado);
    }

    // ---------- delete ----------

    @Test
    void delete_quandoParticipacaoNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(PARTICIPACAO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> participacaoService.delete(PARTICIPACAO_ID))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Participação não encontrada com id: " + PARTICIPACAO_ID);

        verify(repository, never()).delete(any());
    }

    @Test
    void delete_quandoParticipacaoExiste_removeEntidadeDoRepositorio() {
        Participacao participacao = participacao(PARTICIPACAO_ID, time(TIME_ID, "Flamengo"));
        when(repository.findById(PARTICIPACAO_ID)).thenReturn(Optional.of(participacao));

        participacaoService.delete(PARTICIPACAO_ID);

        verify(repository).delete(participacao);
    }

    // ---------- auxiliares ----------

    private ParticipacaoRequestDto requestDto(Long timeId) {
        return ParticipacaoRequestDto.builder().timeId(timeId).build();
    }

    private Temporada temporada() {
        return Temporada.builder().id(TEMPORADA_ID).nome("2026").build();
    }

    private Time time(Long id, String nome) {
        return Time.builder().id(id).nome(nome).escudoUrl("https://escudo/" + nome).build();
    }

    private Participacao participacao(Long id, Time time) {
        return Participacao.builder()
                .id(id)
                .temporada(temporada())
                .time(time)
                .build();
    }
}
