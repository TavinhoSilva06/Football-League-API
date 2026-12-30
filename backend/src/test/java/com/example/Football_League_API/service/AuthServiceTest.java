package com.example.Football_League_API.service;

import com.example.Football_League_API.dto.request.LoginRequestDto;
import com.example.Football_League_API.dto.request.RegistroRequestDto;
import com.example.Football_League_API.dto.response.AuthResponseDto;
import com.example.Football_League_API.dto.response.UsuarioResponseDto;
import com.example.Football_League_API.entity.Usuario;
import com.example.Football_League_API.enu.Role;
import com.example.Football_League_API.exception.EntityNotFoundException;
import com.example.Football_League_API.mapper.UsuarioMapper;
import com.example.Football_League_API.repository.UsuarioRepository;
import com.example.Football_League_API.security.JwtService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private UsuarioMapper mapper;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private AuthService authService;

    @AfterEach
    void limparContextoDeSeguranca() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void registrar_quandoEmailJaCadastrado_lancaDataIntegrityViolationSemSalvar() {
        RegistroRequestDto dto = RegistroRequestDto.builder()
                .nome("Ana").email("ana@teste.com").senha("senha123").build();
        when(usuarioRepository.existsByEmail("ana@teste.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.registrar(dto))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessage("E-mail já cadastrado");

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void registrar_quandoEmailNovo_salvaUsuarioComSenhaCodificadaEPontosZero() {
        RegistroRequestDto dto = RegistroRequestDto.builder()
                .nome("Bruno").email("bruno@teste.com").senha("senha123").build();
        when(usuarioRepository.existsByEmail("bruno@teste.com")).thenReturn(false);
        when(passwordEncoder.encode("senha123")).thenReturn("hash-123");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        authService.registrar(dto);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario salvo = captor.getValue();
        assertThat(salvo.getNome()).isEqualTo("Bruno");
        assertThat(salvo.getEmail()).isEqualTo("bruno@teste.com");
        assertThat(salvo.getSenha()).isEqualTo("hash-123");
        assertThat(salvo.getRole()).isEqualTo(Role.USER);
        assertThat(salvo.getPontos()).isZero();
    }

    @Test
    void registrar_quandoEmailNovo_retornaTokenBearerEUsuarioMapeado() {
        RegistroRequestDto dto = RegistroRequestDto.builder()
                .nome("Carla").email("carla@teste.com").senha("senha123").build();
        UsuarioResponseDto usuarioDto = UsuarioResponseDto.builder().id(7L).email("carla@teste.com").build();
        when(usuarioRepository.existsByEmail("carla@teste.com")).thenReturn(false);
        when(passwordEncoder.encode("senha123")).thenReturn("hash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwtService.gerarToken(any(Usuario.class))).thenReturn("token-carla");
        when(mapper.toResponseDto(any(Usuario.class))).thenReturn(usuarioDto);

        AuthResponseDto resposta = authService.registrar(dto);

        assertThat(resposta.getToken()).isEqualTo("token-carla");
        assertThat(resposta.getTipo()).isEqualTo("Bearer");
        assertThat(resposta.getUsuario()).isSameAs(usuarioDto);
    }

    @Test
    void login_quandoCredenciaisValidas_retornaTokenBearer() {
        Usuario usuario = Usuario.builder().id(1L).email("ana@teste.com").senha("hash").build();
        UsuarioResponseDto usuarioDto = UsuarioResponseDto.builder().id(1L).email("ana@teste.com").build();
        LoginRequestDto dto = LoginRequestDto.builder().email("ana@teste.com").senha("senha123").build();
        when(usuarioRepository.findByEmail("ana@teste.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("senha123", "hash")).thenReturn(true);
        when(jwtService.gerarToken(usuario)).thenReturn("token-ana");
        when(mapper.toResponseDto(usuario)).thenReturn(usuarioDto);

        AuthResponseDto resposta = authService.login(dto);

        assertThat(resposta.getToken()).isEqualTo("token-ana");
        assertThat(resposta.getTipo()).isEqualTo("Bearer");
        assertThat(resposta.getUsuario()).isSameAs(usuarioDto);
    }

    @Test
    void login_quandoEmailNaoCadastrado_lancaBadCredentialsException() {
        LoginRequestDto dto = LoginRequestDto.builder().email("ninguem@teste.com").senha("senha123").build();
        when(usuarioRepository.findByEmail("ninguem@teste.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(dto))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Credenciais inválidas");
    }

    @Test
    void login_quandoSenhaIncorreta_lancaBadCredentialsSemGerarToken() {
        Usuario usuario = Usuario.builder().id(2L).email("bruno@teste.com").senha("hash").build();
        LoginRequestDto dto = LoginRequestDto.builder().email("bruno@teste.com").senha("errada").build();
        when(usuarioRepository.findByEmail("bruno@teste.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("errada", "hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(dto))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Credenciais inválidas");

        verify(jwtService, never()).gerarToken(any());
    }

    @Test
    void me_quandoUsuarioAutenticado_retornaDtoDoUsuario() {
        Usuario usuario = Usuario.builder().id(3L).email("carla@teste.com").build();
        UsuarioResponseDto usuarioDto = UsuarioResponseDto.builder().id(3L).email("carla@teste.com").build();
        when(authentication.getName()).thenReturn("carla@teste.com");
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(usuarioRepository.findByEmail("carla@teste.com")).thenReturn(Optional.of(usuario));
        when(mapper.toResponseDto(usuario)).thenReturn(usuarioDto);

        UsuarioResponseDto resultado = authService.me();

        assertThat(resultado).isSameAs(usuarioDto);
    }

    @Test
    void usuarioAutenticado_quandoUsuarioExiste_retornaUsuarioDoContexto() {
        Usuario usuario = Usuario.builder().id(4L).email("diego@teste.com").build();
        when(authentication.getName()).thenReturn("diego@teste.com");
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(usuarioRepository.findByEmail("diego@teste.com")).thenReturn(Optional.of(usuario));

        Usuario resultado = authService.usuarioAutenticado();

        assertThat(resultado).isSameAs(usuario);
    }

    @Test
    void usuarioAutenticado_quandoSemAutenticacao_lancaIllegalArgumentException() {
        assertThatThrownBy(() -> authService.usuarioAutenticado())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Usuário não autenticado");

        verify(usuarioRepository, never()).findByEmail(any());
    }

    @Test
    void usuarioAutenticado_quandoNomeDaAutenticacaoNulo_lancaIllegalArgumentException() {
        when(authentication.getName()).thenReturn(null);
        SecurityContextHolder.getContext().setAuthentication(authentication);

        assertThatThrownBy(() -> authService.usuarioAutenticado())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Usuário não autenticado");

        verify(usuarioRepository, never()).findByEmail(any());
    }

    @Test
    void usuarioAutenticado_quandoUsuarioDoTokenNaoExiste_lancaEntityNotFoundException() {
        when(authentication.getName()).thenReturn("fantasma@teste.com");
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(usuarioRepository.findByEmail("fantasma@teste.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.usuarioAutenticado())
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Usuário não encontrado: fantasma@teste.com");
    }
}
