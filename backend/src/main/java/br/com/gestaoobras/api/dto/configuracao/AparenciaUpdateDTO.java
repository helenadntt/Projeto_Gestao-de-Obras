package br.com.gestaoobras.api.dto.configuracao;

import br.com.gestaoobras.api.domain.enums.TemaPadrao;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AparenciaUpdateDTO(
        @NotBlank(message = "O nome da empresa é obrigatório.")
        @Size(max = 120, message = "O nome da empresa deve ter no máximo 120 caracteres.")
        String nomeEmpresa,

        @NotBlank(message = "A cor primária é obrigatória.")
        @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "A cor primária deve estar no formato hexadecimal #RRGGBB.")
        String corPrimaria,

        @NotNull(message = "O tema padrão é obrigatório.")
        TemaPadrao temaPadrao
) {}
