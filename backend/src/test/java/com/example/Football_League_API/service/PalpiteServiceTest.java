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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PalpiteServiceTest {

    private static final String EMAIL = "ana@teste.com";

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
    private PalpiteService service;

    @BeforeEach
    void configurarPrazo() {
        // prazoMinutos vem de @Value("${palpite.prazo-minutos:4}") e não é injetado sem contexto Spring
        ReflectionTestUtils.setField(service, "prazoMinutos", 4);
    }

    @AfterEach
    void limparSeguranca() {
        SecurityContextHolder.clearContext();
    }

    // ---------- listarRodadaAtual ----------

    @Test
    void listarRodadaAtual_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.listarRodadaAtual(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Temporada não encontrada com id: 1");
        verify(partidaRepository, never()).findFirstByTemporadaIdAndStatusOrderByRodadaAsc(any(), any());
    }

    @Test
    void listarRodadaAtual_quandoNaoHaPartidaAgendada_retornaRodadaVaziaSemConsultarPalpites() {
        Temporada temporada = temporada(1L);
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(partidaRepository.findFirstByTemporadaIdAndStatusOrderByRodadaAsc(1L, StatusPartida.AGENDADA))
                .thenReturn(Optional.empty());

        RodadaPalpitesResponseDto result = service.listarRodadaAtual(1L);

        assertThat(result.getTemporadaId()).isEqualTo(1L);
        assertThat(result.getRodada()).isNull();
        assertThat(result.getJogos()).isEmpty();
        assertThat(result.getPalpitesEnviados()).isZero();
        assertThat(result.getAcertos()).isZero();
        assertThat(result.getPontosGanhos()).isZero();
        assertThat(result.getSemPalpites()).isFalse();
        verify(palpiteRepository, never()).findByUsuarioIdAndPartida_Temporada_IdAndPartida_Rodada(any(), any(), any());
    }

    @Test
    void listarRodadaAtual_quandoUsuarioNaoAutenticado_lancaIllegalArgumentException() {
        Temporada temporada = temporada(1L);
        Partida p1 = partidaAgendada(1L, temporada, 1);
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(partidaRepository.findFirstByTemporadaIdAndStatusOrderByRodadaAsc(1L, StatusPartida.AGENDADA))
                .thenReturn(Optional.of(p1));
        when(partidaRepository.findByTemporadaIdAndRodada(1L, 1)).thenReturn(List.of(p1));

        assertThatThrownBy(() -> service.listarRodadaAtual(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Usuário não autenticado");
    }

    @Test
    void listarRodadaAtual_quandoUsuarioNaoEncontrado_lancaEntityNotFoundException() {
        autenticar(EMAIL);
        Temporada temporada = temporada(1L);
        Partida p1 = partidaAgendada(1L, temporada, 1);
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(partidaRepository.findFirstByTemporadaIdAndStatusOrderByRodadaAsc(1L, StatusPartida.AGENDADA))
                .thenReturn(Optional.of(p1));
        when(partidaRepository.findByTemporadaIdAndRodada(1L, 1)).thenReturn(List.of(p1));
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.listarRodadaAtual(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Usuário não encontrado: " + EMAIL);
    }

    @Test
    void listarRodadaAtual_quandoHaPalpitesDoUsuario_contaEnviadosAcertosEPontos() {
        autenticar(EMAIL);
        Usuario usuario = usuario();
        Temporada temporada = temporada(1L);
        Partida p1 = partidaAgendada(1L, temporada, 2);
        Partida p2 = partidaAgendada(2L, temporada, 2);
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(partidaRepository.findFirstByTemporadaIdAndStatusOrderByRodadaAsc(1L, StatusPartida.AGENDADA))
                .thenReturn(Optional.of(p1));
        when(partidaRepository.findByTemporadaIdAndRodada(1L, 2)).thenReturn(List.of(p1, p2));
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(palpiteRepository.findByUsuarioIdAndPartida_Temporada_IdAndPartida_Rodada(5L, 1L, 2))
                .thenReturn(List.of(
                        palpite(100L, usuario, p1, 2, 1, true, 20),
                        palpite(101L, usuario, p2, 0, 0, false, 0)));

        RodadaPalpitesResponseDto result = service.listarRodadaAtual(1L);

        assertThat(result.getRodada()).isEqualTo(2);
        assertThat(result.getDataLimitePalpite()).isEqualTo(p1.getDataLimitePalpite());
        assertThat(result.getPalpitesEnviados()).isEqualTo(2);
        assertThat(result.getAcertos()).isEqualTo(1);
        assertThat(result.getPontosGanhos()).isEqualTo(20);
        assertThat(result.getSemPalpites()).isFalse();
    }

    @Test
    void listarRodadaAtual_quandoUsuarioPalpitou_preencheDadosDoPalpiteNoJogo() {
        autenticar(EMAIL);
        Usuario usuario = usuario();
        Temporada temporada = temporada(1L);
        Partida p1 = partidaAgendada(1L, temporada, 2);
        Partida p2 = partidaAgendada(2L, temporada, 2);
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(partidaRepository.findFirstByTemporadaIdAndStatusOrderByRodadaAsc(1L, StatusPartida.AGENDADA))
                .thenReturn(Optional.of(p1));
        when(partidaRepository.findByTemporadaIdAndRodada(1L, 2)).thenReturn(List.of(p1, p2));
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(palpiteRepository.findByUsuarioIdAndPartida_Temporada_IdAndPartida_Rodada(5L, 1L, 2))
                .thenReturn(List.of(palpite(100L, usuario, p1, 3, 1, null, null)));

        RodadaPalpitesResponseDto result = service.listarRodadaAtual(1L);

        JogoPalpiteResponseDto jogoComPalpite = result.getJogos().get(0);
        JogoPalpiteResponseDto jogoSemPalpite = result.getJogos().get(1);
        assertThat(jogoComPalpite.getPartidaId()).isEqualTo(1L);
        assertThat(jogoComPalpite.getPalpiteId()).isEqualTo(100L);
        assertThat(jogoComPalpite.getPalpiteMandante()).isEqualTo(3);
        assertThat(jogoComPalpite.getPalpiteVisitante()).isEqualTo(1);
        assertThat(jogoComPalpite.getMandanteNome()).isEqualTo("Mandante 1");
        assertThat(jogoSemPalpite.getPalpiteId()).isNull();
        assertThat(jogoSemPalpite.getPalpiteMandante()).isNull();
    }

    @Test
    void listarRodadaAtual_quandoPrazoExpirado_marcaJogoComoBloqueado() {
        autenticar(EMAIL);
        Usuario usuario = usuario();
        Temporada temporada = temporada(1L);
        Partida p1 = partida(1L, temporada, 2, StatusPartida.AGENDADA, LocalDateTime.now().minusHours(1));
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(partidaRepository.findFirstByTemporadaIdAndStatusOrderByRodadaAsc(1L, StatusPartida.AGENDADA))
                .thenReturn(Optional.of(p1));
        when(partidaRepository.findByTemporadaIdAndRodada(1L, 2)).thenReturn(List.of(p1));
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));

        RodadaPalpitesResponseDto result = service.listarRodadaAtual(1L);

        assertThat(result.getJogos().get(0).getBloqueado()).isTrue();
    }

    @Test
    void listarRodadaAtual_quandoPartidaSemPrazo_definePrazoPelaConfiguracaoESalva() {
        autenticar(EMAIL);
        Usuario usuario = usuario();
        Temporada temporada = temporada(1L);
        Partida p1 = partida(1L, temporada, 2, StatusPartida.AGENDADA, null);
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(partidaRepository.findFirstByTemporadaIdAndStatusOrderByRodadaAsc(1L, StatusPartida.AGENDADA))
                .thenReturn(Optional.of(p1));
        when(partidaRepository.findByTemporadaIdAndRodada(1L, 2)).thenReturn(List.of(p1));
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));

        RodadaPalpitesResponseDto result = service.listarRodadaAtual(1L);

        verify(partidaRepository).saveAll(anyIterable());
        assertThat(p1.getDataLimitePalpite()).isNotNull();
        assertThat(result.getDataLimitePalpite()).isEqualTo(p1.getDataLimitePalpite());
    }

    @Test
    void listarRodadaAtual_quandoPartidaSemPrazo_publicaEventoComRodadaEPrazoDefinido() {
        autenticar(EMAIL);
        Usuario usuario = usuario();
        Temporada temporada = temporada(1L);
        Partida p1 = partida(1L, temporada, 2, StatusPartida.AGENDADA, null);
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(partidaRepository.findFirstByTemporadaIdAndStatusOrderByRodadaAsc(1L, StatusPartida.AGENDADA))
                .thenReturn(Optional.of(p1));
        when(partidaRepository.findByTemporadaIdAndRodada(1L, 2)).thenReturn(List.of(p1));
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));

        service.listarRodadaAtual(1L);

        ArgumentCaptor<PrazoPalpiteDefinidoEvent> evento = ArgumentCaptor.forClass(PrazoPalpiteDefinidoEvent.class);
        verify(eventPublisher).publishEvent(evento.capture());
        assertThat(evento.getValue().temporadaId()).isEqualTo(1L);
        assertThat(evento.getValue().rodada()).isEqualTo(2);
        assertThat(evento.getValue().dataLimite()).isEqualTo(p1.getDataLimitePalpite());
    }

    // ---------- listarResultados ----------

    @Test
    void listarResultados_quandoTemporadaNaoExiste_lancaEntityNotFoundException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.listarResultados(1L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Temporada não encontrada com ID: 1");
        verify(usuarioRepository, never()).findByEmail(any());
    }

    @Test
    void listarResultados_quandoUsuarioNaoAutenticado_lancaIllegalArgumentException() {
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada(1L)));

        assertThatThrownBy(() -> service.listarResultados(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Usuário não autenticado");
    }

    @Test
    void listarResultados_quandoHaPalpitesEmRodadasFinalizadas_retornaRodadasEmOrdemDecrescente() {
        autenticar(EMAIL);
        Usuario usuario = usuario();
        Temporada temporada = temporada(1L);
        Partida f1 = finalizada(1L, temporada, 1, 2, 1);
        Partida f2 = finalizada(2L, temporada, 2, 0, 0);
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(palpiteRepository.findByUsuarioIdAndPartida_Temporada_Id(5L, 1L)).thenReturn(List.of(
                palpite(100L, usuario, f1, 2, 1, true, 20),
                palpite(101L, usuario, f2, 0, 0, true, 18)));
        when(partidaRepository.findByTemporadaIdAndStatus(1L, StatusPartida.FINALIZADA)).thenReturn(List.of(f1, f2));

        List<RodadaPalpitesResponseDto> result = service.listarResultados(1L);

        assertThat(result).extracting(RodadaPalpitesResponseDto::getRodada).containsExactly(2, 1);
    }

    @Test
    void listarResultados_quandoRodadaComAcertos_somaAcertosEPontos() {
        autenticar(EMAIL);
        Usuario usuario = usuario();
        Temporada temporada = temporada(1L);
        Partida f1 = finalizada(1L, temporada, 1, 2, 1);
        Partida f2 = finalizada(2L, temporada, 1, 1, 0);
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(palpiteRepository.findByUsuarioIdAndPartida_Temporada_Id(5L, 1L)).thenReturn(List.of(
                palpite(100L, usuario, f1, 2, 1, true, 20),
                palpite(101L, usuario, f2, 3, 0, false, 0)));
        when(partidaRepository.findByTemporadaIdAndStatus(1L, StatusPartida.FINALIZADA)).thenReturn(List.of(f1, f2));

        List<RodadaPalpitesResponseDto> result = service.listarResultados(1L);

        RodadaPalpitesResponseDto rodada = result.get(0);
        assertThat(rodada.getRodada()).isEqualTo(1);
        assertThat(rodada.getPalpitesEnviados()).isEqualTo(2);
        assertThat(rodada.getAcertos()).isEqualTo(1);
        assertThat(rodada.getPontosGanhos()).isEqualTo(20);
        assertThat(rodada.getSemPalpites()).isFalse();
    }

    @Test
    void listarResultados_quandoPalpiteSemAcertoAinda_naoEntraNoResultado() {
        autenticar(EMAIL);
        Usuario usuario = usuario();
        Temporada temporada = temporada(1L);
        Partida f1 = finalizada(1L, temporada, 1, 2, 1);
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(palpiteRepository.findByUsuarioIdAndPartida_Temporada_Id(5L, 1L))
                .thenReturn(List.of(palpite(100L, usuario, f1, 2, 1, null, null)));
        when(partidaRepository.findByTemporadaIdAndStatus(1L, StatusPartida.FINALIZADA)).thenReturn(List.of(f1));

        List<RodadaPalpitesResponseDto> result = service.listarResultados(1L);

        RodadaPalpitesResponseDto rodada = result.get(0);
        assertThat(rodada.getJogos()).isEmpty();
        assertThat(rodada.getPalpitesEnviados()).isZero();
        assertThat(rodada.getSemPalpites()).isTrue();
    }

    @Test
    void listarResultados_quandoNaoHaPartidasFinalizadas_retornaListaVazia() {
        autenticar(EMAIL);
        Usuario usuario = usuario();
        Temporada temporada = temporada(1L);
        when(temporadaRepository.findById(1L)).thenReturn(Optional.of(temporada));
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(partidaRepository.findByTemporadaIdAndStatus(1L, StatusPartida.FINALIZADA)).thenReturn(List.of());

        List<RodadaPalpitesResponseDto> result = service.listarResultados(1L);

        assertThat(result).isEmpty();
    }

    // ---------- salvar ----------

    @Test
    void salvar_quandoUsuarioNaoAutenticado_lancaIllegalArgumentException() {
        PalpiteRequestDto dto = requestDto(1L, 2, 1);

        assertThatThrownBy(() -> service.salvar(dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Usuário não autenticado");
        verify(partidaRepository, never()).findById(any());
        verify(palpiteRepository, never()).save(any());
    }

    @Test
    void salvar_quandoPartidaNaoExiste_lancaEntityNotFoundException() {
        autenticar(EMAIL);
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario()));
        when(partidaRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.salvar(requestDto(10L, 2, 1)))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Partida não encontrada com id: 10");
        verify(palpiteRepository, never()).save(any());
    }

    @Test
    void salvar_quandoPartidaNaoAgendada_lancaIllegalArgumentException() {
        autenticar(EMAIL);
        Partida finalizada = partida(1L, temporada(1L), 1, StatusPartida.FINALIZADA, LocalDateTime.now().plusHours(1));
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario()));
        when(partidaRepository.findById(1L)).thenReturn(Optional.of(finalizada));

        assertThatThrownBy(() -> service.salvar(requestDto(1L, 2, 1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Palpites encerrados para esta partida");
        verify(palpiteRepository, never()).save(any());
    }

    @Test
    void salvar_quandoPrazoExpirado_lancaIllegalArgumentExceptionSemSalvar() {
        autenticar(EMAIL);
        Partida partida = partida(1L, temporada(1L), 1, StatusPartida.AGENDADA, LocalDateTime.now().minusHours(1));
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario()));
        when(partidaRepository.findById(1L)).thenReturn(Optional.of(partida));

        assertThatThrownBy(() -> service.salvar(requestDto(1L, 2, 1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Prazo para palpites desta rodada encerrado");
        verify(palpiteRepository, never()).save(any());
    }

    @Test
    void salvar_quandoPalpiteNovo_criaPalpiteComGolsDoDtoESalva() {
        autenticar(EMAIL);
        Usuario usuario = usuario();
        Partida partida = partidaAgendada(1L, temporada(1L), 1);
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(partidaRepository.findById(1L)).thenReturn(Optional.of(partida));
        when(palpiteRepository.findByUsuarioIdAndPartidaId(5L, 1L)).thenReturn(Optional.empty());
        when(palpiteRepository.save(any(Palpite.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(any(Palpite.class))).thenReturn(PalpiteResponseDto.builder().build());

        service.salvar(requestDto(1L, 2, 1));

        ArgumentCaptor<Palpite> salvo = ArgumentCaptor.forClass(Palpite.class);
        verify(palpiteRepository).save(salvo.capture());
        assertThat(salvo.getValue().getUsuario()).isEqualTo(usuario);
        assertThat(salvo.getValue().getPartida()).isEqualTo(partida);
        assertThat(salvo.getValue().getGolsMandante()).isEqualTo(2);
        assertThat(salvo.getValue().getGolsVisitante()).isEqualTo(1);
        assertThat(salvo.getValue().getCriadoEm()).isNotNull();
    }

    @Test
    void salvar_quandoPalpiteJaExiste_atualizaGolsDoMesmoPalpite() {
        autenticar(EMAIL);
        Usuario usuario = usuario();
        Partida partida = partidaAgendada(1L, temporada(1L), 1);
        Palpite existente = palpite(100L, usuario, partida, 0, 0, null, null);
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(partidaRepository.findById(1L)).thenReturn(Optional.of(partida));
        when(palpiteRepository.findByUsuarioIdAndPartidaId(5L, 1L)).thenReturn(Optional.of(existente));
        when(palpiteRepository.save(any(Palpite.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(any(Palpite.class))).thenReturn(PalpiteResponseDto.builder().build());

        service.salvar(requestDto(1L, 3, 2));

        assertThat(existente.getId()).isEqualTo(100L);
        assertThat(existente.getGolsMandante()).isEqualTo(3);
        assertThat(existente.getGolsVisitante()).isEqualTo(2);
        verify(palpiteRepository).save(existente);
    }

    @Test
    void salvar_quandoChamado_retornaDtoDoPalpiteSalvo() {
        autenticar(EMAIL);
        Usuario usuario = usuario();
        Partida partida = partidaAgendada(1L, temporada(1L), 1);
        PalpiteResponseDto dto = PalpiteResponseDto.builder().id(50L).partidaId(1L).golsMandante(2).golsVisitante(1).build();
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(partidaRepository.findById(1L)).thenReturn(Optional.of(partida));
        when(palpiteRepository.findByUsuarioIdAndPartidaId(5L, 1L)).thenReturn(Optional.empty());
        when(palpiteRepository.save(any(Palpite.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(any(Palpite.class))).thenReturn(dto);

        PalpiteResponseDto result = service.salvar(requestDto(1L, 2, 1));

        assertThat(result).isSameAs(dto);
    }

    @Test
    void salvar_quandoPrazoNaoDefinido_definePrazoPublicaEventoEPermiteSalvar() {
        autenticar(EMAIL);
        Usuario usuario = usuario();
        Partida partida = partida(1L, temporada(1L), 2, StatusPartida.AGENDADA, null);
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(partidaRepository.findById(1L)).thenReturn(Optional.of(partida));
        when(palpiteRepository.findByUsuarioIdAndPartidaId(5L, 1L)).thenReturn(Optional.empty());
        when(palpiteRepository.save(any(Palpite.class))).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(any(Palpite.class))).thenReturn(PalpiteResponseDto.builder().build());

        service.salvar(requestDto(1L, 2, 1));

        assertThat(partida.getDataLimitePalpite()).isNotNull();
        ArgumentCaptor<PrazoPalpiteDefinidoEvent> evento = ArgumentCaptor.forClass(PrazoPalpiteDefinidoEvent.class);
        verify(eventPublisher).publishEvent(evento.capture());
        assertThat(evento.getValue().temporadaId()).isEqualTo(1L);
        assertThat(evento.getValue().rodada()).isEqualTo(2);
        verify(palpiteRepository).save(any(Palpite.class));
    }

    // ---------- salvarLote ----------

    @Test
    void salvarLote_quandoUsuarioNaoAutenticado_lancaIllegalArgumentException() {
        assertThatThrownBy(() -> service.salvarLote(List.of(requestDto(1L, 2, 1))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Usuário não autenticado");
        verify(partidaRepository, never()).findById(any());
        verify(palpiteRepository, never()).saveAll(anyIterable());
    }

    @Test
    void salvarLote_quandoPartidaNaoExiste_lancaEntityNotFoundException() {
        autenticar(EMAIL);
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario()));
        when(partidaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.salvarLote(List.of(requestDto(1L, 2, 1))))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Partida não encontrada com id: 1");
        verify(palpiteRepository, never()).saveAll(anyIterable());
    }

    @Test
    void salvarLote_quandoPartidaNaoAgendada_lancaIllegalArgumentException() {
        autenticar(EMAIL);
        Partida finalizada = partida(1L, temporada(1L), 1, StatusPartida.FINALIZADA, LocalDateTime.now().plusHours(1));
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario()));
        when(partidaRepository.findById(1L)).thenReturn(Optional.of(finalizada));

        assertThatThrownBy(() -> service.salvarLote(List.of(requestDto(1L, 2, 1))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Palpites encerrados para esta partida");
        verify(palpiteRepository, never()).saveAll(anyIterable());
    }

    @Test
    void salvarLote_quandoPrazoExpiradoEmUmaPartida_lancaIllegalArgumentExceptionSemSalvarNada() {
        autenticar(EMAIL);
        Usuario usuario = usuario();
        Temporada temporada = temporada(1L);
        Partida p1 = partidaAgendada(1L, temporada, 1);
        Partida p2 = partida(2L, temporada, 1, StatusPartida.AGENDADA, LocalDateTime.now().minusHours(1));
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(partidaRepository.findById(1L)).thenReturn(Optional.of(p1));
        when(partidaRepository.findById(2L)).thenReturn(Optional.of(p2));
        when(palpiteRepository.findByUsuarioIdAndPartidaId(5L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.salvarLote(List.of(requestDto(1L, 2, 1), requestDto(2L, 0, 0))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Prazo para palpites desta rodada encerrado");
        verify(palpiteRepository, never()).saveAll(anyIterable());
    }

    @Test
    void salvarLote_quandoValido_salvaTodosOsPalpitesERetornaDtos() {
        autenticar(EMAIL);
        Usuario usuario = usuario();
        Temporada temporada = temporada(1L);
        Partida p1 = partidaAgendada(1L, temporada, 1);
        Partida p2 = partidaAgendada(2L, temporada, 1);
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(partidaRepository.findById(1L)).thenReturn(Optional.of(p1));
        when(partidaRepository.findById(2L)).thenReturn(Optional.of(p2));
        when(palpiteRepository.findByUsuarioIdAndPartidaId(5L, 1L)).thenReturn(Optional.empty());
        when(palpiteRepository.findByUsuarioIdAndPartidaId(5L, 2L)).thenReturn(Optional.empty());
        when(palpiteRepository.saveAll(anyIterable())).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(any(Palpite.class)))
                .thenAnswer(inv -> PalpiteResponseDto.builder()
                        .partidaId(((Palpite) inv.getArgument(0)).getPartida().getId())
                        .build());

        List<PalpiteResponseDto> result = service.salvarLote(List.of(requestDto(1L, 2, 1), requestDto(2L, 0, 0)));

        assertThat(result).extracting(PalpiteResponseDto::getPartidaId).containsExactly(1L, 2L);
        verify(palpiteRepository).saveAll(anyIterable());
    }

    @Test
    void salvarLote_quandoPartidaRepetidaNoLote_consideraSomenteOUltimoPalpite() {
        autenticar(EMAIL);
        Usuario usuario = usuario();
        Partida p1 = partidaAgendada(1L, temporada(1L), 1);
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(partidaRepository.findById(1L)).thenReturn(Optional.of(p1));
        when(palpiteRepository.findByUsuarioIdAndPartidaId(5L, 1L)).thenReturn(Optional.empty());
        when(palpiteRepository.saveAll(anyIterable())).thenAnswer(inv -> inv.getArgument(0));
        when(mapper.toResponseDto(any(Palpite.class))).thenReturn(PalpiteResponseDto.builder().build());

        List<PalpiteResponseDto> result = service.salvarLote(List.of(requestDto(1L, 1, 0), requestDto(1L, 3, 3)));

        assertThat(result).hasSize(1);
        ArgumentCaptor<Palpite> palpite = ArgumentCaptor.forClass(Palpite.class);
        verify(mapper).toResponseDto(palpite.capture());
        assertThat(palpite.getValue().getGolsMandante()).isEqualTo(3);
        assertThat(palpite.getValue().getGolsVisitante()).isEqualTo(3);
    }

    // ---------- avaliarRodada ----------

    @Test
    void avaliarRodada_quandoPalpiteAcerta_concedePontosDaPatenteBronzeEAtualizaUsuario() {
        Usuario usuario = usuario();
        Temporada temporada = temporada(1L);
        Partida f1 = finalizada(1L, temporada, 1, 2, 1);
        Palpite palpite = palpite(100L, usuario, f1, 2, 1, null, null);
        when(palpiteRepository.findByPartida_Temporada_IdAndPartida_Rodada(1L, 1)).thenReturn(List.of(palpite));
        when(usuarioRepository.findAllById(anyIterable())).thenReturn(List.of(usuario));

        PalpiteService.AvaliacaoRodada result = service.avaliarRodada(1L, 1);

        assertThat(result.palpitesAvaliados()).isEqualTo(1);
        assertThat(result.pontosDistribuidos()).isEqualTo(20);
        assertThat(palpite.getAcerto()).isTrue();
        assertThat(palpite.getPontosGanhos()).isEqualTo(20);
        assertThat(usuario.getPontos()).isEqualTo(20);
        verify(usuarioRepository).saveAll(anyIterable());
    }

    @Test
    void avaliarRodada_quandoVariosPalpitesDoMesmoUsuario_somaPontosNoUsuario() {
        Usuario usuario = usuario();
        Temporada temporada = temporada(1L);
        Partida f1 = finalizada(1L, temporada, 1, 2, 1);
        Partida f2 = finalizada(2L, temporada, 1, 0, 0);
        Palpite pA = palpite(100L, usuario, f1, 2, 1, null, null);
        Palpite pB = palpite(101L, usuario, f2, 0, 0, null, null);
        when(palpiteRepository.findByPartida_Temporada_IdAndPartida_Rodada(1L, 1)).thenReturn(List.of(pA, pB));
        when(usuarioRepository.findAllById(anyIterable())).thenReturn(List.of(usuario));

        PalpiteService.AvaliacaoRodada result = service.avaliarRodada(1L, 1);

        assertThat(result.palpitesAvaliados()).isEqualTo(2);
        assertThat(result.pontosDistribuidos()).isEqualTo(40);
        assertThat(usuario.getPontos()).isEqualTo(40);
    }

    @Test
    void avaliarRodada_quandoPalpiteErra_marcaSemAcertoESemPontos() {
        Usuario usuario = usuario();
        Temporada temporada = temporada(1L);
        Partida f1 = finalizada(1L, temporada, 1, 2, 1);
        Palpite palpite = palpite(100L, usuario, f1, 1, 0, null, null);
        when(palpiteRepository.findByPartida_Temporada_IdAndPartida_Rodada(1L, 1)).thenReturn(List.of(palpite));
        when(usuarioRepository.findAllById(anyIterable())).thenReturn(List.of(usuario));

        PalpiteService.AvaliacaoRodada result = service.avaliarRodada(1L, 1);

        assertThat(result.palpitesAvaliados()).isEqualTo(1);
        assertThat(result.pontosDistribuidos()).isZero();
        assertThat(palpite.getAcerto()).isFalse();
        assertThat(palpite.getPontosGanhos()).isZero();
        assertThat(usuario.getPontos()).isZero();
    }

    @Test
    void avaliarRodada_quandoUsuarioEmPatentePrata_concedeDezoitoPontosPorAcerto() {
        Usuario usuario = usuario();
        usuario.setPontos(1000);
        Temporada temporada = temporada(1L);
        Partida f1 = finalizada(1L, temporada, 1, 2, 1);
        Palpite palpite = palpite(100L, usuario, f1, 2, 1, null, null);
        when(palpiteRepository.findByPartida_Temporada_IdAndPartida_Rodada(1L, 1)).thenReturn(List.of(palpite));
        when(usuarioRepository.findAllById(anyIterable())).thenReturn(List.of(usuario));

        PalpiteService.AvaliacaoRodada result = service.avaliarRodada(1L, 1);

        assertThat(result.pontosDistribuidos()).isEqualTo(18);
        assertThat(palpite.getPontosGanhos()).isEqualTo(18);
        assertThat(usuario.getPontos()).isEqualTo(1018);
    }

    @Test
    void avaliarRodada_quandoPalpiteJaAvaliado_ignoraPalpite() {
        Usuario usuario = usuario();
        Temporada temporada = temporada(1L);
        Partida f1 = finalizada(1L, temporada, 1, 2, 1);
        Palpite palpite = palpite(100L, usuario, f1, 2, 1, true, 5);
        when(palpiteRepository.findByPartida_Temporada_IdAndPartida_Rodada(1L, 1)).thenReturn(List.of(palpite));

        PalpiteService.AvaliacaoRodada result = service.avaliarRodada(1L, 1);

        assertThat(result.palpitesAvaliados()).isZero();
        assertThat(result.pontosDistribuidos()).isZero();
        assertThat(palpite.getPontosGanhos()).isEqualTo(5);
        assertThat(usuario.getPontos()).isZero();
    }

    @Test
    void avaliarRodada_quandoPartidaNaoFinalizada_ignoraPalpite() {
        Usuario usuario = usuario();
        Temporada temporada = temporada(1L);
        Partida agendada = partida(1L, temporada, 1, StatusPartida.AGENDADA, LocalDateTime.now().plusHours(1));
        agendada.setGolsMandante(2);
        agendada.setGolsVisitante(1);
        Palpite palpite = palpite(100L, usuario, agendada, 2, 1, null, null);
        when(palpiteRepository.findByPartida_Temporada_IdAndPartida_Rodada(1L, 1)).thenReturn(List.of(palpite));

        PalpiteService.AvaliacaoRodada result = service.avaliarRodada(1L, 1);

        assertThat(result.palpitesAvaliados()).isZero();
        assertThat(palpite.getAcerto()).isNull();
        assertThat(palpite.getPontosGanhos()).isNull();
    }

    @Test
    void avaliarRodada_quandoPartidaSemGols_ignoraPalpite() {
        Usuario usuario = usuario();
        Temporada temporada = temporada(1L);
        Partida finalizadaSemGols = partida(1L, temporada, 1, StatusPartida.FINALIZADA, LocalDateTime.now().plusHours(1));
        Palpite palpite = palpite(100L, usuario, finalizadaSemGols, 2, 1, null, null);
        when(palpiteRepository.findByPartida_Temporada_IdAndPartida_Rodada(1L, 1)).thenReturn(List.of(palpite));

        PalpiteService.AvaliacaoRodada result = service.avaliarRodada(1L, 1);

        assertThat(result.palpitesAvaliados()).isZero();
        assertThat(palpite.getAcerto()).isNull();
    }

    @Test
    void avaliarRodada_quandoUsuarioNaoEncontradoNoRepositorio_lancaEntityNotFoundException() {
        Usuario usuario = usuario();
        Temporada temporada = temporada(1L);
        Partida f1 = finalizada(1L, temporada, 1, 2, 1);
        Palpite palpite = palpite(100L, usuario, f1, 2, 1, null, null);
        when(palpiteRepository.findByPartida_Temporada_IdAndPartida_Rodada(1L, 1)).thenReturn(List.of(palpite));
        when(usuarioRepository.findAllById(anyIterable())).thenReturn(List.of());

        assertThatThrownBy(() -> service.avaliarRodada(1L, 1))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Usuário não encontrado com id: 5");
    }

    @Test
    void avaliarRodada_quandoNaoHaPalpites_retornaZerosSemSalvarPalpites() {
        when(palpiteRepository.findByPartida_Temporada_IdAndPartida_Rodada(1L, 1)).thenReturn(List.of());

        PalpiteService.AvaliacaoRodada result = service.avaliarRodada(1L, 1);

        assertThat(result.palpitesAvaliados()).isZero();
        assertThat(result.pontosDistribuidos()).isZero();
        verify(palpiteRepository, never()).saveAll(anyIterable());
    }

    // ---------- helpers ----------

    private void autenticar(String email) {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(email, null, List.of()));
    }

    private static Usuario usuario() {
        return Usuario.builder().id(5L).nome("Ana").email(EMAIL).senha("senha").pontos(0).build();
    }

    private static Temporada temporada(Long id) {
        return Temporada.builder().id(id).nome("2024").build();
    }

    private static Partida partida(Long id, Temporada temporada, Integer rodada, StatusPartida status, LocalDateTime limite) {
        return Partida.builder()
                .id(id)
                .temporada(temporada)
                .rodada(rodada)
                .status(status)
                .dataLimitePalpite(limite)
                .timeMandante(Time.builder().id(id * 10).nome("Mandante " + id).build())
                .timeVisitante(Time.builder().id(id * 10 + 1).nome("Visitante " + id).build())
                .build();
    }

    private static Partida partidaAgendada(Long id, Temporada temporada, Integer rodada) {
        return partida(id, temporada, rodada, StatusPartida.AGENDADA, LocalDateTime.now().plusHours(1));
    }

    private static Partida finalizada(Long id, Temporada temporada, Integer rodada, Integer golsMandante, Integer golsVisitante) {
        Partida partida = partida(id, temporada, rodada, StatusPartida.FINALIZADA, LocalDateTime.now().plusHours(1));
        partida.setGolsMandante(golsMandante);
        partida.setGolsVisitante(golsVisitante);
        return partida;
    }

    private static Palpite palpite(Long id, Usuario usuario, Partida partida, Integer golsMandante, Integer golsVisitante,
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

    private static PalpiteRequestDto requestDto(Long partidaId, Integer golsMandante, Integer golsVisitante) {
        return PalpiteRequestDto.builder()
                .partidaId(partidaId)
                .golsMandante(golsMandante)
                .golsVisitante(golsVisitante)
                .build();
    }
}
