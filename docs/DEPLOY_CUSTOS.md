# 💰 Guia de Deploy, Checklist de Produção & Estudo de Custos (Web + Mobile)

Guia prático das opções **mais econômicas e confiáveis** para colocar o **Gestão de Obras** em produção, cobrindo autenticação JWT, banco PostgreSQL, armazenamento Cloudflare R2 (`STORAGE_TYPE=s3`), IA Gemini, PWA Mobile e empacotamento Capacitor.

> Valores em dólar americano com estimativa em reais a **~R\$ 5,80/US\$**.

---

## 1. Comparativo por Camada (Menor Custo com Boa Qualidade)

| Camada | Opção Custo Zero (MVP / Acadêmico) | Opção Produção Econômica (Uso Real) | Pontos de Atenção |
|---|---|---|---|
| **Frontend (Next.js 15 + PWA)** | **Cloudflare Workers** via `vinext` (US\$ 0/mês — uso comercial permitido, nunca hiberna) | **Cloudflare Workers** (`vinext`, US\$ 0/mês) ou **Railway Hobby** (no mesmo crédito de US\$ 5/mês junto com o backend) | O projeto já suporta os dois modos: `npm run build` (`output: "standalone"` para Docker/Railway/Render) e `npm run build:vinext` (`wrangler.jsonc` para deploy gratuito na Cloudflare Workers). |
| **Backend (Spring Boot 3.4)** | **Render Free** (US\$ 0/mês — Blueprint pronto em `render.yaml`) | **Railway Hobby** (**US\$ 5/mês** — inclui US\$ 5 de uso, 24/7 sem hibernar) ou **VPS Hetzner / Oracle Always Free** (US\$ 0 a US\$ 4,50/mês) | Render Free hiberna após 15 min de inatividade (~30–50s de *cold start* no primeiro acesso; o frontend já usa timeout de 60s para absorver isso). Em Railway Hobby o backend fica sempre acordado. |
| **Banco PostgreSQL** | **Neon Free** (US\$ 0/mês — 1 GB, não expira) | **Neon Free** (US\$ 0/mês até 1 GB) ou **Supabase Free** (500 MB; pausa após 7d sem uso) | ⚠️ Evite Render PostgreSQL Free: ele **expira e apaga após 30 dias**. No Neon, inclua `?sslmode=require` na `DB_URL`. |
| **Storage de Notas & Logo** | **Cloudflare R2 Free** (US\$ 0/mês — 10 GB + egresso grátis) | **Cloudflare R2** (`STORAGE_TYPE=s3`, US\$ 0 até 10 GB; excedente US\$ 0,015/GB) | **Obrigatório usar `STORAGE_TYPE=s3` em produção** (Render/Railway têm disco efêmero — arquivos locais somem a cada deploy!). 10 GB comportam 10.000+ notas fiscais e logos. |
| **IA (OCR de Fotos + Assistente)** | **US\$ 0** sem chave (XML/PDF funcionam 100% + assistente responde pela documentação) ou **Gemini AI Studio Free Tier** (US\$ 0) | **Gemini API Paid Tier** (~US\$ 0,50 a US\$ 2/mês nesse volume) | ⚠️ No Free Tier do Gemini o Google pode usar os dados enviados para melhorar modelos. Com notas fiscais e dados reais de clientes, ative o **Paid Tier** (~centavos/mês, privacidade garantida). |
| **Mobile** | **PWA Instalável** (US\$ 0 — Android e iOS) | **Google Play:** US\$ 25 taxa única (~R\$ 145)<br>**App Store (iOS):** US\$ 99/ano (~R\$ 575/ano) | Comece com o **PWA**. Se exigir loja, use `frontend/capacitor.config.ts` com `CAPACITOR_SERVER_URL=https://...`: cada deploy web já atualiza o app sem republicar na loja. |

---

## 2. Resumo dos 3 Cenários de Custo

| Cenário | Stack Recomendada | Custo Mensal | Taxa Inicial / Anual |
|---|---|---:|---:|
| **🟢 Cenário A — Custo Zero (MVP / Início)** | **Cloudflare Workers** (Frontend) + **Render Free** (Backend via `render.yaml`) + **Neon Free** + **Cloudflare R2 Free** + **PWA** | **US\$ 0/mês** *(R\$ 0)* | **US\$ 0** |
| **🔵 Cenário B — Produção Econômica (Web + PWA Mobile)** | **Railway Hobby** (Backend + Frontend Docker, ~US\$ 5) + **Neon Free** (US\$ 0) + **Cloudflare R2 Free** (US\$ 0) + **Gemini Paid** (~US\$ 1–2) | **~US\$ 6–7/mês** *(~R\$ 35–42/mês)* | Domínio `.com.br` opcional (~R\$ 40/ano) |
| **🟣 Cenário C — Produção + Lojas Mobile** | Mesma infra do Cenário B + Capacitor apontando para URL HTTPS | **~US\$ 6–7/mês** *(~R\$ 35–42/mês)* | **Android:** US\$ 25 única (~R\$ 145)<br>**iOS:** US\$ 99/ano (~R\$ 575/ano) |

---

## 3. Variáveis de Ambiente Obrigatórias em Produção

### Backend (`SPRING_PROFILES_ACTIVE=prod`)

