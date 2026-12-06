package br.com.gestaoobras.api.domain.entity;

import br.com.gestaoobras.api.domain.enums.StatusProcessamentoDocumento;
import br.com.gestaoobras.api.domain.enums.TipoDocumento;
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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "documentos_obra")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentoObra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "obra_id", nullable = false)
    private Obra obra;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lancamento_id")
    private LancamentoFinanceiro lancamento;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_documento", nullable = false, length = 30)
    @Builder.Default
    private TipoDocumento tipoDocumento = TipoDocumento.NOTA_FISCAL;

    @Column(name = "nome_original", nullable = false, length = 255)
    private String nomeOriginal;

    @Column(name = "mime_type", nullable = false, length = 100)
    private String mimeType;

    @Column(name = "tamanho_bytes", nullable = false)
    private Long tamanhoBytes;

    @Column(name = "storage_key", nullable = false, unique = true, length = 500)
    private String storageKey;

    @Column(name = "numero_documento", length = 100)
    private String numeroDocumento;

    @Column(name = "chave_acesso_nfe", length = 60)
    private String chaveAcessoNfe;

    @Column(name = "fornecedor_nome", length = 200)
    private String fornecedorNome;

    @Column(name = "fornecedor_cnpj", length = 20)
    private String fornecedorCnpj;

    @Column(name = "valor_extraido", precision = 15, scale = 2)
    private BigDecimal valorExtraido;

    @Column(name = "data_emissao")
    private LocalDate dataEmissao;

    @Column(name = "metadados_json")
    private String metadadosJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_processamento", nullable = false, length = 30)
    @Builder.Default
    private StatusProcessamentoDocumento statusProcessamento = StatusProcessamentoDocumento.PROCESSADO;

    @Column(name = "visivel_cliente", nullable = false)
    @Builder.Default
    private Boolean visivelCliente = Boolean.FALSE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        this.updatedAt = now;
        if (this.tipoDocumento == null) {
            this.tipoDocumento = TipoDocumento.NOTA_FISCAL;
        }
        if (this.statusProcessamento == null) {
            this.statusProcessamento = StatusProcessamentoDocumento.PROCESSADO;
        }
        if (this.visivelCliente == null) {
            this.visivelCliente = Boolean.FALSE;
        }
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }
}
