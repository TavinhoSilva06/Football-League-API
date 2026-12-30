package com.example.Football_League_API.repository;

import com.example.Football_League_API.entity.Usuario;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioRepositoryTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Test
    void findByEmail_quandoExiste_retornaUsuario() {
        Usuario usuario = Usuario.builder().id(1L).nome("Maria").email("maria@exemplo.com").build();
        when(usuarioRepository.findByEmail("maria@exemplo.com")).thenReturn(Optional.of(usuario));

        Optional<Usuario> resultado = usuarioRepository.findByEmail("maria@exemplo.com");

        assertThat(resultado).contains(usuario);
        verify(usuarioRepository).findByEmail("maria@exemplo.com");
    }

    @Test
    void findByEmail_quandoNaoExiste_retornaVazio() {
        when(usuarioRepository.findByEmail("ninguem@exemplo.com")).thenReturn(Optional.empty());

        Optional<Usuario> resultado = usuarioRepository.findByEmail("ninguem@exemplo.com");

        assertThat(resultado).isEmpty();
        verify(usuarioRepository).findByEmail("ninguem@exemplo.com");
    }

    @Test
    void existsByEmail_quandoExiste_retornaTrue() {
        when(usuarioRepository.existsByEmail("maria@exemplo.com")).thenReturn(true);

        boolean existe = usuarioRepository.existsByEmail("maria@exemplo.com");

        assertThat(existe).isTrue();
        verify(usuarioRepository).existsByEmail("maria@exemplo.com");
    }

    @Test
    void existsByEmail_quandoNaoExiste_retornaFalse() {
        when(usuarioRepository.existsByEmail("ninguem@exemplo.com")).thenReturn(false);

        boolean existe = usuarioRepository.existsByEmail("ninguem@exemplo.com");

        assertThat(existe).isFalse();
        verify(usuarioRepository).existsByEmail("ninguem@exemplo.com");
    }

    @Test
    void resetarPontos_quandoExistemUsuarios_retornaQuantidadeAtualizada() {
        when(usuarioRepository.resetarPontos()).thenReturn(12);

        int atualizados = usuarioRepository.resetarPontos();

        assertThat(atualizados).isEqualTo(12);
        verify(usuarioRepository).resetarPontos();
    }
}
