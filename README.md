# 🏗️ Gestão de Obras (v3.0)

[![CI](https://github.com/helenadntt/Projeto_Gestao-de-Obras/actions/workflows/ci.yml/badge.svg)](https://github.com/helenadntt/Projeto_Gestao-de-Obras/actions/workflows/ci.yml)

Sistema Full Stack **Web + Mobile (PWA)** para gestão operacional e financeira de obras de construção civil: login com perfis, leitura automática de notas fiscais, lançamento por voz, relatórios seguros para clientes, identidade visual da empresa (white-label) e assistente virtual com IA que executa tarefas sob confirmação.

---

### 🛠️ Tecnologias & Ferramentas

**Frontend & Mobile (PWA)**  
![Next.js](https://img.shields.io/badge/Next.js_15-000000?style=for-the-badge&logo=nextdotjs&logoColor=white)
![React](https://img.shields.io/badge/React_19-20232A?style=for-the-badge&logo=react&logoColor=61DAFB)
![TypeScript](https://img.shields.io/badge/TypeScript-3178C6?style=for-the-badge&logo=typescript&logoColor=white)
![Tailwind CSS](https://img.shields.io/badge/Tailwind_CSS-38B2AC?style=for-the-badge&logo=tailwind-css&logoColor=white)
![PWA](https://img.shields.io/badge/PWA_Mobile-5A0FC8?style=for-the-badge&logo=pwa&logoColor=white)

**Backend & Scripts**  
![Java](https://img.shields.io/badge/Java_21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot_3.4-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-CC0202?style=for-the-badge&logo=flyway&logoColor=white)
![Swagger](https://img.shields.io/badge/OpenAPI_Swagger-85EA2D?style=for-the-badge&logo=swagger&logoColor=black)
![Python](https://img.shields.io/badge/Python_3.12-3776AB?style=for-the-badge&logo=python&logoColor=white)

**Banco de Dados & DevOps**  
![PostgreSQL](https://img.shields.io/badge/PostgreSQL_16-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker_Compose-2496ED?style=for-the-badge&logo=docker&logoColor=white)
![GitHub Actions](https://img.shields.io/badge/GitHub_Actions-2088FF?style=for-the-badge&logo=githubactions&logoColor=white)

---

## 🧩 Funcionalidades

- [x] **Login e perfis de acesso:** autenticação JWT, perfis **Administrador** e **Usuário**, revogação imediata de sessões (troca de senha, desativação), limite de tentativas de login.
- [x] **Gestão de Obras:** cadastro, busca e filtros, status, progresso físico, prazo e alertas de atraso.
- [x] **Financeiro & Centros de Custo:** receitas/despesas, baixa de pagamento, filtros combináveis e integridade relacional (`ON DELETE RESTRICT`).
- [x] **Dashboard:** KPIs, fluxo de caixa mensal, execução do orçamento, despesas por centro de custo e alertas por severidade.
- [x] **Notas fiscais e documentos:** NF-e XML, PDF, JPG e PNG com extração automática, registro da despesa, deduplicação por chave e exportação em PDF/JPG/PNG/ZIP.
- [x] **Assistente virtual com IA:** tira dúvidas com base na documentação (RAG), consulta dados autorizados, navega pelo app e **prepara** lançamentos e atualizações que só são executados após confirmação do usuário.
- [x] **Lançamento por voz:** Web Speech API no app e `scripts/voice_capture.py`.
- [x] **Relatório para o cliente:** PDF/JPG/PNG/CSV sem dados internos, com o nome, a cor e o logo da empresa.
- [x] **White-label:** nome, cor principal (paleta gerada com contraste WCAG), logo e tema padrão claro/escuro definidos em Configurações.
- [x] **Mobile:** PWA instalável com barra inferior, câmera para notas e voz; base Capacitor para as lojas.
- [x] **Storage plugável:** disco local/volume Docker ou S3-compatível (Cloudflare R2) para hosts com disco efêmero.

---

## 🏛️ Arquitetura em uma página

```mermaid
flowchart LR
    U["Navegador / PWA"] -->|HTTPS + Bearer JWT| FE["Next.js 15<br/>(App Router, Tailwind)"]
    FE -->|fetch| API["Spring Boot 3.4<br/>/api"]
    PY["Scripts Python"] -->|Bearer JWT| API
    API --> SEC["Security: JWT, perfis,<br/>rate limit, CORS"]
    API --> SVC["Serviços de negócio"]
    SVC --> DB[("PostgreSQL 16<br/>Flyway V1..V6")]
    SVC --> ST["Storage<br/>local | R2/S3"]
    API --> CHAT["Assistente<br/>(orquestrador + ferramentas)"]
    CHAT --> KB["Base de conhecimento<br/>Markdown + BM25"]
    CHAT --> SVC
    CHAT --> AI["AiChatProvider<br/>(Gemini)"]
```

Decisões, camadas e o desenho do assistente estão em **[docs/ARQUITETURA.md](docs/ARQUITETURA.md)**.

---

## 📁 Estrutura do repositório

```text
backend/                         API Spring Boot (Java 21)
  src/main/java/br/com/gestaoobras/api/
    ai/                          Fronteira com provedores de IA (AiChatProvider) + cliente Gemini
    config/                      Clock, OpenAPI, paginação, seed demo, bootstrap do admin, request-id
    controller/                  REST: obras, financeiro, documentos, voz, relatório, auth, usuários, aparência, chat
    domain/                      Entidades JPA e enums
    dto/                         Contratos de entrada/saída (records + Bean Validation)
    exception/                   Erros de negócio + GlobalExceptionHandler (formato único de erro)
    mapper/  repository/         Conversores e Spring Data JPA
    security/                    SecurityConfig, JWT, usuário autenticado, rate limiter
    service/                     Regras de negócio
      chat/                      Orquestrador do assistente, persistência, base de conhecimento
        tools/                   Ferramentas autorizadas da IA (consultas e ações com confirmação)
      storage/                   FileStorageService: local | S3/R2
  src/main/resources/
    db/migration/                V1..V6 (schema, documentos, aparência, usuários, chat)
    knowledge/                   Documentação usada pelo assistente (RAG)
frontend/                        Next.js 15 + TypeScript + Tailwind (web e PWA)
  src/app/(app)/                 Páginas autenticadas: dashboard, obras, financeiro, centros de custo, configurações
  src/app/login/                 Tela de login
  src/components/                ui/ (design system), layout/, chat/, charts/, obras/, financeiro/, documentos/...
  src/hooks/                     useApiQuery (cache + invalidação), useDebounce
  src/lib/api/                   Cliente HTTP tipado por recurso (token, 401, downloads autenticados)
  src/lib/theme/                 Paleta da marca e script anti-flash de tema
  src/providers/                 AuthProvider e ThemeProvider
scripts/                         Python: NF-e, documentos extras, lote, voz (autenticam na API)
docs/                            Arquitetura, requisitos, DER, API, scripts, deploy e custos
.github/workflows/ci.yml         CI: backend (H2 + PostgreSQL), frontend (lint, tipos, audit, build), Python
```

---

## 🚀 Como executar

### Opção 1 — Docker Compose (sobe tudo)

```bash
cp .env.example .env      # ajuste ADMIN_EMAIL e ADMIN_PASSWORD
docker compose up --build
```

- Frontend: `http://localhost:3000` · API: `http://localhost:8080/api` · Swagger: `http://localhost:8080/api/swagger-ui.html`
- **Primeiro acesso:** entre com `ADMIN_EMAIL` / `ADMIN_PASSWORD`. Se `ADMIN_PASSWORD` ficar vazio, uma senha aleatória é gerada e exibida **uma vez** no log do backend (`docker compose logs backend`).
- O perfil `dev,demo` popula obras e lançamentos de exemplo em banco vazio.
- Portas ocupadas? Ajuste `POSTGRES_PORT`, `SERVER_PORT`, `FRONTEND_PORT` e `NEXT_PUBLIC_API_URL` no `.env`.

### Opção 2 — Desenvolvimento local

```bash
# Banco
docker compose up -d postgres            # ou um PostgreSQL local com a base gestao_obras

# Backend (o perfil dev já traz um JWT_SECRET exclusivo de desenvolvimento)
cd backend
SPRING_PROFILES_ACTIVE=dev,demo ADMIN_PASSWORD=troque-esta-senha ./mvnw spring-boot:run
# PowerShell: $env:SPRING_PROFILES_ACTIVE="dev,demo"; $env:ADMIN_PASSWORD="troque-esta-senha"; .\mvnw.cmd spring-boot:run

# Frontend
cd frontend && npm install && npm run dev
```

### Variáveis de ambiente principais

| Variável | Obrigatória | Descrição |
|---|---|---|
| `JWT_SECRET` | **sim em `prod`** | Segredo HS256 com 32+ caracteres (`openssl rand -base64 48`). Sem ele o backend não sobe no perfil `prod`. |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | recomendada | Primeiro administrador, criado só quando não há usuários. |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | sim em `prod` | Conexão PostgreSQL. |
| `CORS_ALLOWED_ORIGINS` | sim | Origens do frontend (ex.: `https://app.suaempresa.com.br`). |
| `STORAGE_TYPE` + `S3_*` | em hosts sem disco persistente | `s3` com Cloudflare R2/AWS S3. |
| `GEMINI_API_KEY` | não | Habilita OCR de fotos e o assistente com IA. Sem ela, custo zero e assistente em modo documentação. |
| `NEXT_PUBLIC_API_URL` | sim (no build do front) | URL pública da API. |

Lista completa e comentada: [.env.example](.env.example).

---

## 🧪 Testes

```bash
cd backend && ./mvnw verify                                   # 111 testes: unitários, WebMvc, repositório, integração, segurança e assistente
cd frontend && npm run lint && npm run typecheck && npm run build
python -m unittest discover -s scripts/tests -v               # extratores, voz e autenticação do cliente Python
```

O CI repete a suíte do backend contra **PostgreSQL 16 real**, audita dependências de produção do frontend e roda os testes Python.

---

## 🛟 Solução de problemas

| Sintoma | Causa provável | Solução |
|---|---|---|
| Backend não sobe: `JWT_SECRET ausente ou curto demais` | Perfil `prod` sem segredo | Defina `JWT_SECRET` com 32+ caracteres. |
| Login funciona mas toda tela volta para o login | `NEXT_PUBLIC_API_URL` ou `CORS_ALLOWED_ORIGINS` divergentes | Confira a URL usada no build do front e a origem exata no CORS (sem barra final). |
| Uploads somem após novo deploy | Disco efêmero (Render/Railway) | Use `STORAGE_TYPE=s3` com Cloudflare R2. |
| Assistente diz "modo documentação" | `GEMINI_API_KEY` vazia ou inválida | Configure a chave; sem ela o assistente só cita a documentação. |
| `429 Muitas tentativas` | Rate limit de login/assistente | Aguarde o tempo indicado em `Retry-After`. |
| Esqueci a senha do único admin | — | Pare o backend, apague o usuário no banco (`DELETE FROM usuarios WHERE email=...`) e suba com `ADMIN_EMAIL`/`ADMIN_PASSWORD` — o bootstrap só recria o admin quando a tabela fica **vazia**; com outros usuários, peça a outro admin para redefinir. |

---

## 📚 Documentação

- [Arquitetura e decisões técnicas](docs/ARQUITETURA.md)
- [Requisitos e regras de negócio](docs/REQUISITOS.md)
- [DER e migrations](docs/DER.md)
- [Referência da API](docs/API.md) · Swagger em `/api/swagger-ui.html` (desligado em `prod` por padrão)
- [Scripts Python](docs/SCRIPTS.md)
- [Deploy, custos e checklist de produção](docs/DEPLOY_CUSTOS.md)

---

## 👥 Equipe

| Papel | Nome |
|---|---|
| **Discente** | Helena Trombetta |
| **Discente** | Vitor Ferraz |
| **Docente Orientador** | Antônio Junio |
| **Docente Orientador** | Jonas Bernardino |

**Contexto:** Projeto Extensionista + Desenvolvimento Full Stack & Mobile.
