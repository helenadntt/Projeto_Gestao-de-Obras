package br.com.gestaoobras.api.repository;

import br.com.gestaoobras.api.domain.entity.ChatConversa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ChatConversaRepository extends JpaRepository<ChatConversa, Long> {

    Optional<ChatConversa> findByIdAndUsuarioId(Long id, Long usuarioId);

    Optional<ChatConversa> findFirstByUsuarioIdOrderByUpdatedAtDesc(Long usuarioId);
}
