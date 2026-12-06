package br.com.gestaoobras.api.repository;

import br.com.gestaoobras.api.domain.entity.ChatAcao;
import br.com.gestaoobras.api.domain.enums.StatusAcaoChat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ChatAcaoRepository extends JpaRepository<ChatAcao, Long> {

    Optional<ChatAcao> findByIdAndUsuarioId(Long id, Long usuarioId);

    List<ChatAcao> findByIdIn(Collection<Long> ids);

    /**
     * Transição atômica de status: devolve 1 apenas para a primeira requisição concorrente,
     * o que impede executar a mesma ação duas vezes (duplo clique, retry de rede).
     */
    @Modifying(clearAutomatically = true)
    @Query("UPDATE ChatAcao a SET a.status = :novo WHERE a.id = :id AND a.usuarioId = :usuarioId AND a.status = :esperado")
    int transicionar(@Param("id") Long id,
                     @Param("usuarioId") Long usuarioId,
                     @Param("esperado") StatusAcaoChat esperado,
                     @Param("novo") StatusAcaoChat novo);
}
