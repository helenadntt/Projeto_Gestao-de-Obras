package br.com.gestaoobras.api.domain.entity;

import br.com.gestaoobras.api.domain.enums.StatusAcaoChat;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/**
 * Alteração proposta pelo assistente. Só é executada quando o próprio usuário confirma;
 * os argumentos já validados ficam congelados aqui (a IA não pode alterá-los depois do resumo exibido).
 */
@Entity
@Table(name = "chat_acoes")
@Getter
@Setter
@NoArgsConstructor
public class ChatAcao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversa_id", nullable = false)
    private ChatConversa conversa;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "ferramenta", nullable = false, length = 60)
    private String ferramenta;

    @Column(name = "titulo", nullable = false, length = 120)
    private String titulo;

    @Column(name = "resumo", nullable = false)
    private String resumo;

    @Column(name = "argumentos_json", nullable = false)
    private String argumentosJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusAcaoChat status = StatusAcaoChat.PENDENTE;

    @Column(name = "resultado")
    private String resultado;

    @Column(name = "erro")
    private String erro;

    @Column(name = "expira_em", nullable = false)
    private OffsetDateTime expiraEm;

    @Column(name = "executada_em")
    private OffsetDateTime executadaEm;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = OffsetDateTime.now(ZoneOffset.UTC);
    }
}
