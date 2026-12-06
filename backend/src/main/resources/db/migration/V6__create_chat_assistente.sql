-- =============================================================
-- Flyway Migration: V6__create_chat_assistente.sql
-- Projeto  : Gestão de Obras API
-- Descrição: Histórico do assistente virtual e ações propostas pela IA
--            que aguardam confirmação explícita do usuário.
-- =============================================================

CREATE TABLE chat_conversas (
    id          BIGSERIAL                PRIMARY KEY,
    usuario_id  BIGINT                   NOT NULL,
    titulo      VARCHAR(120)             NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_chat_conversas_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE
);

CREATE INDEX idx_chat_conversas_usuario ON chat_conversas (usuario_id, updated_at DESC);

CREATE TABLE chat_mensagens (
    id               BIGSERIAL                PRIMARY KEY,
    conversa_id      BIGINT                   NOT NULL,
    papel            VARCHAR(20)              NOT NULL,
    conteudo         TEXT                     NOT NULL,
    metadados_json   TEXT,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_chat_mensagens_conversa
        FOREIGN KEY (conversa_id) REFERENCES chat_conversas (id) ON DELETE CASCADE,
    CONSTRAINT chk_chat_mensagens_papel CHECK (papel IN ('USUARIO', 'ASSISTENTE'))
);

CREATE INDEX idx_chat_mensagens_conversa ON chat_mensagens (conversa_id, id);

CREATE TABLE chat_acoes (
    id               BIGSERIAL                PRIMARY KEY,
    conversa_id      BIGINT                   NOT NULL,
    usuario_id       BIGINT                   NOT NULL,
    ferramenta       VARCHAR(60)              NOT NULL,
    titulo           VARCHAR(120)             NOT NULL,
    resumo           TEXT                     NOT NULL,
    argumentos_json  TEXT                     NOT NULL,
    status           VARCHAR(20)              NOT NULL DEFAULT 'PENDENTE',
    resultado        TEXT,
    erro             TEXT,
    expira_em        TIMESTAMP WITH TIME ZONE NOT NULL,
    executada_em     TIMESTAMP WITH TIME ZONE,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_chat_acoes_conversa
        FOREIGN KEY (conversa_id) REFERENCES chat_conversas (id) ON DELETE CASCADE,
    CONSTRAINT fk_chat_acoes_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
    CONSTRAINT chk_chat_acoes_status CHECK (
        status IN ('PENDENTE', 'EXECUTANDO', 'EXECUTADA', 'CANCELADA', 'FALHOU', 'EXPIRADA')
    )
);

CREATE INDEX idx_chat_acoes_conversa ON chat_acoes (conversa_id);
CREATE INDEX idx_chat_acoes_usuario_status ON chat_acoes (usuario_id, status);
