package com.example.Football_League_API.service;

import com.example.Football_League_API.dto.request.EstatisticaJogadorRequestDto;
import com.example.Football_League_API.dto.response.EstatisticaJogadorResponseDto;
import com.example.Football_League_API.entity.EstatisticaJogador;
import com.example.Football_League_API.entity.Jogador;
import com.example.Football_League_API.entity.Temporada;
import com.example.Football_League_API.exception.EntityNotFoundException;
import com.example.Football_League_API.mapper.EstatisticaJogadorMapper;
import com.example.Football_League_API.repository.EstatisticaJogadorRepository;
import com.example.Football_League_API.repository.JogadorRepository;
import com.example.Football_League_API.repository.TemporadaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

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
class EstatisticaJogadorServiceTest {

    @Mock
    private EstatisticaJogadorRepository estatisticaRepository;

    @Mock
    private JogadorRepository jogadorRepository;

    @Mock
    private TemporadaRepository temporadaRepository;

    @Mock
    private EstatisticaJogadorMapper mapper;

    @InjectMocks
    private EstatisticaJogadorService service;

    // ---------- upsert ----------

    @Test
    void upsert_quandoJogadorNaoExiste_lancaEntityNotFoundException() {
        when(jogadorRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.upsert(1L, 2L, dtoValido()))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Jogador não encontrado com ID: 1");

        verifyNoInteractions(temporadaRepository, estatisticaRepository, mapper);
    }

    @Test
    void upsert_quandoTemporadaNaoExiste_lancaEntityNotFoundExceptionSemSalvar() {
        when(jogadorRepository.findById(1L)).thenReturn(Optional.of(jogador(1L)));
        when(temporadaRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.upsert(1L, 2L, dtoValido()))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Temporada não encontrada com ID: 2");

        verify(estatisticaRepository, never()).save(any());
    }

    @Test
    void upsert_quandoEstatisticaNaoExiste_criaNovaEstatisticaComJogadorETemporadaESalva() {
        Jogador jogador = jogador(1L);
        Temporada temporada = temporada(2L);
        stubJogadorETemporada(jogador, temporada);
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(1L, 2L)).thenReturn(Optional.empty());
        when(estatisticaRepository.save(any(EstatisticaJogador.class))).thenAnswer(inv -> inv.getArgument(0));

        service.upsert(1L, 2L, dtoValido());

