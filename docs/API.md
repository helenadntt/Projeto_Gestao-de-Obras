# 🌐 Referência Rápida da API REST (v3.0)

- **Base URL local:** `http://localhost:8080/api`
- **Swagger UI (Interativo):** `http://localhost:8080/api/swagger-ui.html`
- **OpenAPI JSON:** `http://localhost:8080/api/v3/api-docs`
- **Healthcheck:** `http://localhost:8080/api/actuator/health`

## Autenticação

Todas as rotas exigem `Authorization: Bearer <token>`, **exceto**: `POST /auth/login`, `GET /configuracoes/aparencia`, `GET /configuracoes/aparencia/logo`, `/actuator/health` e a documentação OpenAPI.

Erros seguem sempre o formato `{ timestamp, status, error, message, path, fieldErrors }`. Toda resposta traz `X-Request-Id`.

| Código | Quando |
|---|---|
| `401` | Sem token, token inválido/expirado, usuário desativado ou senha trocada depois da emissão do token |
| `403` | Perfil sem permissão (rotas de ADMIN) |
| `429` | Limite de tentativas (login: 5/e-mail e 20/IP em 5 min; assistente: 15/min e 300/dia por usuário). Header `Retry-After` |

Rotas exclusivas de **ADMIN**: `/usuarios/**`, escrita em `/configuracoes/**`, `DELETE /obras/{id}` e `DELETE /centros-custo/{id}`.

| Método | Endpoint | Descrição |
|---|---|---|
| `POST` | `/api/auth/login` | `{ email, senha }` → `{ token, expiraEm, usuario }` |
| `GET` | `/api/auth/me` | Dados do usuário autenticado |
| `PUT` | `/api/auth/senha` | `{ senhaAtual, novaSenha }` → novo token; encerra as outras sessões |

---

## 1. Obras (`/api/obras`)

| Método | Endpoint | Descrição | Status |
|---|---|---|---|
| `GET` | `/api/obras` | Lista obras paginadas (`status`, `busca`, `page`, `size`, `sort`) | `200 OK` |
| `GET` | `/api/obras/{id}` | Detalhes da obra + dias restantes + resumo financeiro | `200 OK` |
| `GET` | `/api/obras/{id}/resumo-financeiro` | Totalizadores financeiros e gastos por centro de custo | `200 OK` |
| `GET` | `/api/obras/{id}/lancamentos` | Lançamentos financeiros vinculados à obra | `200 OK` |
| `POST` | `/api/obras` | Cadastra nova obra | `201 Created` |
| `PUT` | `/api/obras/{id}` | Atualiza todos os dados da obra | `200 OK` |
| `PATCH` | `/api/obras/{id}/status` | Atualiza status, progresso percentual e data de conclusão | `200 OK` |
| `DELETE` | `/api/obras/{id}` | Exclui obra (**ADMIN**; `409` se possuir lançamentos) | `204 No Content` |

---

## 2. Centros de Custo (`/api/centros-custo`) e Lançamentos (`/api/lancamentos`)

| Método | Endpoint | Descrição | Status |
|---|---|---|---|
| `GET / POST` | `/api/centros-custo` | Listar (`apenasAtivos`) / criar centro de custo | `200` / `201` |
| `GET / PUT / DELETE` | `/api/centros-custo/{id}` | Buscar / atualizar / excluir centro de custo | `200` / `204` |
| `GET / POST` | `/api/lancamentos` | Listar paginado com filtros / registrar lançamento | `200` / `201` |
| `GET / PUT / DELETE` | `/api/lancamentos/{id}` | Buscar / atualizar / excluir lançamento | `200` / `204` |
| `PATCH` | `/api/lancamentos/{id}/pagamento` | Atualizar status (`PENDENTE`, `PAGO`, `CANCELADO`) | `200 OK` |

---

## 3. Notas Fiscais & Documentos (`/api/obras/{obraId}/documentos` e `/api/documentos`)

| Método | Endpoint | Descrição | Status |
|---|---|---|---|
| `POST` | `/api/obras/{obraId}/documentos/nota-fiscal` | Multipart (`arquivo`): lê NF-e XML/PDF/JPG/PNG, armazena e registra despesa automaticamente no dashboard | `201 Created` |
| `POST` | `/api/obras/{obraId}/documentos` | Multipart (`arquivo`): armazena documento extra (`CONTRATO`, `BOLETO`, `ORCAMENTO`, `ALVARA`, `ART_RRT`, `RECIBO`) + metadados | `201 Created` |
| `GET` | `/api/obras/{obraId}/documentos` | Lista documentos armazenados da obra (filtro opcional `tipoDocumento`) | `200 OK` |
| `POST` | `/api/documentos/{id}/registrar-lancamento` | Confirma e registra despesa para documento em revisão pendente | `200 OK` |
| `GET` | `/api/documentos/{id}/export` | Baixa o documento convertido em `formato=ORIGINAL\|PDF\|JPG\|JPEG\|PNG` | `200 OK` |
| `GET` | `/api/obras/{obraId}/documentos/pacote` | Baixa pacote `.zip` com todos os documentos da obra (`formato=PDF\|JPG\|ORIGINAL`) | `200 OK` |
| `DELETE` | `/api/documentos/{id}` | Exclui documento e arquivo físico | `204 No Content` |

