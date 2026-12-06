-- =============================================================
-- Flyway Migration: V5__create_usuarios.sql
-- Projeto  : Gestão de Obras API
-- Descrição: Usuários da empresa e perfis de acesso (ADMIN / USUARIO).
--            Senhas armazenadas apenas como hash BCrypt.
-- =============================================================

CREATE TABLE usuarios (
    id                        BIGSERIAL                PRIMARY KEY,
    nome                      VARCHAR(120)             NOT NULL,
    email                     VARCHAR(160)             NOT NULL,
    senha_hash                VARCHAR(100)             NOT NULL,
    perfil                    VARCHAR(20)              NOT NULL DEFAULT 'USUARIO',
    ativo                     BOOLEAN                  NOT NULL DEFAULT TRUE,
    credenciais_alteradas_em  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ultimo_login_em           TIMESTAMP WITH TIME ZONE,
    created_at                TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_usuarios_email UNIQUE (email),
    CONSTRAINT chk_usuarios_perfil CHECK (perfil IN ('ADMIN', 'USUARIO'))
);
