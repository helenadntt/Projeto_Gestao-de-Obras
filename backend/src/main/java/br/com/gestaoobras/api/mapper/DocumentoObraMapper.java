package br.com.gestaoobras.api.mapper;

import br.com.gestaoobras.api.domain.entity.DocumentoObra;
import br.com.gestaoobras.api.dto.documento.DocumentoObraResponseDTO;
import org.springframework.stereotype.Component;

@Component
public class DocumentoObraMapper {

    public DocumentoObraResponseDTO toResponse(DocumentoObra entity) {
        return new DocumentoObraResponseDTO(
                entity.getId(),
                entity.getObra().getId(),
                entity.getObra().getNome(),
                entity.getLancamento() != null ? entity.getLancamento().getId() : null,
                entity.getTipoDocumento(),
                entity.getNomeOriginal(),
                entity.getMimeType(),
                entity.getTamanhoBytes(),
                entity.getNumeroDocumento(),
                entity.getChaveAcessoNfe(),
                entity.getFornecedorNome(),
                entity.getFornecedorCnpj(),
                entity.getValorExtraido(),
                entity.getDataEmissao(),
                entity.getMetadadosJson(),
                entity.getStatusProcessamento(),
                entity.getVisivelCliente(),
                "/api/documentos/" + entity.getId() + "/export?formato=ORIGINAL",
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