---

## 4. Captura de Voz (`/api/voz`)

| Método | Endpoint | Descrição | Status |
|---|---|---|---|
| `POST` | `/api/voz/interpretar` | Interpreta transcrição em português (e executa automaticamente quando `executarAutomaticamente=true`) | `200 OK` |

### Exemplo — `POST /api/voz/interpretar`
```json
{
  "transcricao": "Registrar despesa de R$ 1.850,00 de cimento na obra Residencial Parque das Flores pago hoje",
  "obraIdPadrao": 1,
  "executarAutomaticamente": true
}
```

---

## 5. Relatórios Sanitizados para Clientes (`/api/obras/{obraId}/relatorio-cliente`)

| Método | Endpoint | Descrição | Status |
|---|---|---|---|
| `GET` | `/api/obras/{obraId}/relatorio-cliente` | Pré-visualização JSON sem dados sensíveis (`ocultarValoresAbsolutos`, `incluirCategorias`) | `200 OK` |
| `GET` | `/api/obras/{obraId}/relatorio-cliente/export` | Exportação direta para cliente em `formato=PDF\|JPG\|PNG\|CSV` | `200 OK` |

---

## 6. Dashboard (`/api/dashboard`)

| Método | Endpoint | Descrição | Status |
|---|---|---|---|
| `GET` | `/api/dashboard/resumo` | Indicadores consolidados, saldos, distribuição por centro de custo, alertas e `fluxoMensal` (receitas x despesas dos últimos 6 meses) | `200 OK` |

---

## 7. Usuários (`/api/usuarios`) — somente ADMIN

| Método | Endpoint | Descrição | Status |
|---|---|---|---|
| `GET` | `/api/usuarios` | Lista usuários | `200 OK` |
| `POST` | `/api/usuarios` | `{ nome, email, senha, perfil }` | `201` / `409` (e-mail em uso) |
| `PUT` | `/api/usuarios/{id}` | `{ nome, perfil, ativo, novaSenha? }`; mudanças de acesso revogam as sessões do usuário | `200` / `422` (último admin ativo) |
| `DELETE` | `/api/usuarios/{id}` | Exclui (não permite excluir a si mesmo nem o último admin) | `204` |

---

## 8. Aparência da empresa (`/api/configuracoes/aparencia`)

| Método | Endpoint | Acesso | Descrição |
|---|---|---|---|
| `GET` | `/api/configuracoes/aparencia` | público | `{ nomeEmpresa, corPrimaria, temaPadrao, possuiLogo, logoVersao }` |
| `PUT` | `/api/configuracoes/aparencia` | ADMIN | `{ nomeEmpresa, corPrimaria: "#RRGGBB", temaPadrao: CLARO\|ESCURO\|SISTEMA }` |
| `POST` | `/api/configuracoes/aparencia/logo` | ADMIN | Multipart `arquivo` (PNG/JPG/WEBP, até 2 MB, validado pelo conteúdo) |
| `GET` | `/api/configuracoes/aparencia/logo` | público | Imagem do logo (cache longo; use `?v=logoVersao`) |
| `DELETE` | `/api/configuracoes/aparencia/logo` | ADMIN | Remove o logo |

---

## 9. Assistente virtual (`/api/chat`)

| Método | Endpoint | Descrição |
|---|---|---|
| `GET` | `/api/chat/status` | `{ iaDisponivel, provedor }` |
| `GET` | `/api/chat/conversas/atual` | Conversa mais recente do usuário (`204` se não houver) |
| `POST` | `/api/chat/mensagens` | `{ mensagem, conversaId?, paginaAtual? }` → `{ conversaId, mensagem, iaDisponivel }` |
| `POST` | `/api/chat/acoes/{id}/confirmar` | Executa **uma única vez** a ação proposta (`409` se já processada, `422` se expirada) |
| `POST` | `/api/chat/acoes/{id}/cancelar` | Cancela a ação proposta |
| `DELETE` | `/api/chat/conversas/{id}` | Apaga a conversa (só a própria; outra pessoa recebe `404`) |

A `mensagem` do assistente traz `acoes` (cartões de confirmação com resumo gerado pelo servidor), `acoesCliente` (ex.: `{ tipo: "NAVEGAR", rota: "/obras/3" }`) e `fontes` (seções da documentação usadas).
