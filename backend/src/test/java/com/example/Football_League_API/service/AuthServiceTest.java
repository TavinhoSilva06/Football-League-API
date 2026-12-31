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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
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

    @InjectMocks
    private AuthService authService;

    @AfterEach
    void limparContextoDeSeguranca() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void registrar_quandoEmailNovo_salvaUsuarioComSenhaCodificadaEPontosZero() {
        RegistroRequestDto dto = RegistroRequestDto.builder()
                .nome("Ana").email("ana@email.com").senha("123456").build();
        Usuario salvo = usuario(1L, "ana@email.com");
        when(usuarioRepository.existsByEmail("ana@email.com")).thenReturn(false);
        when(passwordEncoder.encode("123456")).thenReturn("hash-bcrypt");
        when(usuarioRepository.save(any(Usuario.class))).thenReturn(salvo);
        when(jwtService.gerarToken(salvo)).thenReturn("token-jwt");
        when(mapper.toResponseDto(salvo)).thenReturn(UsuarioResponseDto.builder().id(1L).build());

        authService.registrar(dto);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertThat(captor.getValue().getSenha()).isEqualTo("hash-bcrypt");
        assertThat(captor.getValue().getRole()).isEqualTo(Role.USER);
        assertThat(captor.getValue().getPontos()).isZero();
    }

    @Test
    void registrar_quandoEmailNovo_retornaTokenBearerEUsuarioMapeado() {
        RegistroRequestDto dto = RegistroRequestDto.builder()
                .nome("Ana").email("ana@email.com").senha("123456").build();
        Usuario salvo = usuario(1L, "ana@email.com");
        UsuarioResponseDto usuarioDto = UsuarioResponseDto.builder().id(1L).email("ana@email.com").build();
        when(usuarioRepository.existsByEmail("ana@email.com")).thenReturn(false);
        when(passwordEncoder.encode("123456")).thenReturn("hash-bcrypt");
        when(usuarioRepository.save(any(Usuario.class))).thenReturn(salvo);
        when(jwtService.gerarToken(salvo)).thenReturn("token-jwt");
        when(mapper.toResponseDto(salvo)).thenReturn(usuarioDto);

        AuthResponseDto resposta = authService.registrar(dto);

        assertThat(resposta.getToken()).isEqualTo("token-jwt");
        assertThat(resposta.getTipo()).isEqualTo("Bearer");
        assertThat(resposta.getUsuario()).isSameAs(usuarioDto);
    }

    @Test
    void registrar_quandoEmailJaCadastrado_lancaDataIntegrityViolationSemSalvar() {
        RegistroRequestDto dto = RegistroRequestDto.builder()
                .nome("Ana").email("ana@email.com").senha("123456").build();
        when(usuarioRepository.existsByEmail("ana@email.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.registrar(dto))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessage("E-mail já cadastrado");
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void login_quandoCredenciaisValidas_retornaTokenBearer() {
        LoginRequestDto dto = LoginRequestDto.builder().email("ana@email.com").senha("123456").build();
        Usuario existente = usuario(1L, "ana@email.com");
        when(usuarioRepository.findByEmail("ana@email.com")).thenReturn(Optional.of(existente));
        when(passwordEncoder.matches("123456", existente.getSenha())).thenReturn(true);
        when(jwtService.gerarToken(existente)).thenReturn("token-jwt");
        when(mapper.toResponseDto(existente)).thenReturn(UsuarioResponseDto.builder().id(1L).build());

        AuthResponseDto resposta = authService.login(dto);

        assertThat(resposta.getToken()).isEqualTo("token-jwt");
        assertThat(resposta.getTipo()).isEqualTo("Bearer");
    }

    @Test
    void login_quandoEmailNaoCadastrado_lancaBadCredentials() {
        LoginRequestDto dto = LoginRequestDto.builder().email("ninguem@email.com").senha("123456").build();
        when(usuarioRepository.findByEmail("ninguem@email.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(dto))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Credenciais inválidas");
        verify(jwtService, never()).gerarToken(any(Usuario.class));
    }

    @Test
    void login_quandoSenhaIncorreta_lancaBadCredentialsSemGerarToken() {
        LoginRequestDto dto = LoginRequestDto.builder().email("ana@email.com").senha("errada").build();
        Usuario existente = usuario(1L, "ana@email.com");
        when(usuarioRepository.findByEmail("ana@email.com")).thenReturn(Optional.of(existente));
        when(passwordEncoder.matches("errada", existente.getSenha())).thenReturn(false);

        assertThatThrownBy(() -> authService.login(dto))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Credenciais inválidas");
        verify(jwtService, never()).gerarToken(any(Usuario.class));
    }

    @Test
    void me_quandoUsuarioAutenticado_retornaDtoDoUsuario() {
        Usuario existente = usuario(1L, "ana@email.com");
        UsuarioResponseDto esperado = UsuarioResponseDto.builder().id(1L).email("ana@email.com").build();
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("ana@email.com", null));
        when(usuarioRepository.findByEmail("ana@email.com")).thenReturn(Optional.of(existente));
        when(mapper.toResponseDto(existente)).thenReturn(esperado);

        UsuarioResponseDto resultado = authService.me();

        assertThat(resultado).isSameAs(esperado);
    }

    @Test
    void usuarioAutenticado_quandoSemAutenticacao_lancaIllegalArgumentException() {
        SecurityContextHolder.clearContext();

        assertThatThrownBy(() -> authService.usuarioAutenticado())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Usuário não autenticado");
        verify(usuarioRepository, never()).findByEmail(anyString());
    }

    @Test
    void usuarioAutenticado_quandoUsuarioDoTokenNaoExiste_lancaEntityNotFoundException() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("fantasma@email.com", null));
        when(usuarioRepository.findByEmail("fantasma@email.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.usuarioAutenticado())
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Usuário não encontrado: fantasma@email.com");
    }

    private static Usuario usuario(Long id, String email) {
        return Usuario.builder()
                .id(id)
                .nome("Ana")
                .email(email)
                .senha("hash-bcrypt")
                .role(Role.USER)
                .pontos(0)
                .build();
    }
}
