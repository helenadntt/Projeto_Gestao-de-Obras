# 🗄️ Modelagem de Dados (DER) & Migrations Flyway

Este documento descreve o modelo relacional do banco de dados **PostgreSQL** do sistema **Gestão de Obras** e as migrations versionadas via **Flyway**.

---

## 1. Diagrama de Entidade-Relacionamento (DER)

```mermaid
erDiagram
    OBRAS ||--o{ LANCAMENTOS_FINANCEIROS : "possui (ON DELETE RESTRICT)"
    CENTROS_CUSTO ||--o{ LANCAMENTOS_FINANCEIROS : "classifica (ON DELETE RESTRICT)"
    OBRAS ||--o{ DOCUMENTOS_OBRA : "armazena (ON DELETE CASCADE)"
    LANCAMENTOS_FINANCEIROS |o--o{ DOCUMENTOS_OBRA : "comprova (ON DELETE SET NULL)"
    USUARIOS ||--o{ CHAT_CONVERSAS : "conversa (ON DELETE CASCADE)"
    CHAT_CONVERSAS ||--o{ CHAT_MENSAGENS : "contém (ON DELETE CASCADE)"
    CHAT_CONVERSAS ||--o{ CHAT_ACOES : "propõe (ON DELETE CASCADE)"
    USUARIOS ||--o{ CHAT_ACOES : "confirma (ON DELETE CASCADE)"

    USUARIOS {
        BIGSERIAL id PK
        VARCHAR(120) nome "NOT NULL"
        VARCHAR(160) email "NOT NULL UNIQUE"
        VARCHAR(100) senha_hash "BCrypt"
        VARCHAR(20) perfil "ADMIN | USUARIO"
        BOOLEAN ativo "NOT NULL DEFAULT TRUE"
        TIMESTAMPTZ credenciais_alteradas_em "tokens anteriores são rejeitados"
        TIMESTAMPTZ ultimo_login_em
    }

    CONFIGURACAO_APARENCIA {
        BIGINT id PK "CHECK id = 1 (registro único)"
        VARCHAR(120) nome_empresa
        VARCHAR(7) cor_primaria "#RRGGBB"
        VARCHAR(10) tema_padrao "CLARO | ESCURO | SISTEMA"
        VARCHAR(500) logo_storage_key
        VARCHAR(100) logo_mime_type
    }

    CHAT_CONVERSAS {
        BIGSERIAL id PK
        BIGINT usuario_id FK
        VARCHAR(120) titulo
        TIMESTAMPTZ updated_at "índice (usuario_id, updated_at)"
    }

    CHAT_MENSAGENS {
        BIGSERIAL id PK
        BIGINT conversa_id FK
        VARCHAR(20) papel "USUARIO | ASSISTENTE"
        TEXT conteudo
        TEXT metadados_json "ações, navegação, fontes, ferramentas"
    }

    CHAT_ACOES {
        BIGSERIAL id PK
        BIGINT conversa_id FK
        BIGINT usuario_id FK
        VARCHAR(60) ferramenta
        TEXT resumo "gerado pelo servidor"
        TEXT argumentos_json "congelados na proposta"
        VARCHAR(20) status "PENDENTE | EXECUTANDO | EXECUTADA | CANCELADA | FALHOU | EXPIRADA"
        TIMESTAMPTZ expira_em "15 minutos"
    }

    OBRAS {
        BIGSERIAL id PK
        VARCHAR(150) nome "NOT NULL"
        TEXT descricao
        VARCHAR(150) cliente
        VARCHAR(255) endereco "NOT NULL"
        VARCHAR(100) responsavel "NOT NULL"
        NUMERIC(15_2) orcamento_previsto "NOT NULL DEFAULT 0.00"
        DATE data_inicio "NOT NULL"
        DATE previsao_fim "NOT NULL"
        DATE data_conclusao
        VARCHAR(30) status "NOT NULL DEFAULT PLANEJAMENTO"
        INTEGER progresso_percentual "NOT NULL DEFAULT 0 (0..100)"
        TIMESTAMPTZ created_at "NOT NULL"
        TIMESTAMPTZ updated_at "NOT NULL"
    }

    CENTROS_CUSTO {
        BIGSERIAL id PK
        VARCHAR(100) nome "NOT NULL UNIQUE"
        VARCHAR(255) descricao
        BOOLEAN ativo "NOT NULL DEFAULT TRUE"
        TIMESTAMPTZ created_at "NOT NULL"
    }

    LANCAMENTOS_FINANCEIROS {
        BIGSERIAL id PK
        BIGINT obra_id FK "NOT NULL"
        BIGINT centro_custo_id FK "NULLABLE"
        VARCHAR(200) descricao "NOT NULL"
        VARCHAR(10) tipo "RECEITA | DESPESA"
        NUMERIC(15_2) valor "NOT NULL (> 0)"
        DATE data_competencia "NOT NULL"
        DATE data_pagamento
        VARCHAR(20) status_pagamento "PENDENTE | PAGO | CANCELADO"
        VARCHAR(500) comprovante_url
        TEXT observacoes
        TIMESTAMPTZ created_at "NOT NULL"
        TIMESTAMPTZ updated_at "NOT NULL"
    }

    DOCUMENTOS_OBRA {
        BIGSERIAL id PK
        BIGINT obra_id FK "NOT NULL"
        BIGINT lancamento_id FK "NULLABLE"
        VARCHAR(30) tipo_documento "NOTA_FISCAL | CONTRATO | ORCAMENTO | BOLETO | ALVARA | ART_RRT | RECIBO | OUTROS"
        VARCHAR(255) nome_original "NOT NULL"
        VARCHAR(100) mime_type "NOT NULL"
        BIGINT tamanho_bytes "NOT NULL"
        VARCHAR(500) storage_key "NOT NULL UNIQUE"
        VARCHAR(100) numero_documento
        VARCHAR(60) chave_acesso_nfe
        VARCHAR(200) fornecedor_nome
        VARCHAR(20) fornecedor_cnpj
        NUMERIC(15_2) valor_extraido
        DATE data_emissao
        TEXT metadados_json
        VARCHAR(30) status_processamento "PROCESSADO | REVISAO_PENDENTE | ERRO"
        BOOLEAN visivel_cliente "NOT NULL DEFAULT FALSE"
        TIMESTAMPTZ created_at "NOT NULL"
        TIMESTAMPTZ updated_at "NOT NULL"
    }
```

