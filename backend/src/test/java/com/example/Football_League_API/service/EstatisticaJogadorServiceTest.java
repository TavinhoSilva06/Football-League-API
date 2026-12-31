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
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
    private EstatisticaJogadorService estatisticaJogadorService;

    private static final Long JOGADOR_ID = 1L;
    private static final Long TEMPORADA_ID = 2L;

    // ---------- upsert ----------

    @Test
    void upsert_quandoJogadorNaoExiste_lancaEntityNotFoundException() {
        when(jogadorRepository.findById(JOGADOR_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> estatisticaJogadorService.upsert(JOGADOR_ID, TEMPORADA_ID, requestDto()))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Jogador não encontrado");

        verifyNoInteractions(temporadaRepository, estatisticaRepository);
    }

    @Test
    void upsert_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(jogadorRepository.findById(JOGADOR_ID)).thenReturn(Optional.of(jogador()));
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> estatisticaJogadorService.upsert(JOGADOR_ID, TEMPORADA_ID, requestDto()))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Temporada não encontrada");

        verifyNoInteractions(estatisticaRepository);
    }

    @Test
    void upsert_quandoEstatisticaNaoExiste_criaNovaEstatisticaComJogadorETemporadaESalva() {
        Jogador jogador = jogador();
        Temporada temporada = temporada();
        EstatisticaJogadorRequestDto dto = requestDto();
        when(jogadorRepository.findById(JOGADOR_ID)).thenReturn(Optional.of(jogador));
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.of(temporada));
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.empty());
        when(estatisticaRepository.save(any(EstatisticaJogador.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(any(EstatisticaJogador.class))).thenReturn(responseDto());

        estatisticaJogadorService.upsert(JOGADOR_ID, TEMPORADA_ID, dto);

        ArgumentCaptor<EstatisticaJogador> salva = ArgumentCaptor.forClass(EstatisticaJogador.class);
        verify(estatisticaRepository).save(salva.capture());
        assertThat(salva.getValue().getJogador()).isSameAs(jogador);
        assertThat(salva.getValue().getTemporada()).isSameAs(temporada);
    }

    @Test
    void upsert_quandoEstatisticaNaoExiste_aplicaDtoNaNovaEntidade() {
        Jogador jogador = jogador();
        Temporada temporada = temporada();
        EstatisticaJogadorRequestDto dto = requestDto();
        when(jogadorRepository.findById(JOGADOR_ID)).thenReturn(Optional.of(jogador));
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.of(temporada));
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.empty());
        when(estatisticaRepository.save(any(EstatisticaJogador.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(any(EstatisticaJogador.class))).thenReturn(responseDto());

        estatisticaJogadorService.upsert(JOGADOR_ID, TEMPORADA_ID, dto);

        ArgumentCaptor<EstatisticaJogador> aplicada = ArgumentCaptor.forClass(EstatisticaJogador.class);
        verify(mapper).updateEntityFromDto(eq(dto), aplicada.capture());
        assertThat(aplicada.getValue().getJogador()).isSameAs(jogador);
        assertThat(aplicada.getValue().getTemporada()).isSameAs(temporada);
    }

    @Test
    void upsert_quandoEstatisticaExiste_atualizaMesmaEntidadeSemCriarNova() {
        Jogador jogador = jogador();
        Temporada temporada = temporada();
        EstatisticaJogador existente = estatistica(jogador, temporada);
        EstatisticaJogadorRequestDto dto = requestDto();
        when(jogadorRepository.findById(JOGADOR_ID)).thenReturn(Optional.of(jogador));
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.of(temporada));
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.of(existente));
        when(estatisticaRepository.save(existente)).thenReturn(existente);
        when(mapper.toResponseDto(existente)).thenReturn(responseDto());

        estatisticaJogadorService.upsert(JOGADOR_ID, TEMPORADA_ID, dto);

        verify(mapper).updateEntityFromDto(dto, existente);
        verify(estatisticaRepository).save(existente);
    }

    @Test
    void upsert_quandoChamado_retornaDtoMapeadoDaEntidadeSalva() {
        Jogador jogador = jogador();
        Temporada temporada = temporada();
        EstatisticaJogador existente = estatistica(jogador, temporada);
        EstatisticaJogadorResponseDto esperado = responseDto();
        when(jogadorRepository.findById(JOGADOR_ID)).thenReturn(Optional.of(jogador));
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.of(temporada));
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.of(existente));
        when(estatisticaRepository.save(existente)).thenReturn(existente);
        when(mapper.toResponseDto(existente)).thenReturn(esperado);

        EstatisticaJogadorResponseDto resultado =
                estatisticaJogadorService.upsert(JOGADOR_ID, TEMPORADA_ID, requestDto());

        assertThat(resultado).isSameAs(esperado);
    }

    // ---------- findByJogadorAndTemporada ----------

    @Test
    void findByJogadorAndTemporada_quandoExiste_retornaDtoMapeado() {
        EstatisticaJogador estatistica = estatistica(jogador(), temporada());
        EstatisticaJogadorResponseDto esperado = responseDto();
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.of(estatistica));
        when(mapper.toResponseDto(estatistica)).thenReturn(esperado);

        EstatisticaJogadorResponseDto resultado =
                estatisticaJogadorService.findByJogadorAndTemporada(JOGADOR_ID, TEMPORADA_ID);

        assertThat(resultado).isSameAs(esperado);
    }

    @Test
    void findByJogadorAndTemporada_quandoNaoExiste_lancaEntityNotFoundException() {
        when(estatisticaRepository.findByJogadorIdAndTemporadaId(JOGADOR_ID, TEMPORADA_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> estatisticaJogadorService.findByJogadorAndTemporada(JOGADOR_ID, TEMPORADA_ID))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("jogador " + JOGADOR_ID)
                .hasMessageContaining("temporada " + TEMPORADA_ID);
    }

    // ---------- rankings: limite de paginação ----------

    @Test
    void getArtilharia_quandoLimiteAcimaDoMaximo_limitaTamanhoDaPaginaEm100() {
        ArgumentCaptor<Pageable> pagina = ArgumentCaptor.forClass(Pageable.class);
        when(estatisticaRepository.findArtilharia(eq(TEMPORADA_ID), any(Pageable.class))).thenReturn(List.of());

        estatisticaJogadorService.getArtilharia(TEMPORADA_ID, 500);

        verify(estatisticaRepository).findArtilharia(eq(TEMPORADA_ID), pagina.capture());
        assertThat(pagina.getValue().getPageNumber()).isZero();
        assertThat(pagina.getValue().getPageSize()).isEqualTo(100);
    }

    @Test
    void getArtilharia_quandoLimiteZero_usaTamanhoMinimoDeUm() {
        ArgumentCaptor<Pageable> pagina = ArgumentCaptor.forClass(Pageable.class);
        when(estatisticaRepository.findArtilharia(eq(TEMPORADA_ID), any(Pageable.class))).thenReturn(List.of());

        estatisticaJogadorService.getArtilharia(TEMPORADA_ID, 0);

        verify(estatisticaRepository).findArtilharia(eq(TEMPORADA_ID), pagina.capture());
        assertThat(pagina.getValue().getPageSize()).isEqualTo(1);
    }

    @Test
    void getArtilharia_quandoLimiteValido_usaTamanhoInformado() {
        ArgumentCaptor<Pageable> pagina = ArgumentCaptor.forClass(Pageable.class);
        when(estatisticaRepository.findArtilharia(eq(TEMPORADA_ID), any(Pageable.class))).thenReturn(List.of());

        estatisticaJogadorService.getArtilharia(TEMPORADA_ID, 5);

        verify(estatisticaRepository).findArtilharia(eq(TEMPORADA_ID), pagina.capture());
        assertThat(pagina.getValue().getPageSize()).isEqualTo(5);
    }

    @Test
    void getArtilharia_quandoRepositorioRetornaEstatisticas_mapeiaCadaUmaParaDto() {
        EstatisticaJogador primeira = estatistica(jogador(), temporada());
        EstatisticaJogador segunda = estatistica(jogador(), temporada());
        EstatisticaJogadorResponseDto dtoPrimeira = responseDto();
        EstatisticaJogadorResponseDto dtoSegunda = responseDto();
        when(estatisticaRepository.findArtilharia(eq(TEMPORADA_ID), any(Pageable.class)))
                .thenReturn(List.of(primeira, segunda));
        when(mapper.toResponseDto(primeira)).thenReturn(dtoPrimeira);
        when(mapper.toResponseDto(segunda)).thenReturn(dtoSegunda);

        List<EstatisticaJogadorResponseDto> resultado = estatisticaJogadorService.getArtilharia(TEMPORADA_ID, 10);

        assertThat(resultado).containsExactly(dtoPrimeira, dtoSegunda);
    }

    @Test
    void getAssistencias_quandoLimiteAcimaDoMaximo_limitaTamanhoDaPaginaEm100() {
        ArgumentCaptor<Pageable> pagina = ArgumentCaptor.forClass(Pageable.class);
        when(estatisticaRepository.findAssistencias(eq(TEMPORADA_ID), any(Pageable.class))).thenReturn(List.of());

        estatisticaJogadorService.getAssistencias(TEMPORADA_ID, 101);

        verify(estatisticaRepository).findAssistencias(eq(TEMPORADA_ID), pagina.capture());
        assertThat(pagina.getValue().getPageSize()).isEqualTo(100);
    }

    @Test
    void getCartoes_quandoRepositorioVazio_retornaListaVazia() {
        when(estatisticaRepository.findCartoes(eq(TEMPORADA_ID), any(Pageable.class))).thenReturn(List.of());

        List<EstatisticaJogadorResponseDto> resultado = estatisticaJogadorService.getCartoes(TEMPORADA_ID, 10);

        assertThat(resultado).isEmpty();
        verifyNoInteractions(mapper);
    }

    // ---------- getByTemporada ----------

    @Test
    void getByTemporada_quandoExistemEstatisticas_retornaDtosNaOrdemDoRepositorio() {
        EstatisticaJogador artilheiro = estatistica(jogador(), temporada());
        EstatisticaJogador outro = estatistica(jogador(), temporada());
        EstatisticaJogadorResponseDto dtoArtilheiro = responseDto();
        EstatisticaJogadorResponseDto dtoOutro = responseDto();
        when(estatisticaRepository.findByTemporadaIdOrderByGolsDesc(TEMPORADA_ID))
                .thenReturn(List.of(artilheiro, outro));
        when(mapper.toResponseDto(artilheiro)).thenReturn(dtoArtilheiro);
        when(mapper.toResponseDto(outro)).thenReturn(dtoOutro);

        List<EstatisticaJogadorResponseDto> resultado = estatisticaJogadorService.getByTemporada(TEMPORADA_ID);

        assertThat(resultado).containsExactly(dtoArtilheiro, dtoOutro);
    }

    @Test
    void getByTemporada_quandoNaoHaEstatisticas_retornaListaVazia() {
        when(estatisticaRepository.findByTemporadaIdOrderByGolsDesc(TEMPORADA_ID)).thenReturn(List.of());

        List<EstatisticaJogadorResponseDto> resultado = estatisticaJogadorService.getByTemporada(TEMPORADA_ID);

        assertThat(resultado).isEmpty();
    }

    // ---------- auxiliares ----------

    private EstatisticaJogadorRequestDto requestDto() {
        return EstatisticaJogadorRequestDto.builder()
                .jogos(10)
                .gols(5)
                .assistencias(2)
                .cartoesAmarelos(1)
                .cartoesVermelhos(0)
                .build();
    }

    private EstatisticaJogadorResponseDto responseDto() {
        return EstatisticaJogadorResponseDto.builder()
                .id(100L)
                .jogadorId(JOGADOR_ID)
                .temporadaId(TEMPORADA_ID)
                .build();
    }

    private Jogador jogador() {
        return Jogador.builder().id(JOGADOR_ID).nome("Pedro").build();
    }

    private Temporada temporada() {
        return Temporada.builder().id(TEMPORADA_ID).nome("2026").build();
    }

    private EstatisticaJogador estatistica(Jogador jogador, Temporada temporada) {
        return EstatisticaJogador.builder()
                .id(50L)
                .jogador(jogador)
                .temporada(temporada)
                .jogos(0)
                .gols(0)
                .assistencias(0)
                .cartoesAmarelos(0)
                .cartoesVermelhos(0)
                .build();
    }
}
