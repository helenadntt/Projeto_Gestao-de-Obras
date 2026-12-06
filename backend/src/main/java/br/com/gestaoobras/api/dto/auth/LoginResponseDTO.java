package br.com.gestaoobras.api.dto.auth;

import java.time.Instant;

public record LoginResponseDTO(
        String token,
        Instant expiraEm,
        UsuarioResponseDTO usuario
) {}
