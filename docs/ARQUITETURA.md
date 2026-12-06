# 🏛️ Arquitetura e Decisões Técnicas (v3.0)

Este documento explica **como o sistema está organizado e por quê**. É o ponto de partida para quem vai manter ou estender o projeto.

---

## 1. Visão geral

| Camada | Tecnologia | Responsabilidade |
|---|---|---|
| Frontend | Next.js 15 (App Router), React 19, TypeScript, Tailwind 3, Recharts | Interface web e PWA; nunca fala com provedores externos (IA, storage) diretamente |
| API | Spring Boot 3.4, Java 21, Spring Security (resource server JWT) | Regras de negócio, autorização, orquestração do assistente |
| Dados | PostgreSQL 16 + Flyway (`ddl-auto=validate`) | Fonte única de verdade; schema versionado V1..V6 |
| Arquivos | `FileStorageService` (local ou S3/R2) | Notas fiscais, documentos e logo da empresa |
| IA | `AiChatProvider` (implementação Gemini) | Assistente e OCR de fotos, sempre via backend |
| Automação | Scripts Python | Ingestão em lote e voz, autenticando na mesma API |

Modelo de implantação: **uma empresa por deploy** (single-tenant). Cada construtora tem sua instância, seu banco e sua identidade visual. Isso mantém o isolamento de dados trivial (não existe `empresa_id` para esquecer em alguma query) e cabe em planos gratuitos ou de poucos dólares.

---

## 2. Backend

### 2.1 Camadas

```
controller  →  service  →  repository  →  banco
     │            │
     │            ├── storage (FileStorageService)
     │            └── ai (AiChatProvider)
     └── dto (records + Bean Validation)      exception (GlobalExceptionHandler)
security (filtro JWT, perfis, rate limit)     config (Clock, OpenAPI, bootstrap, request-id)
```

- **Controllers** só traduzem HTTP ↔ DTO. Nenhuma regra de negócio.
- **Services** concentram as regras (datas da obra, obra cancelada sem lançamentos, totais sem cancelados, etc.). O assistente reaproveita esses mesmos serviços, então uma regra nunca existe em dois lugares.
- **Erros** seguem um formato único (`ApiErrorResponse`): `status`, `message`, `path`, `fieldErrors`. 401/403 gerados pela camada de segurança usam o mesmo formato (`ApiErrorWriter`).
- **`Clock` injetado**: datas "de hoje" são testáveis.

### 2.2 Segurança

| Tema | Decisão | Por quê |
|---|---|---|
| Autenticação | JWT HS256 stateless (`spring-boot-starter-oauth2-resource-server`), validade 8h | Sem sessão no servidor: escala horizontalmente e não precisa de sticky session. Biblioteca oficial do Spring, sem parser caseiro. |
| Revogação | O perfil e o status vêm **do banco** a cada requisição; tokens emitidos antes de `credenciais_alteradas_em` são rejeitados | Desativar um usuário, trocar o perfil ou a senha vale na hora, apesar de o JWT ser stateless. Custa uma busca por PK por requisição. |
| Perfis | `ADMIN` (usuários, aparência, exclusão de obras/centros de custo) e `USUARIO` (operação) | Regras de URL na `SecurityConfig`, num só lugar. |
| CSRF | Desligado | A API não usa cookies; o token vai no header `Authorization`. |
| Token no navegador | `localStorage` | Permite o PWA manter a sessão. O risco correspondente (XSS) é mitigado: nenhum HTML de usuário ou da IA é renderizado como HTML (o chat usa um renderizador Markdown que gera elementos React), o único `dangerouslySetInnerHTML` é um script estático de tema, e o token expira. |
| Senhas | BCrypt custo 12; comparação com hash fictício quando o e-mail não existe | O tempo de resposta não revela quais e-mails estão cadastrados. |
| Força bruta | 5 tentativas por e-mail e 20 por IP a cada 5 min (429 + `Retry-After`) | Limitador em memória (`RateLimiter`); para várias réplicas, troque por Redis mantendo a interface. |
| Primeiro acesso | `AdminBootstrap` cria o admin a partir de `ADMIN_EMAIL`/`ADMIN_PASSWORD`; sem senha, gera uma aleatória e a mostra uma vez no log | Nenhuma credencial fixa no código. |
| Segredos | Perfil `prod` não tem valor padrão para `JWT_SECRET` e falha ao subir sem ele | Evita produção rodando com segredo de desenvolvimento. |
| Uploads | Logo validado pelos *magic bytes* (PNG/JPG/WEBP), SVG recusado, `nosniff`; chaves de storage geradas no servidor e validadas contra path traversal | Impede upload de HTML/SVG executável servido pela origem da API. |
| Chave de IA | Header `x-goog-api-key` (antes ia na URL) | URLs acabam em logs de proxy; headers não. |
| CORS | Lista explícita de origens, sem credenciais, headers expostos só os necessários (`Content-Disposition`, `X-Request-Id`, `Retry-After`) | Superfície mínima. |
| Observabilidade | `X-Request-Id` em toda resposta e no MDC dos logs (`traceId`) | Um usuário pode informar o código do erro e o suporte acha a requisição no log. |

