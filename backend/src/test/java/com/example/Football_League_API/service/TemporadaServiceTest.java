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

    // ---------- findAll / findByCampeonato / findById ----------

    @Test
    void findAll_quandoNaoExistemTemporadas_retornaListaVazia() {
        when(repository.findAll()).thenReturn(List.of());

        assertThat(temporadaService.findAll()).isEmpty();
    }

    @Test
    void findAll_quandoExistemTemporadas_retornaDtosDeTodas() {
        Temporada t1 = Temporada.builder().id(1L).build();
        Temporada t2 = Temporada.builder().id(2L).build();
        when(repository.findAll()).thenReturn(List.of(t1, t2));
        when(mapper.toResponseDto(t1)).thenReturn(TemporadaResponseDto.builder().id(1L).build());
        when(mapper.toResponseDto(t2)).thenReturn(TemporadaResponseDto.builder().id(2L).build());

        List<TemporadaResponseDto> resultado = temporadaService.findAll();

        assertThat(resultado).extracting(TemporadaResponseDto::getId).containsExactly(1L, 2L);
    }

    @Test
    void findByCampeonato_quandoCampeonatoNaoExiste_lancaEntityNotFoundException() {
        when(campeonatoRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> temporadaService.findByCampeonato(7L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Campeonato não encontrado com id: 7");
    }

    @Test
    void findByCampeonato_quandoCampeonatoExiste_retornaTemporadasDoCampeonato() {
        when(campeonatoRepository.findById(7L)).thenReturn(Optional.of(Campeonato.builder().id(7L).build()));
        Temporada temporada = Temporada.builder().id(1L).build();
        when(repository.findByCampeonatoId(7L)).thenReturn(List.of(temporada));
        when(mapper.toResponseDto(temporada)).thenReturn(TemporadaResponseDto.builder().id(1L).build());

        List<TemporadaResponseDto> resultado = temporadaService.findByCampeonato(7L);

        assertThat(resultado).extracting(TemporadaResponseDto::getId).containsExactly(1L);
    }

    @Test
    void findById_quandoExiste_retornaDto() {
        Temporada temporada = Temporada.builder().id(1L).nome("2026").build();
        when(repository.findById(1L)).thenReturn(Optional.of(temporada));
        when(mapper.toResponseDto(temporada)).thenReturn(TemporadaResponseDto.builder().id(1L).nome("2026").build());

        TemporadaResponseDto resultado = temporadaService.findById(1L);

        assertThat(resultado.getNome()).isEqualTo("2026");
    }

    @Test
    void findById_quandoNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> temporadaService.findById(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Temporada não encontrada com id: 1");
    }

    // ---------- create / update / delete ----------

    @Test
    void create_quandoCampeonatoNaoExiste_lancaEntityNotFoundException() {
        when(campeonatoRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> temporadaService.create(7L, TemporadaRequestDto.builder().nome("2026").build()))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Campeonato não encontrado com id: 7");

        verify(repository, never()).save(any(Temporada.class));
    }

    @Test
    void create_quandoCampeonatoExiste_salvaTemporadaERetornaDto() {
        Campeonato campeonato = Campeonato.builder().id(7L).build();
        TemporadaRequestDto dto = TemporadaRequestDto.builder().nome("2026").build();
        Temporada entity = Temporada.builder().nome("2026").build();
        Temporada saved = Temporada.builder().id(1L).nome("2026").build();
        when(campeonatoRepository.findById(7L)).thenReturn(Optional.of(campeonato));
        when(mapper.toEntity(dto, campeonato)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(saved);
        when(mapper.toResponseDto(saved)).thenReturn(TemporadaResponseDto.builder().id(1L).build());

        TemporadaResponseDto resultado = temporadaService.create(7L, dto);

        assertThat(resultado.getId()).isEqualTo(1L);
        verify(repository).save(entity);
    }

    @Test
    void update_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> temporadaService.update(1L, TemporadaRequestDto.builder().nome("x").build()))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Temporada não encontrada com id: 1");

        verify(repository, never()).save(any(Temporada.class));
    }

    @Test
    void update_quandoTemporadaExiste_atualizaEntidadeESalva() {
        TemporadaRequestDto dto = TemporadaRequestDto.builder().nome("2027").build();
        Temporada entity = Temporada.builder().id(1L).nome("2026").build();
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toResponseDto(entity)).thenReturn(TemporadaResponseDto.builder().id(1L).nome("2027").build());

        TemporadaResponseDto resultado = temporadaService.update(1L, dto);

        verify(mapper).updateEntity(dto, entity);
        verify(repository).save(entity);
        assertThat(resultado.getNome()).isEqualTo("2027");
    }

    @Test
    void delete_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> temporadaService.delete(1L))
                .isInstanceOf(EntityNotFoundException.class);

        verify(repository, never()).delete(any(Temporada.class));
    }

    @Test
    void delete_quandoTemporadaExiste_removeTemporada() {
        Temporada entity = Temporada.builder().id(1L).build();
        when(repository.findById(1L)).thenReturn(Optional.of(entity));

        temporadaService.delete(1L);

        verify(repository).delete(entity);
    }

    // ---------- isCompleta ----------

    @Test
    void isCompleta_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> temporadaService.isCompleta(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Temporada não encontrada com id: 1");
    }

    @Test
    void isCompleta_quandoNumRodadasNulo_retornaFalso() {
        Temporada temporada = Temporada.builder().id(1L).numRodadas(null)
                .partidas(List.of(partida(1, StatusPartida.FINALIZADA))).build();
        when(repository.findById(1L)).thenReturn(Optional.of(temporada));

        assertThat(temporadaService.isCompleta(1L)).isFalse();
    }

    @Test
    void isCompleta_quandoNumRodadasZero_retornaFalso() {
        Temporada temporada = Temporada.builder().id(1L).numRodadas(0)
                .partidas(List.of(partida(1, StatusPartida.FINALIZADA))).build();
        when(repository.findById(1L)).thenReturn(Optional.of(temporada));

        assertThat(temporadaService.isCompleta(1L)).isFalse();
    }

    @Test
    void isCompleta_quandoSemPartidas_retornaFalso() {
        Temporada temporada = Temporada.builder().id(1L).numRodadas(2).partidas(List.of()).build();
        when(repository.findById(1L)).thenReturn(Optional.of(temporada));

        assertThat(temporadaService.isCompleta(1L)).isFalse();
    }

    @Test
    void isCompleta_quandoListaDePartidasNula_retornaFalso() {
        Temporada temporada = Temporada.builder().id(1L).numRodadas(2).partidas(null).build();
        when(repository.findById(1L)).thenReturn(Optional.of(temporada));

        assertThat(temporadaService.isCompleta(1L)).isFalse();
    }

    @Test
    void isCompleta_quandoRodadaMaximaDiferenteDeNumRodadas_retornaFalso() {
        Temporada temporada = Temporada.builder().id(1L).numRodadas(3)
                .partidas(List.of(partida(1, StatusPartida.FINALIZADA), partida(2, StatusPartida.FINALIZADA)))
                .build();
        when(repository.findById(1L)).thenReturn(Optional.of(temporada));

        assertThat(temporadaService.isCompleta(1L)).isFalse();
    }

    @Test
    void isCompleta_quandoExistePartidaNaoFinalizada_retornaFalso() {
        Temporada temporada = Temporada.builder().id(1L).numRodadas(2)
                .partidas(List.of(partida(1, StatusPartida.FINALIZADA), partida(2, StatusPartida.AGENDADA)))
                .build();
        when(repository.findById(1L)).thenReturn(Optional.of(temporada));

        assertThat(temporadaService.isCompleta(1L)).isFalse();
    }

    @Test
    void isCompleta_quandoTodasAsPartidasFinalizadasAteUltimaRodada_retornaVerdadeiro() {
        Temporada temporada = Temporada.builder().id(1L).numRodadas(2)
                .partidas(List.of(partida(1, StatusPartida.FINALIZADA), partida(2, StatusPartida.FINALIZADA)))
                .build();
        when(repository.findById(1L)).thenReturn(Optional.of(temporada));

        assertThat(temporadaService.isCompleta(1L)).isTrue();
    }

    // ---------- encerrar ----------

    @Test
    void encerrar_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> temporadaService.encerrar(1L))
                .isInstanceOf(EntityNotFoundException.class);

        verify(repository, never()).save(any(Temporada.class));
    }

    @Test
    void encerrar_quandoTemporadaNaoCompleta_lancaIllegalArgumentExceptionSemSalvar() {
        Temporada temporada = Temporada.builder().id(1L).numRodadas(2)
                .status(StatusTemporada.EM_ANDAMENTO)
                .partidas(List.of(partida(1, StatusPartida.FINALIZADA), partida(2, StatusPartida.AGENDADA)))
                .build();
        when(repository.findById(1L)).thenReturn(Optional.of(temporada));

        assertThatThrownBy(() -> temporadaService.encerrar(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("não pode ser encerrada");

        assertThat(temporada.getStatus()).isEqualTo(StatusTemporada.EM_ANDAMENTO);
        verify(repository, never()).save(any(Temporada.class));
    }

    @Test
    void encerrar_quandoTemporadaCompleta_mudaStatusParaEncerradaESalva() {
        Temporada temporada = Temporada.builder().id(1L).numRodadas(2)
                .status(StatusTemporada.EM_ANDAMENTO)
                .partidas(List.of(partida(1, StatusPartida.FINALIZADA), partida(2, StatusPartida.FINALIZADA)))
                .build();
        when(repository.findById(1L)).thenReturn(Optional.of(temporada));
        when(repository.save(temporada)).thenReturn(temporada);
        when(mapper.toResponseDto(temporada)).thenReturn(TemporadaResponseDto.builder().id(1L)
                .status(StatusTemporada.ENCERRADA).build());

        TemporadaResponseDto resultado = temporadaService.encerrar(1L);

        assertThat(temporada.getStatus()).isEqualTo(StatusTemporada.ENCERRADA);
        assertThat(resultado.getStatus()).isEqualTo(StatusTemporada.ENCERRADA);
        verify(repository).save(temporada);
    }

    // ---------- findTemporadaAtualByCampeonato ----------

    @Test
    void findTemporadaAtualByCampeonato_quandoNaoExistemTemporadas_lancaEntityNotFoundException() {
        when(repository.findByCampeonatoId(7L)).thenReturn(List.of());

        assertThatThrownBy(() -> temporadaService.findTemporadaAtualByCampeonato(7L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Nenhuma temporada encontrada para o campeonato com id: 7");
    }

    @Test
    void findTemporadaAtualByCampeonato_quandoHaTemporadaEmAndamento_retornaEssaTemporada() {
        Temporada encerrada = Temporada.builder().id(1L).status(StatusTemporada.ENCERRADA).build();
        Temporada emAndamento = Temporada.builder().id(2L).status(StatusTemporada.EM_ANDAMENTO).build();
        Temporada planejada = Temporada.builder().id(3L).status(StatusTemporada.PLANEJADA).build();
        when(repository.findByCampeonatoId(7L)).thenReturn(List.of(encerrada, emAndamento, planejada));

        assertThat(temporadaService.findTemporadaAtualByCampeonato(7L)).isEqualTo(2L);
    }

    @Test
    void findTemporadaAtualByCampeonato_quandoNenhumaEmAndamento_retornaUltimaDaLista() {
        Temporada primeira = Temporada.builder().id(1L).status(StatusTemporada.ENCERRADA).build();
        Temporada ultima = Temporada.builder().id(2L).status(StatusTemporada.PLANEJADA).build();
        when(repository.findByCampeonatoId(7L)).thenReturn(List.of(primeira, ultima));

        assertThat(temporadaService.findTemporadaAtualByCampeonato(7L)).isEqualTo(2L);
    }

    // ---------- helpers ----------

    private static Partida partida(int rodada, StatusPartida status) {
        return Partida.builder().rodada(rodada).status(status).build();
    }
}
