package br.com.gestaoobras.api.security;

import br.com.gestaoobras.api.domain.entity.Usuario;
import br.com.gestaoobras.api.domain.enums.PerfilUsuario;

/** Principal da requisição autenticada. Não carrega dados sensíveis (sem hash de senha). */
public record UsuarioAutenticado(Long id, String nome, String email, PerfilUsuario perfil) {

    public static UsuarioAutenticado de(Usuario u) {
        return new UsuarioAutenticado(u.getId(), u.getNome(), u.getEmail(), u.getPerfil());
    }

    public boolean isAdmin() {
        return perfil == PerfilUsuario.ADMIN;
    }
}
