package br.com.gestaoobras.api.domain.entity;

import br.com.gestaoobras.api.domain.enums.PerfilUsuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "usuarios")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome", nullable = false, length = 120)
    private String nome;

    @Column(name = "email", nullable = false, length = 160, unique = true)
    private String email;

    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "perfil", nullable = false, length = 20)
    @Builder.Default
    private PerfilUsuario perfil = PerfilUsuario.USUARIO;

    @Column(name = "ativo", nullable = false)
    @Builder.Default
    private boolean ativo = true;

    /** Tokens emitidos antes desta data são rejeitados (troca de senha, perfil ou desativação). */
    @Column(name = "credenciais_alteradas_em", nullable = false)
    private OffsetDateTime credenciaisAlteradasEm;

    @Column(name = "ultimo_login_em")
    private OffsetDateTime ultimoLoginEm;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public boolean isAdmin() {
        return perfil == PerfilUsuario.ADMIN;
    }

    public void invalidarSessoes() {
        // Precisão de segundos: o "iat" do JWT também é em segundos.
        credenciaisAlteradasEm = OffsetDateTime.now(ZoneOffset.UTC).withNano(0);
    }

    @PrePersist
    void onCreate() {
        OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
        createdAt = agora;
        updatedAt = agora;
        if (credenciaisAlteradasEm == null) {
            credenciaisAlteradasEm = agora.withNano(0);
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }
}