---

## 2. Histórico de Migrations (Flyway)

Localização: `backend/src/main/resources/db/migration/` (`spring.jpa.hibernate.ddl-auto=validate`).

| Versão | Arquivo | Descrição |
|---|---|---|
| **V1** | `V1__create_initial_schema.sql` | Cria tabelas `obras`, `centros_custo` (com 6 centros padrão) e `lancamentos_financeiros`, constraints e índices. |
| **V2** | `V2__alter_lancamentos_fks_to_restrict.sql` | Altera FKs de `lancamentos_financeiros` para `ON DELETE RESTRICT`, prevenindo exclusão acidental de obras ou centros de custo com histórico financeiro. |
| **V3** | `V3__create_documentos_obra.sql` | Cria tabela `documentos_obra` para armazenamento de notas fiscais e documentos extras com metadados extraídos, vínculo opcional a lançamentos e flag `visivel_cliente`. |


---

## Migrations V4–V6 (v3.0)

| Versão | Arquivo | Conteúdo |
|---|---|---|
| V4 | `V4__create_configuracao_aparencia.sql` | Identidade visual da empresa (registro único) |
| V5 | `V5__create_usuarios.sql` | Usuários e perfis; senhas só como hash BCrypt |
| V6 | `V6__create_chat_assistente.sql` | Conversas, mensagens e ações do assistente, com cascata a partir do usuário (excluir o usuário apaga seu histórico) |