| Variável | Obrigatória | Exemplo / Observação |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | **Sim** | `prod` *(nunca inclua `demo` em produção com dados reais)* |
| `DB_URL` | **Sim** | `jdbc:postgresql://<host-neon>/gestao_obras?sslmode=require` |
| `DB_USERNAME` / `DB_PASSWORD` | **Sim** | Credenciais fortes do Neon/PostgreSQL |
| `JWT_SECRET` | **Sim** | Segredo aleatório com 32+ bytes: `openssl rand -base64 48` *(o backend recusa subir sem ele)* |
| `JWT_VALIDADE` | Opcional | `PT8H` (padrão 8 horas) |
| `ADMIN_EMAIL` | **Sim** | E-mail do primeiro administrador (criado apenas quando a tabela `usuarios` está vazia) |
| `ADMIN_PASSWORD` | Recomendado | Senha forte (mín. 8 chars). Se omitida, uma senha aleatória é exibida uma única vez no log inicial |
| `CORS_ALLOWED_ORIGINS` | **Sim** | URL HTTPS exata do frontend, sem barra final (ex.: `https://app.suaconstrutora.com.br`) |
| `STORAGE_TYPE` | **Sim** | `s3` (Cloudflare R2 — evita perda de notas e logo em redeploys) |
| `S3_ENDPOINT` | **Sim (com s3)** | `https://<ACCOUNT_ID>.r2.cloudflarestorage.com` |
| `S3_REGION` | **Sim (com s3)** | `auto` (para Cloudflare R2) |
| `S3_BUCKET` | **Sim (com s3)** | Nome do bucket privado criado no R2 (ex.: `gestao-obras-arquivos`) |
| `S3_ACCESS_KEY` / `S3_SECRET_KEY` | **Sim (com s3)** | Token API do R2 com permissão **Object Read & Write** restrita apenas a esse bucket |
| `GEMINI_API_KEY` | Opcional | Chave do Google AI Studio (`AIza...`, Paid Tier em produção) ou Vertex AI Express Mode (`AQ....`). Vazio = assistente em modo documentação |
| `SWAGGER_ENABLED` | Opcional | `false` (já vem desligado no perfil `prod`) |

### Frontend (`frontend/`)

| Variável | Quando definir | Exemplo |
|---|---|---|
| `NEXT_PUBLIC_API_URL` | **No momento do build (`npm run build` / Docker build arg)** | `https://api.suaconstrutora.com.br/api` |

> ⚠️ **Importante:** `NEXT_PUBLIC_API_URL` é embutida no bundle do cliente durante o build do Next.js. Se alterar a URL da API depois, é necessário disparar um novo build do frontend.

---

## 4. Checklist de Produção (Antes de Liberar para Usuários)

### Segurança & Autenticação
- [ ] `SPRING_PROFILES_ACTIVE=prod` configurado (garante `SWAGGER_ENABLED=false`, `forward-headers-strategy=framework` para IP real no rate limit de login e mensagens de erro sem detalhes internos).
- [ ] `JWT_SECRET` gerado aleatoriamente (`openssl rand -base64 48`) e nunca commitado no Git.
- [ ] Primeiro login feito com `ADMIN_EMAIL` e senha trocada em **Minha Conta** (ou definida via `ADMIN_PASSWORD` forte e removida após criação).
- [ ] `CORS_ALLOWED_ORIGINS` restrito apenas ao(s) domínio(s) HTTPS reais do frontend (sem `http://localhost`).
- [ ] HTTPS ativo nas duas pontas (frontend e backend — obrigatório para PWA, Web Speech API de voz e câmera no celular).

### Banco de Dados & Storage
- [ ] `DB_URL` usando `?sslmode=require` (Neon/Supabase/RDS).
- [ ] Backup automático do PostgreSQL habilitado (no Neon, Point-in-Time Restore já vem ativo).
- [ ] Bucket Cloudflare R2 configurado como **Privado** (sem acesso público anônimo — o download sempre passa pela API autenticada).
- [ ] Testado upload de logo (em **Configurações → Aparência**), upload de nota fiscal e download em PDF/JPG após um redeploy do backend para comprovar persistência no R2.

### IA, Scripts & Monitoramento
- [ ] Se usar dados reais de clientes com Gemini, faturamento (Paid Tier) ativado no Google AI Studio e limite mensal de gastos configurado.
- [ ] Healthcheck configurado na plataforma apontando para `GET /api/actuator/health` (esperando HTTP `200`).
- [ ] Se usar os scripts Python em produção, definir `GESTAO_OBRAS_API_URL`, `GESTAO_OBRAS_EMAIL` e `GESTAO_OBRAS_PASSWORD` via variáveis de ambiente (nunca hardcoded).

---

## 5. Como Gerar o App Mobile (Capacitor) para Lojas

O projeto já inclui [frontend/capacitor.config.ts](../frontend/capacitor.config.ts) com proteção de segurança: **em produção (`https://...`), `cleartext` e `allowMixedContent` ficam automaticamente desligados**.

```bash
cd frontend
npm install -D @capacitor/cli
npm install @capacitor/core @capacitor/android
npx cap add android
CAPACITOR_SERVER_URL=https://app.suaconstrutora.com.br npx cap sync android
npx cap open android
```

- **Google Play Store (Android):** taxa única de **US\$ 25** (~R\$ 145). Contas pessoais novas precisam de teste fechado com **12 testadores por 14 dias** antes de liberar produção.
- **Apple App Store (iOS):** assinatura de **US\$ 99/ano** (~R\$ 575/ano) e exige Mac (ou build em nuvem) para compilar o `.ipa`.
- **Dica:** comece com **PWA** (já funciona no Android e iPhone em tela cheia com câmera e voz a **custo US\$ 0**). Só publique na loja se o cliente final exigir.
