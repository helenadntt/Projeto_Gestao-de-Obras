package br.com.gestaoobras.api.domain.entity;

import br.com.gestaoobras.api.domain.enums.TemaPadrao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/** Identidade visual da empresa. Tabela com registro único (id = 1), criado pela migration V4. */
@Entity
@Table(name = "configuracao_aparencia")
@Getter
@Setter
@NoArgsConstructor
public class ConfiguracaoAparencia {

    public static final long ID_UNICO = 1L;

    @Id
    private Long id;

    @Column(name = "nome_empresa", nullable = false, length = 120)
    private String nomeEmpresa;

    @Column(name = "cor_primaria", nullable = false, length = 7)
    private String corPrimaria;

    @Enumerated(EnumType.STRING)
    @Column(name = "tema_padrao", nullable = false, length = 10)
    private TemaPadrao temaPadrao;

    @Column(name = "logo_storage_key", length = 500)
    private String logoStorageKey;

    @Column(name = "logo_mime_type", length = 100)
    private String logoMimeType;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }
}
