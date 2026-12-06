import { chat } from "./chat";
import { aparencia, auth, usuarios } from "./conta";
import { documentos, relatorioCliente, voz } from "./documentos";
import { centrosCusto, dashboard, lancamentos } from "./financeiro";
import { obras } from "./obras";

export { ApiClientError, API_BASE_URL } from "./http";
export type { FiltroLancamentos } from "./financeiro";

/** Ponto único de acesso à API, organizado por recurso. */
export const api = {
  auth,
  usuarios,
  aparencia,
  dashboard,
  obras,
  centrosCusto,
  lancamentos,
  documentos,
  voz,
  relatorioCliente,
  chat,
};
