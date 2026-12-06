package br.com.gestaoobras.api.repository;

import br.com.gestaoobras.api.domain.entity.DocumentoObra;
import br.com.gestaoobras.api.domain.enums.TipoDocumento;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentoObraRepository extends JpaRepository<DocumentoObra, Long> {

    @EntityGraph(attributePaths = {"obra", "lancamento"})
    List<DocumentoObra> findAllByObraIdOrderByCreatedAtDesc(Long obraId);

    @EntityGraph(attributePaths = {"obra", "lancamento"})
    List<DocumentoObra> findAllByObraIdAndTipoDocumentoOrderByCreatedAtDesc(Long obraId, TipoDocumento tipoDocumento);

    @EntityGraph(attributePaths = {"obra", "lancamento"})
    Optional<DocumentoObra> findWithDetailsById(Long id);

    boolean existsByObraIdAndChaveAcessoNfe(Long obraId, String chaveAcessoNfe);
}
