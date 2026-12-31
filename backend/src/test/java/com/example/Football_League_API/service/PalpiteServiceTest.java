package com.example.Football_League_API.service;

import com.example.Football_League_API.dto.request.PalpiteRequestDto;
import com.example.Football_League_API.dto.response.JogoPalpiteResponseDto;
import com.example.Football_League_API.dto.response.PalpiteResponseDto;
import com.example.Football_League_API.dto.response.RodadaPalpitesResponseDto;
import com.example.Football_League_API.entity.Palpite;
import com.example.Football_League_API.entity.Partida;
import com.example.Football_League_API.entity.Temporada;
import com.example.Football_League_API.entity.Time;
import com.example.Football_League_API.entity.Usuario;
import com.example.Football_League_API.enu.StatusPartida;
import com.example.Football_League_API.event.PrazoPalpiteDefinidoEvent;
import com.example.Football_League_API.exception.EntityNotFoundException;
import com.example.Football_League_API.mapper.PalpiteMapper;
import com.example.Football_League_API.repository.PalpiteRepository;
import com.example.Football_League_API.repository.PartidaRepository;
import com.example.Football_League_API.repository.TemporadaRepository;
import com.example.Football_League_API.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PalpiteServiceTest {

    @Mock
    private PalpiteRepository palpiteRepository;

    @Mock
    private PartidaRepository partidaRepository;

    @Mock
    private TemporadaRepository temporadaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PalpiteMapper mapper;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private PalpiteService palpiteService;

    private static final Long TEMPORADA_ID = 1L;
    private static final Long USUARIO_ID = 3L;
    private static final String EMAIL = "aluno@teste.com";

    @BeforeEach
    void configurarPrazo() {
        // @Value nao e aplicado por @InjectMocks; define o valor padrao (4 minutos) manualmente
        ReflectionTestUtils.setField(palpiteService, "prazoMinutos", 4);
    }

    @AfterEach
    void limparAutenticacao() {
        SecurityContextHolder.clearContext();
    }

    // ---------- listarRodadaAtual ----------

    @Test
    void listarRodadaAtual_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> palpiteService.listarRodadaAtual(TEMPORADA_ID))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Temporada não encontrada");
    }

    @Test
    void listarRodadaAtual_quandoNaoHaPartidaAgendada_retornaRodadaVaziaSemConsultarPalpites() {
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.of(temporada()));
        when(partidaRepository.findFirstByTemporadaIdAndStatusOrderByRodadaAsc(TEMPORADA_ID, StatusPartida.AGENDADA))
                .thenReturn(Optional.empty());

        RodadaPalpitesResponseDto resultado = palpiteService.listarRodadaAtual(TEMPORADA_ID);

        assertThat(resultado.getRodada()).isNull();
        assertThat(resultado.getJogos()).isEmpty();
        assertThat(resultado.getPalpitesEnviados()).isZero();
        assertThat(resultado.getSemPalpites()).isFalse();
        verifyNoInteractions(palpiteRepository, usuarioRepository);
    }

    @Test
    void listarRodadaAtual_quandoPartidaSemPrazo_definePrazoPelaConfiguracaoESalva() {
        Partida partida = partidaAgendada(10L, 3, null);
        LocalDateTime antes = LocalDateTime.now();
        stubRodadaAtual(List.of(partida));
        stubUsuarioAutenticado();

        palpiteService.listarRodadaAtual(TEMPORADA_ID);

        LocalDateTime depois = LocalDateTime.now();
        assertThat(partida.getDataLimitePalpite())
                .isBetween(antes.plusMinutes(4), depois.plusMinutes(4));
        verify(partidaRepository).saveAll(List.of(partida));
    }

    @Test
    void listarRodadaAtual_quandoPartidaSemPrazo_publicaEventoComRodadaEPrazoDefinido() {
        Partida partida = partidaAgendada(10L, 3, null);
        stubRodadaAtual(List.of(partida));
        stubUsuarioAutenticado();

        palpiteService.listarRodadaAtual(TEMPORADA_ID);

        ArgumentCaptor<PrazoPalpiteDefinidoEvent> evento = ArgumentCaptor.forClass(PrazoPalpiteDefinidoEvent.class);
        verify(eventPublisher).publishEvent(evento.capture());
        assertThat(evento.getValue().temporadaId()).isEqualTo(TEMPORADA_ID);
        assertThat(evento.getValue().rodada()).isEqualTo(3);
        assertThat(evento.getValue().dataLimite()).isEqualTo(partida.getDataLimitePalpite());
    }

    @Test
    void listarRodadaAtual_quandoHaPalpitesDoUsuario_contaEnviadosAcertosEPontos() {
        Usuario usuario = usuario();
        Partida acertada = partidaAgendada(10L, 3, futuro());
        Partida errada = partidaAgendada(11L, 3, futuro());
        stubRodadaAtual(List.of(acertada, errada));
        stubUsuarioAutenticado();
        when(palpiteRepository.findByUsuarioIdAndPartida_Temporada_IdAndPartida_Rodada(USUARIO_ID, TEMPORADA_ID, 3))
                .thenReturn(List.of(
                        palpite(1L, usuario, acertada, 2, 1, true, 20),
                        palpite(2L, usuario, errada, 0, 0, false, 0)));

        RodadaPalpitesResponseDto resultado = palpiteService.listarRodadaAtual(TEMPORADA_ID);

        assertThat(resultado.getRodada()).isEqualTo(3);
        assertThat(resultado.getPalpitesEnviados()).isEqualTo(2);
        assertThat(resultado.getAcertos()).isEqualTo(1);
        assertThat(resultado.getPontosGanhos()).isEqualTo(20);
        assertThat(resultado.getSemPalpites()).isFalse();
    }

    @Test
    void listarRodadaAtual_quandoPrazoExpirado_marcaJogoComoBloqueado() {
        Partida expirada = partidaAgendada(10L, 3, passado());
        stubRodadaAtual(List.of(expirada));
        stubUsuarioAutenticado();

        RodadaPalpitesResponseDto resultado = palpiteService.listarRodadaAtual(TEMPORADA_ID);

        assertThat(resultado.getJogos()).hasSize(1);
        assertThat(resultado.getJogos().get(0).getBloqueado()).isTrue();
    }

    @Test
    void listarRodadaAtual_quandoUsuarioPalpitou_preencheDadosDoPalpiteNoJogo() {
        Usuario usuario = usuario();
        Partida partida = partidaAgendada(10L, 3, futuro());
        Palpite palpite = palpite(77L, usuario, partida, 2, 1, null, null);
        stubRodadaAtual(List.of(partida));
        stubUsuarioAutenticado();
        when(palpiteRepository.findByUsuarioIdAndPartida_Temporada_IdAndPartida_Rodada(USUARIO_ID, TEMPORADA_ID, 3))
                .thenReturn(List.of(palpite));

        JogoPalpiteResponseDto jogo = palpiteService.listarRodadaAtual(TEMPORADA_ID).getJogos().get(0);

        assertThat(jogo.getPalpiteId()).isEqualTo(77L);
        assertThat(jogo.getPalpiteMandante()).isEqualTo(2);
        assertThat(jogo.getPalpiteVisitante()).isEqualTo(1);
        assertThat(jogo.getBloqueado()).isFalse();
    }

    @Test
    void listarRodadaAtual_quandoUsuarioNaoAutenticado_lancaIllegalArgumentException() {
        Partida partida = partidaAgendada(10L, 3, futuro());
        stubRodadaAtual(List.of(partida));

        assertThatThrownBy(() -> palpiteService.listarRodadaAtual(TEMPORADA_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Usuário não autenticado");
    }

    @Test
    void listarRodadaAtual_quandoUsuarioNaoEncontrado_lancaEntityNotFoundException() {
        Partida partida = partidaAgendada(10L, 3, futuro());
        stubRodadaAtual(List.of(partida));
        autenticar();
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> palpiteService.listarRodadaAtual(TEMPORADA_ID))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining(EMAIL);
    }

    // ---------- listarResultados ----------

    @Test
    void listarResultados_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> palpiteService.listarResultados(TEMPORADA_ID))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Temporada não encontrada");
    }

    @Test
    void listarResultados_quandoHaPalpitesEmRodadasFinalizadas_retornaRodadasEmOrdemDecrescente() {
        Usuario usuario = usuario();
        Partida rodada1 = partidaFinalizada(10L, 1, 1, 0);
        Partida rodada2 = partidaFinalizada(11L, 2, 2, 2);
        stubResultados(List.of(rodada1, rodada2), List.of(
                palpite(1L, usuario, rodada1, 1, 0, true, 20),
                palpite(2L, usuario, rodada2, 2, 2, true, 20)));
        stubUsuarioAutenticado();

        List<RodadaPalpitesResponseDto> resultado = palpiteService.listarResultados(TEMPORADA_ID);

        assertThat(resultado).extracting(RodadaPalpitesResponseDto::getRodada).containsExactly(2, 1);
    }

    @Test
    void listarResultados_quandoRodadaComAcertos_somaAcertosEPontos() {
        Usuario usuario = usuario();
        Partida jogo1 = partidaFinalizada(10L, 1, 1, 0);
        Partida jogo2 = partidaFinalizada(11L, 1, 3, 1);
        stubResultados(List.of(jogo1, jogo2), List.of(
                palpite(1L, usuario, jogo1, 1, 0, true, 20),
                palpite(2L, usuario, jogo2, 0, 0, false, 0)));
        stubUsuarioAutenticado();

        RodadaPalpitesResponseDto rodada = palpiteService.listarResultados(TEMPORADA_ID).get(0);

        assertThat(rodada.getPalpitesEnviados()).isEqualTo(2);
        assertThat(rodada.getAcertos()).isEqualTo(1);
        assertThat(rodada.getPontosGanhos()).isEqualTo(20);
        assertThat(rodada.getSemPalpites()).isFalse();
    }

    @Test
    void listarResultados_quandoPalpiteSemAcertoAinda_naoEntraNoResultado() {
        Usuario usuario = usuario();
        Partida jogo = partidaFinalizada(10L, 1, 1, 0);
        stubResultados(List.of(jogo), List.of(palpite(1L, usuario, jogo, 1, 0, null, null)));
        stubUsuarioAutenticado();

        RodadaPalpitesResponseDto rodada = palpiteService.listarResultados(TEMPORADA_ID).get(0);

        assertThat(rodada.getJogos()).isEmpty();
        assertThat(rodada.getPalpitesEnviados()).isZero();
        assertThat(rodada.getSemPalpites()).isTrue();
    }

    @Test
    void listarResultados_quandoNaoHaPartidasFinalizadas_retornaListaVazia() {
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.of(temporada()));
        stubUsuarioAutenticado();

        List<RodadaPalpitesResponseDto> resultado = palpiteService.listarResultados(TEMPORADA_ID);

        assertThat(resultado).isEmpty();
    }

    // ---------- salvar ----------

    @Test
    void salvar_quandoUsuarioNaoAutenticado_lancaIllegalArgumentException() {
        assertThatThrownBy(() -> palpiteService.salvar(requestDto(10L, 1, 0)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Usuário não autenticado");

        verifyNoInteractions(partidaRepository, palpiteRepository);
    }

    @Test
    void salvar_quandoPartidaNaoExiste_lancaEntityNotFoundException() {
        autenticar();
        stubUsuarioAutenticadoAposAutenticar();
        when(partidaRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> palpiteService.salvar(requestDto(10L, 1, 0)))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Partida não encontrada com id: 10");

        verify(palpiteRepository, never()).save(any());
    }

    @Test
    void salvar_quandoPartidaNaoAgendada_lancaIllegalArgumentException() {
        Partida finalizada = partidaFinalizada(10L, 1, 2, 1);
        autenticar();
        stubUsuarioAutenticadoAposAutenticar();
        when(partidaRepository.findById(10L)).thenReturn(Optional.of(finalizada));

        assertThatThrownBy(() -> palpiteService.salvar(requestDto(10L, 1, 0)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Palpites encerrados para esta partida");

        verify(palpiteRepository, never()).save(any());
    }

    @Test
    void salvar_quandoPrazoExpirado_lancaIllegalArgumentExceptionSemSalvar() {
        Partida expirada = partidaAgendada(10L, 1, passado());
        autenticar();
        stubUsuarioAutenticadoAposAutenticar();
        when(partidaRepository.findById(10L)).thenReturn(Optional.of(expirada));

        assertThatThrownBy(() -> palpiteService.salvar(requestDto(10L, 1, 0)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Prazo para palpites desta rodada encerrado");

        verify(palpiteRepository, never()).save(any());
    }

    @Test
    void salvar_quandoPalpiteNovo_criaPalpiteComGolsDoDtoESalva() {
        Usuario usuario = usuario();
        Partida partida = partidaAgendada(10L, 1, futuro());
        autenticar();
        stubUsuarioAutenticadoAposAutenticar();
        when(partidaRepository.findById(10L)).thenReturn(Optional.of(partida));
        when(palpiteRepository.findByUsuarioIdAndPartidaId(USUARIO_ID, 10L)).thenReturn(Optional.empty());

        palpiteService.salvar(requestDto(10L, 2, 1));

        ArgumentCaptor<Palpite> salvo = ArgumentCaptor.forClass(Palpite.class);
        verify(palpiteRepository).save(salvo.capture());
        assertThat(salvo.getValue().getUsuario()).isEqualTo(usuario);
        assertThat(salvo.getValue().getPartida()).isSameAs(partida);
        assertThat(salvo.getValue().getGolsMandante()).isEqualTo(2);
        assertThat(salvo.getValue().getGolsVisitante()).isEqualTo(1);
        assertThat(salvo.getValue().getCriadoEm()).isNotNull();
    }

    @Test
    void salvar_quandoPalpiteJaExiste_atualizaGolsDoMesmoPalpite() {
        Usuario usuario = usuario();
        Partida partida = partidaAgendada(10L, 1, futuro());
        Palpite existente = palpite(55L, usuario, partida, 0, 0, null, null);
        autenticar();
        stubUsuarioAutenticadoAposAutenticar();
        when(partidaRepository.findById(10L)).thenReturn(Optional.of(partida));
        when(palpiteRepository.findByUsuarioIdAndPartidaId(USUARIO_ID, 10L)).thenReturn(Optional.of(existente));

        palpiteService.salvar(requestDto(10L, 3, 0));

        assertThat(existente.getGolsMandante()).isEqualTo(3);
        assertThat(existente.getGolsVisitante()).isZero();
        verify(palpiteRepository).save(existente);
    }

    @Test
    void salvar_quandoChamado_retornaDtoDoPalpiteSalvo() {
        Partida partida = partidaAgendada(10L, 1, futuro());
        PalpiteResponseDto esperado = PalpiteResponseDto.builder().id(99L).build();
        autenticar();
        stubUsuarioAutenticadoAposAutenticar();
        when(partidaRepository.findById(10L)).thenReturn(Optional.of(partida));
        when(palpiteRepository.findByUsuarioIdAndPartidaId(USUARIO_ID, 10L)).thenReturn(Optional.empty());
        when(palpiteRepository.save(any(Palpite.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(any(Palpite.class))).thenReturn(esperado);

        PalpiteResponseDto resultado = palpiteService.salvar(requestDto(10L, 1, 0));

        assertThat(resultado).isSameAs(esperado);
    }

    @Test
    void salvar_quandoPrazoNaoDefinido_definePrazoPublicaEventoEPermiteSalvar() {
        Partida semPrazo = partidaAgendada(10L, 1, null);
        autenticar();
        stubUsuarioAutenticadoAposAutenticar();
        when(partidaRepository.findById(10L)).thenReturn(Optional.of(semPrazo));
        when(palpiteRepository.findByUsuarioIdAndPartidaId(USUARIO_ID, 10L)).thenReturn(Optional.empty());

        palpiteService.salvar(requestDto(10L, 1, 0));

        assertThat(semPrazo.getDataLimitePalpite()).isNotNull();
        verify(palpiteRepository).save(any(Palpite.class));
        verify(eventPublisher).publishEvent(any(PrazoPalpiteDefinidoEvent.class));
    }

    // ---------- salvarLote ----------

    @Test
    void salvarLote_quandoUsuarioNaoAutenticado_lancaIllegalArgumentException() {
        assertThatThrownBy(() -> palpiteService.salvarLote(List.of(requestDto(10L, 1, 0))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Usuário não autenticado");

        verifyNoInteractions(partidaRepository, palpiteRepository);
    }

    @Test
    void salvarLote_quandoPartidaNaoExiste_lancaEntityNotFoundException() {
        autenticar();
        stubUsuarioAutenticadoAposAutenticar();
        when(partidaRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> palpiteService.salvarLote(List.of(requestDto(10L, 1, 0))))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Partida não encontrada com id: 10");

        verify(palpiteRepository, never()).saveAll(anyIterable());
    }

    @Test
    void salvarLote_quandoPartidaNaoAgendada_lancaIllegalArgumentException() {
        autenticar();
        stubUsuarioAutenticadoAposAutenticar();
        when(partidaRepository.findById(10L)).thenReturn(Optional.of(partidaFinalizada(10L, 1, 1, 1)));

        assertThatThrownBy(() -> palpiteService.salvarLote(List.of(requestDto(10L, 1, 0))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Palpites encerrados para esta partida");

        verify(palpiteRepository, never()).saveAll(anyIterable());
    }

    @Test
    void salvarLote_quandoPrazoExpiradoEmUmaPartida_lancaIllegalArgumentExceptionSemSalvarNada() {
        Partida aberta = partidaAgendada(10L, 1, futuro());
        Partida expirada = partidaAgendada(11L, 1, passado());
        autenticar();
        stubUsuarioAutenticadoAposAutenticar();
        when(partidaRepository.findById(10L)).thenReturn(Optional.of(aberta));
        when(partidaRepository.findById(11L)).thenReturn(Optional.of(expirada));

        assertThatThrownBy(() -> palpiteService.salvarLote(List.of(
                requestDto(10L, 1, 0), requestDto(11L, 2, 2))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Prazo para palpites desta rodada encerrado");

        verify(palpiteRepository, never()).saveAll(anyIterable());
    }

    @Test
    void salvarLote_quandoPartidaRepetidaNoLote_consideraSomenteOUltimoPalpite() {
        Partida partida = partidaAgendada(10L, 1, futuro());
        autenticar();
        stubUsuarioAutenticadoAposAutenticar();
        when(partidaRepository.findById(10L)).thenReturn(Optional.of(partida));
        when(palpiteRepository.findByUsuarioIdAndPartidaId(USUARIO_ID, 10L)).thenReturn(Optional.empty());
        when(palpiteRepository.saveAll(anyIterable())).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(any(Palpite.class))).thenAnswer(inv -> dtoComGols(inv.getArgument(0)));

        List<PalpiteResponseDto> resultado = palpiteService.salvarLote(List.of(
                requestDto(10L, 1, 0), requestDto(10L, 2, 2)));

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getGolsMandante()).isEqualTo(2);
        assertThat(resultado.get(0).getGolsVisitante()).isEqualTo(2);
    }

    @Test
    void salvarLote_quandoValido_salvaTodosOsPalpitesERetornaDtos() {
        Partida partida10 = partidaAgendada(10L, 1, futuro());
        Partida partida11 = partidaAgendada(11L, 1, futuro());
        autenticar();
        stubUsuarioAutenticadoAposAutenticar();
        when(partidaRepository.findById(10L)).thenReturn(Optional.of(partida10));
        when(partidaRepository.findById(11L)).thenReturn(Optional.of(partida11));
        when(palpiteRepository.saveAll(anyIterable())).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(any(Palpite.class))).thenAnswer(inv -> dtoComGols(inv.getArgument(0)));

        List<PalpiteResponseDto> resultado = palpiteService.salvarLote(List.of(
                requestDto(10L, 1, 0), requestDto(11L, 0, 3)));

        assertThat(resultado).extracting(PalpiteResponseDto::getGolsMandante).containsExactly(1, 0);
        assertThat(resultado).extracting(PalpiteResponseDto::getGolsVisitante).containsExactly(0, 3);
        verify(palpiteRepository).saveAll(anyIterable());
    }

    // ---------- avaliarRodada ----------

    @Test
    void avaliarRodada_quandoPalpiteAcerta_concedePontosDaPatenteBronzeEAtualizaUsuario() {
        Usuario usuario = usuario();
        Partida partida = partidaFinalizada(10L, 1, 2, 1);
        Palpite palpite = palpite(1L, usuario, partida, 2, 1, null, null);
        stubAvaliacao(List.of(palpite), List.of(usuario));

        PalpiteService.AvaliacaoRodada resultado = palpiteService.avaliarRodada(TEMPORADA_ID, 1);

        assertThat(palpite.getAcerto()).isTrue();
        assertThat(palpite.getPontosGanhos()).isEqualTo(20);
        assertThat(usuario.getPontos()).isEqualTo(20);
        assertThat(resultado.palpitesAvaliados()).isEqualTo(1);
        assertThat(resultado.pontosDistribuidos()).isEqualTo(20);
        verify(palpiteRepository).saveAll(List.of(palpite));
        verify(usuarioRepository).saveAll(any());
    }

    @Test
    void avaliarRodada_quandoPalpiteErra_marcaSemAcertoESemPontos() {
        Usuario usuario = usuario();
        Partida partida = partidaFinalizada(10L, 1, 2, 1);
        Palpite palpite = palpite(1L, usuario, partida, 1, 1, null, null);
        stubAvaliacao(List.of(palpite), List.of(usuario));

        PalpiteService.AvaliacaoRodada resultado = palpiteService.avaliarRodada(TEMPORADA_ID, 1);

        assertThat(palpite.getAcerto()).isFalse();
        assertThat(palpite.getPontosGanhos()).isZero();
        assertThat(usuario.getPontos()).isZero();
        assertThat(resultado.palpitesAvaliados()).isEqualTo(1);
        assertThat(resultado.pontosDistribuidos()).isZero();
    }

    @Test
    void avaliarRodada_quandoUsuarioEmPatentePrata_concedeDezoitoPontosPorAcerto() {
        Usuario usuario = usuario();
        usuario.setPontos(1000);
        Partida partida = partidaFinalizada(10L, 1, 0, 0);
        Palpite palpite = palpite(1L, usuario, partida, 0, 0, null, null);
        stubAvaliacao(List.of(palpite), List.of(usuario));

        PalpiteService.AvaliacaoRodada resultado = palpiteService.avaliarRodada(TEMPORADA_ID, 1);

        assertThat(palpite.getPontosGanhos()).isEqualTo(18);
        assertThat(usuario.getPontos()).isEqualTo(1018);
        assertThat(resultado.pontosDistribuidos()).isEqualTo(18);
    }

    @Test
    void avaliarRodada_quandoVariosPalpitesDoMesmoUsuario_somaPontosNoUsuario() {
        Usuario usuario = usuario();
        Partida jogo1 = partidaFinalizada(10L, 1, 1, 0);
        Partida jogo2 = partidaFinalizada(11L, 1, 2, 2);
        Palpite palpite1 = palpite(1L, usuario, jogo1, 1, 0, null, null);
        Palpite palpite2 = palpite(2L, usuario, jogo2, 2, 2, null, null);
        stubAvaliacao(List.of(palpite1, palpite2), List.of(usuario));

        PalpiteService.AvaliacaoRodada resultado = palpiteService.avaliarRodada(TEMPORADA_ID, 1);

        assertThat(usuario.getPontos()).isEqualTo(40);
        assertThat(resultado.palpitesAvaliados()).isEqualTo(2);
        assertThat(resultado.pontosDistribuidos()).isEqualTo(40);
    }

    @Test
    void avaliarRodada_quandoPalpiteJaAvaliado_ignoraPalpite() {
        Usuario usuario = usuario();
        Partida partida = partidaFinalizada(10L, 1, 2, 1);
        Palpite jaAvaliado = palpite(1L, usuario, partida, 2, 1, true, 20);
        stubAvaliacao(List.of(jaAvaliado), List.of(usuario));

        PalpiteService.AvaliacaoRodada resultado = palpiteService.avaliarRodada(TEMPORADA_ID, 1);

        assertThat(resultado.palpitesAvaliados()).isZero();
        assertThat(resultado.pontosDistribuidos()).isZero();
        assertThat(usuario.getPontos()).isZero();
    }

    @Test
    void avaliarRodada_quandoPartidaNaoFinalizada_ignoraPalpite() {
        Usuario usuario = usuario();
        Partida agendada = partidaAgendada(10L, 1, futuro());
        agendada.setGolsMandante(2);
        agendada.setGolsVisitante(1);
        Palpite palpite = palpite(1L, usuario, agendada, 2, 1, null, null);
        stubAvaliacao(List.of(palpite), List.of());

        PalpiteService.AvaliacaoRodada resultado = palpiteService.avaliarRodada(TEMPORADA_ID, 1);

        assertThat(resultado.palpitesAvaliados()).isZero();
        assertThat(palpite.getAcerto()).isNull();
    }

    @Test
    void avaliarRodada_quandoPartidaSemGols_ignoraPalpite() {
        Usuario usuario = usuario();
        Partida semGols = partidaFinalizada(10L, 1, null, null);
        Palpite palpite = palpite(1L, usuario, semGols, 2, 1, null, null);
        stubAvaliacao(List.of(palpite), List.of());

        PalpiteService.AvaliacaoRodada resultado = palpiteService.avaliarRodada(TEMPORADA_ID, 1);

        assertThat(resultado.palpitesAvaliados()).isZero();
        assertThat(palpite.getAcerto()).isNull();
    }

    @Test
    void avaliarRodada_quandoUsuarioNaoEncontradoNoRepositorio_lancaEntityNotFoundException() {
        Usuario usuario = usuario();
        Partida partida = partidaFinalizada(10L, 1, 2, 1);
        Palpite palpite = palpite(1L, usuario, partida, 2, 1, null, null);
        stubAvaliacao(List.of(palpite), List.of());

        assertThatThrownBy(() -> palpiteService.avaliarRodada(TEMPORADA_ID, 1))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Usuário não encontrado com id: " + USUARIO_ID);
    }

    // ---------- auxiliares ----------

    private void stubRodadaAtual(List<Partida> partidasDaRodada) {
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.of(temporada()));
        when(partidaRepository.findFirstByTemporadaIdAndStatusOrderByRodadaAsc(TEMPORADA_ID, StatusPartida.AGENDADA))
                .thenReturn(Optional.of(partidasDaRodada.get(0)));
        when(partidaRepository.findByTemporadaIdAndRodada(TEMPORADA_ID, partidasDaRodada.get(0).getRodada()))
                .thenReturn(partidasDaRodada);
    }

    private void stubResultados(List<Partida> finalizadas, List<Palpite> palpites) {
        when(temporadaRepository.findById(TEMPORADA_ID)).thenReturn(Optional.of(temporada()));
        when(palpiteRepository.findByUsuarioIdAndPartida_Temporada_Id(USUARIO_ID, TEMPORADA_ID)).thenReturn(palpites);
        when(partidaRepository.findByTemporadaIdAndStatus(TEMPORADA_ID, StatusPartida.FINALIZADA))
                .thenReturn(finalizadas);
    }

    private void stubAvaliacao(List<Palpite> palpites, List<Usuario> usuarios) {
        when(palpiteRepository.findByPartida_Temporada_IdAndPartida_Rodada(TEMPORADA_ID, 1)).thenReturn(palpites);
        when(usuarioRepository.findAllById(anyIterable())).thenReturn(usuarios);
    }

    private void stubUsuarioAutenticado() {
        autenticar();
        stubUsuarioAutenticadoAposAutenticar();
    }

    private void stubUsuarioAutenticadoAposAutenticar() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario()));
    }

    private void autenticar() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(EMAIL, null, List.of()));
    }

    private PalpiteRequestDto requestDto(Long partidaId, int golsMandante, int golsVisitante) {
        return PalpiteRequestDto.builder()
                .partidaId(partidaId)
                .golsMandante(golsMandante)
                .golsVisitante(golsVisitante)
                .build();
    }

    private PalpiteResponseDto dtoComGols(Palpite palpite) {
        return PalpiteResponseDto.builder()
                .golsMandante(palpite.getGolsMandante())
                .golsVisitante(palpite.getGolsVisitante())
                .build();
    }

    private Usuario usuario() {
        return Usuario.builder()
                .id(USUARIO_ID)
                .nome("Aluno")
                .email(EMAIL)
                .senha("senha-hash")
                .pontos(0)
                .build();
    }

    private Temporada temporada() {
        return Temporada.builder().id(TEMPORADA_ID).nome("2026").build();
    }

    private Time time(String nome) {
        return Time.builder().id((long) nome.length()).nome(nome).escudoUrl("https://escudo/" + nome).build();
    }

    private Partida partidaAgendada(Long id, Integer rodada, LocalDateTime dataLimite) {
        return Partida.builder()
                .id(id)
                .temporada(temporada())
                .rodada(rodada)
                .timeMandante(time("Flamengo"))
                .timeVisitante(time("Vasco"))
                .dataLimitePalpite(dataLimite)
                .status(StatusPartida.AGENDADA)
                .build();
    }

    private Partida partidaFinalizada(Long id, Integer rodada, Integer golsMandante, Integer golsVisitante) {
        Partida partida = partidaAgendada(id, rodada, passado());
        partida.setStatus(StatusPartida.FINALIZADA);
        partida.setGolsMandante(golsMandante);
        partida.setGolsVisitante(golsVisitante);
        return partida;
    }

    private Palpite palpite(Long id, Usuario usuario, Partida partida, Integer golsMandante, Integer golsVisitante,
                            Boolean acerto, Integer pontosGanhos) {
        return Palpite.builder()
                .id(id)
                .usuario(usuario)
                .partida(partida)
                .golsMandante(golsMandante)
                .golsVisitante(golsVisitante)
                .acerto(acerto)
                .pontosGanhos(pontosGanhos)
                .criadoEm(LocalDateTime.now())
                .build();
    }

    private LocalDateTime futuro() {
        return LocalDateTime.now().plusHours(1);
    }

    private LocalDateTime passado() {
        return LocalDateTime.now().minusHours(1);
    }
}
