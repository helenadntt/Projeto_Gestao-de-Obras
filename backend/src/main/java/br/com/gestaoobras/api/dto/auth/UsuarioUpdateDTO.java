package br.com.gestaoobras.api.dto.auth;

import br.com.gestaoobras.api.domain.enums.PerfilUsuario;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Atualização feita pelo ADMIN. {@code novaSenha} é opcional (redefinição de senha). */
public record UsuarioUpdateDTO(
        @NotBlank(message = "O nome é obrigatório.")
        @Size(max = 120)
        String nome,

        @NotNull(message = "O perfil é obrigatório.")
        PerfilUsuario perfil,

        @NotNull(message = "Informe se o usuário está ativo.")
        Boolean ativo,

        @Size(min = 8, max = 128, message = "A senha deve ter entre 8 e 128 caracteres.")
        String novaSenha
) {}
