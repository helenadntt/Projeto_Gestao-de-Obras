package br.com.gestaoobras.api.dto.documento;

import br.com.gestaoobras.api.domain.enums.StatusProcessamentoDocumento;
import br.com.gestaoobras.api.domain.enums.TipoDocumento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record DocumentoObraResponseDTO(
        Long id,
        Long obraId,
        String obraNome,
        Long lancamentoId,
        TipoDocumento tipoDocumento,
        String nomeOriginal,
        String mimeType,
        Long tamanhoBytes,
        String numeroDocumento,
        String chaveAcessoNfe,
        String fornecedorNome,
        String fornecedorCnpj,
        BigDecimal valorExtraido,
        LocalDate dataEmissao,
        String metadadosJson,
        StatusProcessamentoDocumento statusProcessamento,
        Boolean visivelCliente,
        String downloadUrl,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {}
