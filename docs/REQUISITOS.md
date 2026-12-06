# 📋 Levantamento de Requisitos — Gestão de Obras (v3.0)

Especificação dos requisitos funcionais, regras de negócio e requisitos não funcionais implementados no sistema **Gestão de Obras**.

---

## 1. Requisitos Funcionais (RF)

| Código | Módulo | Descrição |
|---|---|---|
| **RF01–RF06** | Obras | CRUD completo, listagem paginada com busca/filtro por status, visão detalhada com dias restantes/atraso e atualização rápida de status/progresso. |
| **RF07–RF08** | Centros de Custo | Carga inicial via Flyway e CRUD completo com controle de ativação/desativação. |
| **RF09–RF13** | Financeiro | CRUD completo de receitas e despesas, filtros combináveis (obra, centro de custo, tipo, status, período) e baixa rápida de pagamento. |
| **RF14–RF15** | Indicadores & Dashboard | Resumo financeiro individual da obra e Dashboard consolidado com alertas de prazo, orçamento e avanço físico. |
| **RF16** | Notas Fiscais | Importar notas fiscais em **XML (NF-e/NFC-e), PDF, JPG, JPEG ou PNG**, extrair automaticamente fornecedor, CNPJ, data, itens e valor total, e descontar/registrar automaticamente nos dashboards. |
| **RF17** | Armazenamento & Exportação de Notas | Armazenar os arquivos enviados com exportação individual sob demanda em **ORIGINAL, PDF, JPG, JPEG ou PNG** e download em lote (**ZIP**) por obra. |
| **RF18** | Scripts de Documentos Extras | Disponibilizar scripts Python (`scripts/`) para leitura e ingestão em lote de contratos, boletos (linha digitável/vencimento), planilhas de orçamento (CSV/XLSX), alvarás, ARTs/RRTs e recibos. |
| **RF19** | Captura de Voz | Capturar comandos de voz em português pelo navegador (Web Speech API) e por script Python standalone (`voice_capture.py`), interpretando e registrando lançamentos financeiros ou atualizações de progresso da obra. |
| **RF20** | Relatórios para Clientes | Exportar visão sanitizada do progresso e financeiro da obra em **PDF, JPG, PNG e CSV**, ocultando dados sensíveis internos e permitindo ocultar valores absolutos em R\$. |
| **RF21** | Mobile (PWA) | Disponibilizar aplicativo instalável em Android e iOS (PWA com `manifest.webmanifest`, Service Worker, barra de navegação inferior, captura direta pela câmera e base pronta para Capacitor). |

---

## 2. Regras de Negócio (RN)

- **RN01–RN04 (Obras):** `previsaoFim >= dataInicio`; `dataConclusao >= dataInicio`; conclusão automática preenche `dataConclusao` e `progresso = 100%`; atraso detectado para obras ativas com `previsaoFim < hoje`.
- **RN05–RN08 (Financeiro & Integridade):** centros de custo com nome único (`409`); exclusão bloqueada (`ON DELETE RESTRICT` + `409`) quando há lançamentos vinculados; lançamentos `CANCELADO` fora dos totalizadores; obras `CANCELADA` não aceitam novos lançamentos.
- **RN09 (Deduplicação NF-e):** não permitir importar duas vezes a mesma chave de acesso NF-e (`chaveAcessoNfe`) na mesma obra (`409 Conflict`).
- **RN10 (Privacidade no Relatório do Cliente):** o relatório de cliente **nunca** inclui observações internas, CNPJ/nomes de fornecedores individuais, comprovantes privados, receitas/margens internas ou lançamentos cancelados.
- **RN11 (Confirmação de Voz):** comandos de voz suportam modo de pré-visualização antes do registro definitivo para evitar lançamentos incorretos por ruído no canteiro.
- **RN12 (Estratégia Híbrida de Baixo Custo):** extração de XML, PDF textual, planilhas, voz no navegador e relatórios funcionam **100% gratuitos sem chave externa**, com suporte opcional à `GEMINI_API_KEY` para fotos/áudios complexos.

---

- **RN13 (Acesso):** todo acesso exige login. ADMIN gerencia usuários, aparência e exclusões estruturais (obras e centros de custo); USUARIO opera o dia a dia. A empresa sempre mantém ao menos um ADMIN ativo.
- **RN14 (Sessões):** desativar um usuário, mudar seu perfil ou trocar sua senha encerra imediatamente as sessões já abertas.
- **RN15 (Assistente):** o assistente nunca altera dados sem confirmação explícita do usuário; cada ação confirmada executa uma única vez e expira em 15 minutos; o assistente não exclui registros nem gerencia usuários, senhas ou aparência.
- **RN16 (Assistente — veracidade):** respostas sobre o sistema se baseiam na documentação versionada; sem informação confiável, o assistente informa que não sabe e indica o administrador.
- **RN17 (White-label):** nome, cor, logo e tema padrão da empresa valem para todos os usuários e para o relatório do cliente; o contraste do texto sobre a cor segue WCAG.

## 3. Requisitos Não Funcionais (RNF)

- **RNF01:** Arquitetura em camadas no backend Spring Boot 3.4 (Java 21) + Next.js 15 App Router (TypeScript + Tailwind CSS).
- **RNF02:** Versionamento exclusivo via Flyway (`V1`–`V6`) com `ddl-auto=validate`.
- **RNF03:** Documentação interativa Swagger/OpenAPI em `/api/swagger-ui.html`.
- **RNF04:** Suíte automatizada de testes (Java JUnit/MockMvc + Python `unittest`) e CI no GitHub Actions.
- **RNF05:** Empacotamento Docker Compose (PostgreSQL 16 + Backend + Frontend) pronto para WSL 2 e nuvem de baixo custo.
- **RNF06:** Segurança: JWT stateless, BCrypt, rate limiting de login e assistente, CORS restrito, segredos apenas por variáveis de ambiente, chave de IA só no backend.
- **RNF07:** Interface responsiva (celular, tablet, desktop), temas claro/escuro e navegação por teclado.
- **RNF08:** Provedor de IA substituível (`AiChatProvider`) e storage substituível (`FileStorageService`: local ou S3/R2).
