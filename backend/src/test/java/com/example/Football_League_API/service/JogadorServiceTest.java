package com.example.Football_League_API.service;

import com.example.Football_League_API.dto.request.JogadorRequestDto;
import com.example.Football_League_API.dto.response.JogadorResponseDto;
import com.example.Football_League_API.entity.Jogador;
import com.example.Football_League_API.entity.Temporada;
import com.example.Football_League_API.entity.Time;
import com.example.Football_League_API.enu.PosicaoJogador;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
    private JogadorService jogadorService;

    private static final Long JOGADOR_ID = 1L;
    private static final Long TIME_ID = 5L;
    private static final Long TEMPORADA_ID = 7L;

    // ---------- findById ----------

    @Test
    void findById_quandoExiste_retornaDtoMapeado() {
        Jogador jogador = jogador();
        JogadorResponseDto esperado = JogadorResponseDto.builder().id(JOGADOR_ID).build();
        when(repository.findById(JOGADOR_ID)).thenReturn(Optional.of(jogador));
        when(mapper.toResponseDto(jogador)).thenReturn(esperado);

        JogadorResponseDto resultado = jogadorService.findById(JOGADOR_ID);

        assertThat(resultado).isSameAs(esperado);
    }

    @Test
    void findById_quandoNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(JOGADOR_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> jogadorService.findById(JOGADOR_ID))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Jogador não encontrado com id: " + JOGADOR_ID);
    }

    // ---------- findByTimeId ----------

    @Test
    void findByTimeId_quandoTimeNaoExiste_lancaEntityNotFoundException() {
        when(timeRepository.findById(TIME_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> jogadorService.findByTimeId(TIME_ID, null))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Time não encontrado com id: " + TIME_ID);

        verifyNoInteractions(repository, temporadaRepository);
    }

    @Test
    void findByTimeId_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(timeRepository.findById(TIME_ID)).thenReturn(Optional.of(time()));
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> jogadorService.findByTimeId(TIME_ID, TEMPORADA_ID))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Temporada não encontrada com id: " + TEMPORADA_ID);

        verifyNoInteractions(repository);
    }

    @Test
    void findByTimeId_quandoSemTemporada_usaDataDeHojeComoReferenciaDaIdade() {
        Jogador jogador = jogador();
        when(timeRepository.findById(TIME_ID)).thenReturn(Optional.of(time()));
        when(repository.findByTimeId(TIME_ID)).thenReturn(List.of(jogador));

        jogadorService.findByTimeId(TIME_ID, null);

        ArgumentCaptor<LocalDate> referencia = ArgumentCaptor.forClass(LocalDate.class);
        verify(mapper).toResponseDto(eq(jogador), referencia.capture());
        assertThat(referencia.getValue()).isEqualTo(LocalDate.now());
        verifyNoInteractions(temporadaRepository);
    }

    @Test
    void findByTimeId_quandoTemporadaComDataInicio_usaDataInicioComoReferenciaDaIdade() {
        LocalDate inicio = LocalDate.of(2026, 4, 1);
        Jogador jogador = jogador();
        when(timeRepository.findById(TIME_ID)).thenReturn(Optional.of(time()));
        when(temporadaRepository.findById(TEMPORADA_ID))
                .thenReturn(Optional.of(temporada(inicio)));
        when(repository.findByTimeId(TIME_ID)).thenReturn(List.of(jogador));

        jogadorService.findByTimeId(TIME_ID, TEMPORADA_ID);

        verify(mapper).toResponseDto(jogador, inicio);
    }

    @Test
    void findByTimeId_quandoTemporadaSemDataInicio_usaDataDeHojeComoReferenciaDaIdade() {
        Jogador jogador = jogador();
        when(timeRepository.findById(TIME_ID)).thenReturn(Optional.of(time()));
        when(temporadaRepository.findById(TEMPORADA_ID))
                .thenReturn(Optional.of(temporada(null)));
        when(repository.findByTimeId(TIME_ID)).thenReturn(List.of(jogador));

        jogadorService.findByTimeId(TIME_ID, TEMPORADA_ID);

        ArgumentCaptor<LocalDate> referencia = ArgumentCaptor.forClass(LocalDate.class);
        verify(mapper).toResponseDto(eq(jogador), referencia.capture());
        assertThat(referencia.getValue()).isEqualTo(LocalDate.now());
    }

    @Test
    void findByTimeId_quandoTimeTemJogadores_retornaDtosMapeados() {
        Jogador primeiro = jogador();
        Jogador segundo = Jogador.builder().id(JOGADOR_ID + 1).nome("Neymar").build();
        JogadorResponseDto dtoPrimeiro = JogadorResponseDto.builder().id(1L).build();
        JogadorResponseDto dtoSegundo = JogadorResponseDto.builder().id(2L).build();
        when(timeRepository.findById(TIME_ID)).thenReturn(Optional.of(time()));
        when(repository.findByTimeId(TIME_ID)).thenReturn(List.of(primeiro, segundo));
        when(mapper.toResponseDto(eq(primeiro), any(LocalDate.class))).thenReturn(dtoPrimeiro);
        when(mapper.toResponseDto(eq(segundo), any(LocalDate.class))).thenReturn(dtoSegundo);

        List<JogadorResponseDto> resultado = jogadorService.findByTimeId(TIME_ID, null);

        assertThat(resultado).containsExactly(dtoPrimeiro, dtoSegundo);
    }

    @Test
    void findByTimeId_quandoTimeSemJogadores_retornaListaVazia() {
        when(timeRepository.findById(TIME_ID)).thenReturn(Optional.of(time()));
        when(repository.findByTimeId(TIME_ID)).thenReturn(List.of());

        List<JogadorResponseDto> resultado = jogadorService.findByTimeId(TIME_ID, null);

        assertThat(resultado).isEmpty();
        verifyNoInteractions(mapper);
    }

    // ---------- create ----------

    @Test
    void create_quandoSemTimeId_criaJogadorSemTimeESalva() {
        JogadorRequestDto dto = requestDto(null);
        Jogador entidade = jogador();
        JogadorResponseDto esperado = JogadorResponseDto.builder().id(JOGADOR_ID).build();
        when(mapper.toEntity(dto, null)).thenReturn(entidade);
        when(repository.save(entidade)).thenReturn(entidade);
        when(mapper.toResponseDto(entidade)).thenReturn(esperado);

        JogadorResponseDto resultado = jogadorService.create(dto);

        verifyNoInteractions(timeRepository);
        verify(repository).save(entidade);
        assertThat(resultado).isSameAs(esperado);
    }

    @Test
    void create_quandoTimeIdExiste_criaJogadorVinculadoAoTimeESalva() {
        JogadorRequestDto dto = requestDto(TIME_ID);
        Time time = time();
        Jogador entidade = jogador();
        when(timeRepository.findById(TIME_ID)).thenReturn(Optional.of(time));
        when(mapper.toEntity(dto, time)).thenReturn(entidade);
        when(repository.save(entidade)).thenReturn(entidade);

        jogadorService.create(dto);

        verify(mapper).toEntity(dto, time);
        verify(repository).save(entidade);
    }

    @Test
    void create_quandoTimeIdNaoExiste_lancaEntityNotFoundException() {
        when(timeRepository.findById(TIME_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> jogadorService.create(requestDto(TIME_ID)))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Time não encontrado com id: " + TIME_ID);

        verify(repository, never()).save(any());
    }

    // ---------- update ----------

    @Test
    void update_quandoJogadorNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(JOGADOR_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> jogadorService.update(JOGADOR_ID, requestDto(TIME_ID)))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Jogador não encontrado com id: " + JOGADOR_ID);

        verifyNoInteractions(timeRepository, mapper);
        verify(repository, never()).save(any());
    }

    @Test
    void update_quandoTimeIdNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(JOGADOR_ID)).thenReturn(Optional.of(jogador()));
        when(timeRepository.findById(TIME_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> jogadorService.update(JOGADOR_ID, requestDto(TIME_ID)))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Time não encontrado com id: " + TIME_ID);

        verifyNoInteractions(mapper);
        verify(repository, never()).save(any());
    }

    @Test
    void update_quandoTimeIdNulo_desassociaJogadorDoTime() {
        JogadorRequestDto dto = requestDto(null);
        Jogador entidade = jogador();
        when(repository.findById(JOGADOR_ID)).thenReturn(Optional.of(entidade));
        when(repository.save(entidade)).thenReturn(entidade);

        jogadorService.update(JOGADOR_ID, dto);

        verifyNoInteractions(timeRepository);
        verify(mapper).updateEntity(dto, entidade, null);
    }

    @Test
    void update_quandoTimeIdExiste_atualizaJogadorComTimeESalva() {
        JogadorRequestDto dto = requestDto(TIME_ID);
        Time time = time();
        Jogador entidade = jogador();
        JogadorResponseDto esperado = JogadorResponseDto.builder().id(JOGADOR_ID).build();
        when(repository.findById(JOGADOR_ID)).thenReturn(Optional.of(entidade));
        when(timeRepository.findById(TIME_ID)).thenReturn(Optional.of(time));
        when(repository.save(entidade)).thenReturn(entidade);
        when(mapper.toResponseDto(entidade)).thenReturn(esperado);

        JogadorResponseDto resultado = jogadorService.update(JOGADOR_ID, dto);

        verify(mapper).updateEntity(dto, entidade, time);
        verify(repository).save(entidade);
        assertThat(resultado).isSameAs(esperado);
    }

    // ---------- delete ----------

    @Test
    void delete_quandoJogadorNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(JOGADOR_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> jogadorService.delete(JOGADOR_ID))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Jogador não encontrado com id: " + JOGADOR_ID);

        verify(repository, never()).delete(any());
    }

    @Test
    void delete_quandoJogadorExiste_removeEntidadeDoRepositorio() {
        Jogador entidade = jogador();
        when(repository.findById(JOGADOR_ID)).thenReturn(Optional.of(entidade));

        jogadorService.delete(JOGADOR_ID);

        verify(repository).delete(entidade);
    }

    // ---------- auxiliares ----------

    private JogadorRequestDto requestDto(Long timeId) {
        return JogadorRequestDto.builder()
                .nome("Pedro")
                .timeId(timeId)
                .nacionalidade("Brasil")
                .posicao(PosicaoJogador.ATACANTE)
                .numeroCamisa(9)
                .dataNascimento(LocalDate.of(2000, 5, 10))
                .build();
    }

    private Jogador jogador() {
        return Jogador.builder()
                .id(JOGADOR_ID)
                .nome("Pedro")
                .posicao(PosicaoJogador.ATACANTE)
                .dataNascimento(LocalDate.of(2000, 5, 10))
                .build();
    }

    private Time time() {
        return Time.builder().id(TIME_ID).nome("Flamengo").build();
    }

    private Temporada temporada(LocalDate dataInicio) {
        return Temporada.builder().id(TEMPORADA_ID).nome("2026").dataInicio(dataInicio).build();
    }
}
