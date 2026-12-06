package br.com.gestaoobras.api.dto.configuracao;

import br.com.gestaoobras.api.domain.enums.TemaPadrao;

/**
 * @param logoVersao muda a cada alteração; o frontend usa como cache-buster na URL do logo.
 */
public record AparenciaResponseDTO(
        String nomeEmpresa,
        String corPrimaria,
        TemaPadrao temaPadrao,
        boolean possuiLogo,
        long logoVersao
) {}