### 2.3 Banco de dados (Flyway)

| Migration | Conteúdo |
|---|---|
| V1–V3 | Obras, centros de custo, lançamentos, documentos |
| V4 | `configuracao_aparencia` (registro único, `CHECK id = 1`) |
| V5 | `usuarios` (e-mail único, perfil com `CHECK`, hash BCrypt) |
| V6 | `chat_conversas`, `chat_mensagens`, `chat_acoes` com FKs `ON DELETE CASCADE` a partir do usuário: excluir um usuário apaga o histórico dele com o assistente |

Índices cobrem as consultas do assistente (`usuario_id, updated_at` e `conversa_id, id`). Nenhuma migration altera dados existentes de forma destrutiva.

### 2.4 Storage

`FileStorageService` tem duas implementações escolhidas por `STORAGE_TYPE`:

- `local` (padrão): disco ou volume Docker.
- `s3`: AWS SDK v2 com cliente HTTP do JDK (sem Netty/Apache, jar menor), compatível com **Cloudflare R2**, S3, MinIO e Backblaze. Obrigatório em hosts com disco efêmero.

---

## 3. Assistente virtual

### 3.1 Fluxo de uma mensagem

```mermaid
sequenceDiagram
    participant U as Usuário
    participant FE as ChatPanel (Next.js)
    participant API as ChatService
    participant KB as KnowledgeBase (BM25)
    participant IA as AiChatProvider
    participant T as Ferramentas
    U->>FE: "lança 1.850 de cimento na Solar"
    FE->>API: POST /chat/mensagens (JWT, página atual)
    API->>API: rate limit, salva mensagem
    API->>KB: trechos relevantes da documentação
    API->>IA: instruções + histórico + ferramentas permitidas ao perfil
    IA-->>API: chamar criar_lancamento(...)
    API->>T: preparar() — valida com as regras dos DTOs, sem gravar
    T-->>API: resumo gerado pelo servidor
    API->>API: grava ChatAcao PENDENTE (argumentos congelados)
    API-->>IA: "aguardando confirmação do usuário"
    IA-->>API: texto final
    API-->>FE: mensagem + cartão de confirmação
    U->>FE: Confirmar
    FE->>API: POST /chat/acoes/{id}/confirmar
    API->>API: PENDENTE→EXECUTANDO (UPDATE atômico)
    API->>T: executar() com o usuário autenticado
    API-->>FE: ✅ resultado
```

### 3.2 Componentes

| Componente | Papel |
|---|---|
| `AiChatProvider` / `AiConversa` | Fronteira com o modelo. `GeminiChatProvider` implementa function calling nativo e preserva o `thoughtSignature` dos modelos 2.5. Outro provedor = outra classe; nada mais muda. |
| `GeminiClient` | HTTP único para Gemini (OCR e chat): timeout, 3 tentativas com backoff só em 429/5xx/rede. |
| `KnowledgeBaseService` | RAG lexical: Markdown em `resources/knowledge`, dividido por seção, ranqueado com BM25 (acentos normalizados, stopwords e stemming leve em português). Sem custo de embeddings; para crescer, troque a implementação de `buscar()` por um índice vetorial. |
| `FerramentaRegistry` | Lista branca. Ferramentas `somenteAdmin` nem são declaradas ao modelo para usuários comuns e a permissão é **revalidada na execução**. |
| `FerramentaConsulta` | Leitura imediata: `buscar_ajuda`, `resumo_geral`, `listar_obras`, `detalhar_obra`, `listar_lancamentos`, `listar_centros_custo`, `navegar_para`, `listar_usuarios` (admin). |
| `FerramentaAcao` | Escrita em duas fases (`preparar` → confirmação humana → `executar`): `criar_lancamento`, `marcar_lancamento_pago`, `atualizar_progresso_obra`. |
| `ChatPersistencia` | Transações curtas (não segura conexão do pool durante a chamada à IA); toda consulta filtra pelo dono. |

### 3.3 Garantias (não dependem do modelo "se comportar")

