package br.com.gestaoobras.api.repository;

import br.com.gestaoobras.api.domain.entity.ChatMensagem;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ChatMensagemRepository extends JpaRepository<ChatMensagem, Long> {

    /** Mensagens mais recentes primeiro (o chamador inverte para ordem cronológica). */
    @Query("SELECT m FROM ChatMensagem m WHERE m.conversa.id = :conversaId ORDER BY m.id DESC")
    List<ChatMensagem> findRecentes(@Param("conversaId") Long conversaId, Pageable pageable);
}
