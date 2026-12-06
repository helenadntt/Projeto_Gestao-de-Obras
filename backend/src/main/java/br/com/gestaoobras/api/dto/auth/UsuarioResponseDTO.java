package br.com.gestaoobras.api.dto.auth;

import br.com.gestaoobras.api.domain.entity.Usuario;
import br.com.gestaoobras.api.domain.enums.PerfilUsuario;

import java.time.OffsetDateTime;

public record UsuarioResponseDTO(
        Long id,
        String nome,
        String email,
        PerfilUsuario perfil,
        boolean ativo,
        OffsetDateTime ultimoLoginEm
) {
    public static UsuarioResponseDTO de(Usuario u) {
        return new UsuarioResponseDTO(u.getId(), u.getNome(), u.getEmail(), u.getPerfil(), u.isAtivo(), u.getUltimoLoginEm());
    }
}