1. **Nada é gravado sem confirmação humana.** A IA só consegue criar uma `ChatAcao PENDENTE`.
2. **O que o usuário confirma é exatamente o que executa.** O resumo do cartão é gerado pelo servidor a partir dos argumentos validados, e esses argumentos ficam congelados no banco.
3. **Execução única.** A transição `PENDENTE → EXECUTANDO` é um `UPDATE ... WHERE status = 'PENDENTE'`; duplo clique ou retry recebe 409.
4. **Mesmas permissões do app.** Ferramentas chamam os serviços de negócio dentro do contexto de segurança do usuário; não existe SQL livre, acesso direto a repositório ou exclusão via IA.
5. **Validação idêntica à da API.** As ações passam pelo mesmo Bean Validation dos DTOs REST.
6. **Prompt injection.** Dados de ferramentas e documentação são marcados como dados nas instruções; mesmo que o modelo seja enganado, as garantias 1–4 continuam valendo.
7. **Sem invenção.** Sem provedor configurado (ou em falha), o assistente responde apenas com trechos da documentação e diz isso explicitamente.
8. **Limites.** 15 mensagens/min e 300/dia por usuário; 5 rodadas de ferramentas e 3 ações por mensagem; ações expiram em 15 minutos.

---

## 4. Frontend

### 4.1 Organização

| Pasta | Conteúdo |
|---|---|
| `app/(app)/` | Páginas autenticadas; o layout do grupo aplica `AuthGuard` + `AppShell` uma vez só |
| `app/login/` | Login (valida `?next=` para evitar open redirect) |
| `components/ui/` | Design system: `Badge`, `Modal` (acessível), `StatCard`, `PageHeader`, `EmptyState`, `Skeleton`, `AsyncButton`, `Pagination`, `ProgressBar`, `ErrorBanner` |
| `components/layout/` | `Sidebar`, `Topbar`, `MobileNav`, `RightPanel` (alertas + atividade), `ShellContext` |
| `components/<domínio>/` | `obras/detalhe/*`, `financeiro/LancamentosTabela` (compartilhada entre Financeiro e Obra), `documentos`, `relatorio`, `voz`, `chat`, `configuracoes`, `charts` |
| `lib/api/` | Cliente HTTP por recurso; injeta o token, trata 401 (volta ao login), timeouts e downloads autenticados (fetch + Blob) |
| `hooks/useApiQuery` | Cache mínimo estilo SWR: deduplica requisições iguais, reaproveita resultado e `invalidarDadosOperacionais()` após mutações |
| `providers/` | `AuthProvider` (sessão) e `ThemeProvider` (aparência da empresa + modo claro/escuro) |

### 4.2 Tema e white-label

- Neutros e cores de status são **variáveis CSS** mapeadas no Tailwind (`slate`, `emerald`, `rose`, ...). O modo escuro troca as variáveis, então qualquer classe já funciona nos dois temas sem `dark:` espalhado.
- `brand-*` é **gerada em tempo de execução** a partir da cor da empresa (`lib/theme/palette.ts`); `brand-fg` escolhe texto branco ou escuro pelo contraste WCAG (cores claras como o verde-lima continuam legíveis).
- Um script estático no `<head>` aplica tema e cor a partir do cache antes da primeira pintura (sem "piscar").

### 4.3 Desempenho

- Recharts e o assistente são carregados sob demanda (`next/dynamic`): o bundle inicial das páginas fica em ~103–129 kB.
- Busca com debounce; listas e indicadores compartilham cache (Dashboard e painel lateral fazem uma única chamada).
- Service worker só guarda o shell das páginas; **respostas da API nunca vão para cache** (dados financeiros e privacidade).

### 4.4 Acessibilidade

Navegação por teclado (link "Pular para o conteúdo", foco visível, Esc fecha modais e o chat, foco preso nos diálogos), `aria-current` no menu, `role="log"`/`aria-live` no chat, `role="progressbar"` com valores, rótulos em botões só com ícone, alvos de toque grandes na barra inferior.

---

## 5. Como estender

| Quero… | Faça |
|---|---|
| Nova ferramenta do assistente | Crie um `@Component` que implemente `FerramentaConsulta` ou `FerramentaAcao` em `service/chat/tools`. Reaproveite um serviço existente, valide com `ValidacaoDto` e escreva um teste em `ChatControllerIntegrationTest`. |
| Ensinar algo novo ao assistente | Edite ou crie um `.md` em `backend/src/main/resources/knowledge` (um `##` por assunto). |
| Trocar o provedor de IA | Implemente `AiChatProvider` (ex.: Claude) e registre-o como bean no lugar do Gemini. |
| Nova página | Crie em `app/(app)/`; use `PageHeader`, `useApiQuery` e os componentes de `components/ui`. Adicione ao menu em `components/layout/navegacao.ts`. |
| Nova tabela | Nova migration `V7__...sql`; nunca edite migrations já aplicadas. |
| Várias réplicas do backend | Troque o `RateLimiter` em memória por Redis; o resto já é stateless. |
