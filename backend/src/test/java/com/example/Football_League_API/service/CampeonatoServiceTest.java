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
    private CampeonatoService service;

    @Test
    void findAll_quandoExistemCampeonatos_retornaDtosNaMesmaOrdem() {
        Campeonato primeiro = Campeonato.builder().id(1L).nome("Brasileirão").build();
        Campeonato segundo = Campeonato.builder().id(2L).nome("Libertadores").build();
        CampeonatoResponseDto dtoPrimeiro = CampeonatoResponseDto.builder().id(1L).nome("Brasileirão").build();
        CampeonatoResponseDto dtoSegundo = CampeonatoResponseDto.builder().id(2L).nome("Libertadores").build();
        when(repository.findAll()).thenReturn(List.of(primeiro, segundo));
        when(mapper.toResponseDto(primeiro)).thenReturn(dtoPrimeiro);
        when(mapper.toResponseDto(segundo)).thenReturn(dtoSegundo);

        List<CampeonatoResponseDto> resultado = service.findAll();

        assertThat(resultado).containsExactly(dtoPrimeiro, dtoSegundo);
    }

    @Test
    void findAll_quandoNaoExistemCampeonatos_retornaListaVazia() {
        when(repository.findAll()).thenReturn(List.of());

        List<CampeonatoResponseDto> resultado = service.findAll();

        assertThat(resultado).isEmpty();
        verify(mapper, never()).toResponseDto(any());
    }

    @Test
    void findById_quandoExiste_retornaDtoDoCampeonato() {
        Campeonato entity = Campeonato.builder().id(3L).nome("Premier League").build();
        CampeonatoResponseDto dto = CampeonatoResponseDto.builder().id(3L).nome("Premier League").build();
        when(repository.findById(3L)).thenReturn(Optional.of(entity));
        when(mapper.toResponseDto(entity)).thenReturn(dto);

        CampeonatoResponseDto resultado = service.findById(3L);

        assertThat(resultado).isSameAs(dto);
    }

    @Test
    void findById_quandoNaoExiste_lancaEntityNotFoundException() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Campeonato não encontrado com id: 99");

        verify(mapper, never()).toResponseDto(any());
    }

    @Test
    void create_quandoDtoValido_salvaEntidadeERetornaDto() {
        CampeonatoRequestDto dto = CampeonatoRequestDto.builder()
                .nome("Copa do Brasil").pais("Brasil").tipo(TipoCampeonato.COPA)
                .descricao("Copa nacional").formato(FormatoCampeonato.MATA_MATA).build();
        Campeonato entidadeSemId = Campeonato.builder().nome("Copa do Brasil").build();
        Campeonato salvo = Campeonato.builder().id(10L).nome("Copa do Brasil").build();
        CampeonatoResponseDto respostaDto = CampeonatoResponseDto.builder().id(10L).nome("Copa do Brasil").build();
        when(mapper.toEntity(dto)).thenReturn(entidadeSemId);
        when(repository.save(entidadeSemId)).thenReturn(salvo);
        when(mapper.toResponseDto(salvo)).thenReturn(respostaDto);

        CampeonatoResponseDto resultado = service.create(dto);

        assertThat(resultado).isSameAs(respostaDto);
        verify(repository).save(entidadeSemId);
    }

    @Test
    void update_quandoExiste_atualizaEntidadeESalvaRetornandoDto() {
        CampeonatoRequestDto dto = CampeonatoRequestDto.builder().nome("Novo nome").build();
        Campeonato entity = Campeonato.builder().id(5L).nome("Nome antigo").build();
        CampeonatoResponseDto respostaDto = CampeonatoResponseDto.builder().id(5L).nome("Novo nome").build();
        when(repository.findById(5L)).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(entity)).thenReturn(respostaDto);

        CampeonatoResponseDto resultado = service.update(5L, dto);

        verify(mapper).updateEntity(dto, entity);
        verify(repository).save(entity);
        assertThat(resultado).isSameAs(respostaDto);
    }

    @Test
    void update_quandoNaoExiste_lancaEntityNotFoundSemAtualizarNemSalvar() {
        CampeonatoRequestDto dto = CampeonatoRequestDto.builder().nome("Qualquer").build();
        when(repository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(42L, dto))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Campeonato não encontrado com id: 42");

        verify(mapper, never()).updateEntity(any(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void delete_quandoExiste_removeEntidade() {
        Campeonato entity = Campeonato.builder().id(6L).nome("Série B").build();
        when(repository.findById(6L)).thenReturn(Optional.of(entity));

        service.delete(6L);

        verify(repository).delete(entity);
    }

    @Test
    void delete_quandoNaoExiste_lancaEntityNotFoundSemRemover() {
        when(repository.findById(77L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(77L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Campeonato não encontrado com id: 77");

        verify(repository, never()).delete(any());
    }
}
