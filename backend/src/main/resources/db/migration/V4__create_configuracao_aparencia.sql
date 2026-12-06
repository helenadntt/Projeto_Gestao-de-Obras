-- =============================================================
-- Flyway Migration: V4__create_configuracao_aparencia.sql
-- Projeto  : Gestão de Obras API
-- Descrição: Identidade visual da empresa (white-label): nome,
--            cor primária, tema padrão e logo. Registro único (id = 1).
-- =============================================================

CREATE TABLE configuracao_aparencia (
    id                BIGINT                   PRIMARY KEY,
    nome_empresa      VARCHAR(120)             NOT NULL DEFAULT 'Gestão de Obras',
    cor_primaria      VARCHAR(7)               NOT NULL DEFAULT '#EA580C',
    tema_padrao       VARCHAR(10)              NOT NULL DEFAULT 'SISTEMA',
    logo_storage_key  VARCHAR(500),
    logo_mime_type    VARCHAR(100),
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_aparencia_singleton CHECK (id = 1),
    CONSTRAINT chk_aparencia_tema CHECK (tema_padrao IN ('CLARO', 'ESCURO', 'SISTEMA'))
);

INSERT INTO configuracao_aparencia (id) VALUES (1);
