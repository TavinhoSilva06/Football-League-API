package com.example.Football_League_API.service;

import com.example.Football_League_API.dto.request.CampeonatoRequestDto;
import com.example.Football_League_API.dto.response.CampeonatoResponseDto;
import com.example.Football_League_API.entity.Campeonato;
import com.example.Football_League_API.enu.FormatoCampeonato;
import com.example.Football_League_API.enu.TipoCampeonato;
import com.example.Football_League_API.exception.EntityNotFoundException;
import com.example.Football_League_API.mapper.CampeonatoMapper;
import com.example.Football_League_API.repository.CampeonatoRepository;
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
class CampeonatoServiceTest {

    @Mock
    private CampeonatoRepository repository;

    @Mock
    private CampeonatoMapper mapper;

    @InjectMocks
    private CampeonatoService campeonatoService;

    @Test
    void findAll_quandoExistemCampeonatos_retornaDtosNaMesmaOrdem() {
        Campeonato brasileirao = campeonato(1L, "Brasileirão Série A");
        Campeonato premier = campeonato(2L, "Premier League (England)");
        CampeonatoResponseDto dtoBrasileirao = CampeonatoResponseDto.builder().id(1L).nome("Brasileirão Série A").build();
        CampeonatoResponseDto dtoPremier = CampeonatoResponseDto.builder().id(2L).nome("Premier League (England)").build();
        when(repository.findAll()).thenReturn(List.of(brasileirao, premier));
        when(mapper.toResponseDto(brasileirao)).thenReturn(dtoBrasileirao);
        when(mapper.toResponseDto(premier)).thenReturn(dtoPremier);

        List<CampeonatoResponseDto> resultado = campeonatoService.findAll();

        assertThat(resultado).containsExactly(dtoBrasileirao, dtoPremier);
    }

    @Test
    void findAll_quandoNaoExistemCampeonatos_retornaListaVazia() {
        when(repository.findAll()).thenReturn(List.of());

        List<CampeonatoResponseDto> resultado = campeonatoService.findAll();

        assertThat(resultado).isEmpty();
    }

    @Test
    void findById_quandoExiste_retornaDtoDoCampeonato() {
        Campeonato entity = campeonato(1L, "Brasileirão Série A");
        CampeonatoResponseDto dto = CampeonatoResponseDto.builder().id(1L).nome("Brasileirão Série A").build();
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        when(mapper.toResponseDto(entity)).thenReturn(dto);

        CampeonatoResponseDto resultado = campeonatoService.findById(1L);

        assertThat(resultado).isSameAs(dto);
    }

    @Test
    void findById_quandoNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> campeonatoService.findById(99L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Campeonato não encontrado com id: 99");
    }

    @Test
    void create_quandoDtoValido_salvaEntidadeERetornaDto() {
        CampeonatoRequestDto dto = CampeonatoRequestDto.builder()
                .nome("Copa Libertadores").tipo(TipoCampeonato.CONTINENTAL).formato(FormatoCampeonato.PONTOS_CORRIDOS).build();
        Campeonato entidadeMontada = campeonato(null, "Copa Libertadores");
        Campeonato salvo = campeonato(3L, "Copa Libertadores");
        CampeonatoResponseDto respostaEsperada = CampeonatoResponseDto.builder().id(3L).nome("Copa Libertadores").build();
        when(mapper.toEntity(dto)).thenReturn(entidadeMontada);
        when(repository.save(entidadeMontada)).thenReturn(salvo);
        when(mapper.toResponseDto(salvo)).thenReturn(respostaEsperada);

        CampeonatoResponseDto resultado = campeonatoService.create(dto);

        assertThat(resultado).isSameAs(respostaEsperada);
        verify(repository).save(entidadeMontada);
    }

    @Test
    void update_quandoExiste_atualizaEntidadeESalvaRetornandoDto() {
        CampeonatoRequestDto dto = CampeonatoRequestDto.builder().nome("Brasileirão Série A").build();
        Campeonato existente = campeonato(1L, "Serie A");
        CampeonatoResponseDto respostaEsperada = CampeonatoResponseDto.builder().id(1L).nome("Brasileirão Série A").build();
        when(repository.findById(1L)).thenReturn(Optional.of(existente));
        when(repository.save(existente)).thenReturn(existente);
        when(mapper.toResponseDto(existente)).thenReturn(respostaEsperada);

        CampeonatoResponseDto resultado = campeonatoService.update(1L, dto);

        assertThat(resultado).isSameAs(respostaEsperada);
        verify(mapper).updateEntity(dto, existente);
        verify(repository).save(existente);
    }

    @Test
    void update_quandoNaoExiste_lancaEntityNotFoundSemAtualizarNemSalvar() {
        CampeonatoRequestDto dto = CampeonatoRequestDto.builder().nome("Qualquer").build();
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> campeonatoService.update(99L, dto))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Campeonato não encontrado com id: 99");
        verify(mapper, never()).updateEntity(any(), any());
        verify(repository, never()).save(any(Campeonato.class));
    }

    @Test
    void delete_quandoExiste_removeEntidade() {
        Campeonato existente = campeonato(1L, "Brasileirão Série A");
        when(repository.findById(1L)).thenReturn(Optional.of(existente));

        campeonatoService.delete(1L);

        verify(repository).delete(existente);
    }

    @Test
    void delete_quandoNaoExiste_lancaEntityNotFoundSemRemover() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> campeonatoService.delete(99L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Campeonato não encontrado com id: 99");
        verify(repository, never()).delete(any(Campeonato.class));
    }

    private static Campeonato campeonato(Long id, String nome) {
        return Campeonato.builder()
                .id(id)
                .nome(nome)
                .pais("Brazil")
                .tipo(TipoCampeonato.LIGA_NACIONAL)
                .formato(FormatoCampeonato.PONTOS_CORRIDOS)
                .descricao("Teste")
                .build();
    }
}
