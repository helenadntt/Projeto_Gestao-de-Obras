-- =============================================================
-- Flyway Migration: V3__create_documentos_obra.sql
-- Projeto  : Gestão de Obras API
-- Descrição: Armazenamento de notas fiscais e documentos extras
--            vinculados às obras e lançamentos financeiros.
-- =============================================================

CREATE TABLE documentos_obra (
    id                    BIGSERIAL                PRIMARY KEY,
    obra_id               BIGINT                   NOT NULL,
    lancamento_id         BIGINT,
    tipo_documento        VARCHAR(30)              NOT NULL DEFAULT 'NOTA_FISCAL',
    nome_original         VARCHAR(255)             NOT NULL,
    mime_type             VARCHAR(100)             NOT NULL,
    tamanho_bytes         BIGINT                   NOT NULL,
    storage_key           VARCHAR(500)             NOT NULL UNIQUE,
    numero_documento      VARCHAR(100),
    chave_acesso_nfe      VARCHAR(60),
    fornecedor_nome       VARCHAR(200),
    fornecedor_cnpj       VARCHAR(20),
    valor_extraido        NUMERIC(15, 2),
    data_emissao          DATE,
    metadados_json        TEXT,
    status_processamento  VARCHAR(30)              NOT NULL DEFAULT 'PROCESSADO',
    visivel_cliente       BOOLEAN                  NOT NULL DEFAULT FALSE,
    created_at            TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_documentos_obra
        FOREIGN KEY (obra_id)
        REFERENCES obras (id)
        ON DELETE CASCADE,

    CONSTRAINT fk_documentos_lancamento
        FOREIGN KEY (lancamento_id)
        REFERENCES lancamentos_financeiros (id)
        ON DELETE SET NULL,

    CONSTRAINT chk_documentos_tipo CHECK (
        tipo_documento IN (
            'NOTA_FISCAL', 'CONTRATO', 'ORCAMENTO', 'BOLETO',
            'ALVARA', 'ART_RRT', 'RECIBO', 'OUTROS'
        )
    ),
    CONSTRAINT chk_documentos_status CHECK (
        status_processamento IN ('PROCESSADO', 'REVISAO_PENDENTE', 'ERRO')
    ),
    CONSTRAINT chk_documentos_tamanho CHECK (tamanho_bytes >= 0)
);

CREATE INDEX idx_documentos_obra_id ON documentos_obra (obra_id);
CREATE INDEX idx_documentos_lancamento_id ON documentos_obra (lancamento_id);
CREATE INDEX idx_documentos_tipo ON documentos_obra (tipo_documento);
CREATE INDEX idx_documentos_chave_nfe ON documentos_obra (chave_acesso_nfe);