        ArgumentCaptor<EstatisticaJogador> captor = ArgumentCaptor.forClass(EstatisticaJogador.class);
        verify(estatisticaRepository).save(captor.capture());
        assertThat(captor.getValue().getJogador()).isSameAs(jogador);
        assertThat(captor.getValue().getTemporada()).isSameAs(temporada);
    }

    @Test
    void upsert_quandoEstatisticaNaoExiste_aplicaDtoNaNovaEntidade() {
        stubJogadorETemporada(jogador(1L), temporada(2L));
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(1L, 2L)).thenReturn(Optional.empty());
        when(estatisticaRepository.save(any(EstatisticaJogador.class))).thenAnswer(inv -> inv.getArgument(0));
        EstatisticaJogadorRequestDto dto = dtoValido();

        service.upsert(1L, 2L, dto);

        ArgumentCaptor<EstatisticaJogador> captor = ArgumentCaptor.forClass(EstatisticaJogador.class);
        verify(estatisticaRepository).save(captor.capture());
        verify(mapper).updateEntityFromDto(dto, captor.getValue());
    }

    @Test
    void upsert_quandoEstatisticaExiste_atualizaMesmaEntidadeSemCriarNova() {
        EstatisticaJogador existente = EstatisticaJogador.builder().id(50L).gols(3).build();
        stubJogadorETemporada(jogador(1L), temporada(2L));
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(1L, 2L)).thenReturn(Optional.of(existente));
        when(estatisticaRepository.save(any(EstatisticaJogador.class))).thenAnswer(inv -> inv.getArgument(0));
        EstatisticaJogadorRequestDto dto = dtoValido();

        service.upsert(1L, 2L, dto);

        verify(mapper).updateEntityFromDto(dto, existente);
        verify(estatisticaRepository).save(existente);
    }

    @Test
    void upsert_quandoChamado_retornaDtoMapeadoDaEntidadeSalva() {
        EstatisticaJogador salva = EstatisticaJogador.builder().id(60L).build();
        EstatisticaJogadorResponseDto dto = EstatisticaJogadorResponseDto.builder().id(60L).build();
        stubJogadorETemporada(jogador(1L), temporada(2L));
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(1L, 2L)).thenReturn(Optional.empty());
        when(estatisticaRepository.save(any(EstatisticaJogador.class))).thenReturn(salva);
        when(mapper.toResponseDto(salva)).thenReturn(dto);

        EstatisticaJogadorResponseDto resultado = service.upsert(1L, 2L, dtoValido());

        assertThat(resultado).isSameAs(dto);
    }

    // ---------- findByJogadorAndTemporada ----------

    @Test
    void findByJogadorAndTemporada_quandoExiste_retornaDtoMapeado() {
        EstatisticaJogador estatistica = EstatisticaJogador.builder().id(70L).build();
        EstatisticaJogadorResponseDto dto = EstatisticaJogadorResponseDto.builder().id(70L).build();
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(1L, 2L)).thenReturn(Optional.of(estatistica));
        when(mapper.toResponseDto(estatistica)).thenReturn(dto);

        EstatisticaJogadorResponseDto resultado = service.findByJogadorAndTemporada(1L, 2L);

        assertThat(resultado).isSameAs(dto);
    }

    @Test
    void findByJogadorAndTemporada_quandoNaoExiste_lancaEntityNotFoundException() {
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(1L, 2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByJogadorAndTemporada(1L, 2L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Estatística não encontrada para jogador 1 na temporada 2");

        verify(mapper, never()).toResponseDto(any());
    }

    // ---------- rankings ----------

    @Test
    void getArtilharia_quandoRepositorioRetornaEstatisticas_mapeiaCadaUmaParaDto() {
        EstatisticaJogador primeira = EstatisticaJogador.builder().id(1L).gols(10).build();
        EstatisticaJogador segunda = EstatisticaJogador.builder().id(2L).gols(7).build();
        EstatisticaJogadorResponseDto dtoPrimeira = EstatisticaJogadorResponseDto.builder().id(1L).build();
        EstatisticaJogadorResponseDto dtoSegunda = EstatisticaJogadorResponseDto.builder().id(2L).build();
        when(estatisticaRepository.findArtilharia(1L, PageRequest.of(0, 5)))
                .thenReturn(List.of(primeira, segunda));
        when(mapper.toResponseDto(primeira)).thenReturn(dtoPrimeira);
        when(mapper.toResponseDto(segunda)).thenReturn(dtoSegunda);

        List<EstatisticaJogadorResponseDto> resultado = service.getArtilharia(1L, 5);

        assertThat(resultado).containsExactly(dtoPrimeira, dtoSegunda);
    }

    @Test
    void getArtilharia_quandoLimiteValido_usaTamanhoInformado() {
        service.getArtilharia(1L, 5);

        verify(estatisticaRepository).findArtilharia(1L, PageRequest.of(0, 5));
    }

    @Test
    void getArtilharia_quandoLimiteAcimaDoMaximo_limitaTamanhoDaPaginaEm100() {
        service.getArtilharia(1L, 500);

        verify(estatisticaRepository).findArtilharia(1L, PageRequest.of(0, 100));
    }

    @Test
    void getArtilharia_quandoLimiteZero_usaTamanhoMinimoDeUm() {
        service.getArtilharia(1L, 0);

        verify(estatisticaRepository).findArtilharia(1L, PageRequest.of(0, 1));
    }

    @Test
    void getAssistencias_quandoLimiteAcimaDoMaximo_limitaTamanhoDaPaginaEm100() {
        service.getAssistencias(1L, 1000);

        verify(estatisticaRepository).findAssistencias(1L, PageRequest.of(0, 100));
    }

    @Test
    void getCartoes_quandoRepositorioVazio_retornaListaVazia() {
        when(estatisticaRepository.findCartoes(1L, PageRequest.of(0, 10))).thenReturn(List.of());

        List<EstatisticaJogadorResponseDto> resultado = service.getCartoes(1L, 10);

        assertThat(resultado).isEmpty();
        verify(mapper, never()).toResponseDto(any());
    }

    @Test
    void getByTemporada_quandoExistemEstatisticas_retornaDtosNaOrdemDoRepositorio() {
        EstatisticaJogador primeira = EstatisticaJogador.builder().id(1L).gols(9).build();
        EstatisticaJogador segunda = EstatisticaJogador.builder().id(2L).gols(4).build();
        EstatisticaJogadorResponseDto dtoPrimeira = EstatisticaJogadorResponseDto.builder().id(1L).build();
        EstatisticaJogadorResponseDto dtoSegunda = EstatisticaJogadorResponseDto.builder().id(2L).build();
        when(estatisticaRepository.findByTemporadaIdOrderByGolsDesc(2L)).thenReturn(List.of(primeira, segunda));
        when(mapper.toResponseDto(primeira)).thenReturn(dtoPrimeira);
        when(mapper.toResponseDto(segunda)).thenReturn(dtoSegunda);

        List<EstatisticaJogadorResponseDto> resultado = service.getByTemporada(2L);

        assertThat(resultado).containsExactly(dtoPrimeira, dtoSegunda);
    }

    @Test
    void getByTemporada_quandoNaoHaEstatisticas_retornaListaVazia() {
        when(estatisticaRepository.findByTemporadaIdOrderByGolsDesc(2L)).thenReturn(List.of());

        List<EstatisticaJogadorResponseDto> resultado = service.getByTemporada(2L);

        assertThat(resultado).isEmpty();
    }

    // ---------- helpers ----------

    private void stubJogadorETemporada(Jogador jogador, Temporada temporada) {
        when(jogadorRepository.findById(1L)).thenReturn(Optional.of(jogador));
        when(temporadaRepository.findById(2L)).thenReturn(Optional.of(temporada));
    }

    private EstatisticaJogadorRequestDto dtoValido() {
        return EstatisticaJogadorRequestDto.builder()
                .jogos(10).gols(4).assistencias(2).cartoesAmarelos(1).cartoesVermelhos(0)
                .build();
    }

    private Jogador jogador(Long id) {
        return Jogador.builder().id(id).nome("Jogador " + id).build();
    }

    private Temporada temporada(Long id) {
        return Temporada.builder().id(id).nome("Temporada " + id).build();
    }
}
