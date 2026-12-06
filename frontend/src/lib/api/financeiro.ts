import { buildQuery, json, request } from "./http";
import type {
  CentroCustoRequest,
  CentroCustoResponse,
  DashboardResumoResponse,
  LancamentoPagamentoUpdateRequest,
  LancamentoRequest,
  LancamentoResponse,
  PageResponse,
  StatusPagamento,
  TipoLancamento,
} from "@/types/api";

export const dashboard = {
  resumo: () => request<DashboardResumoResponse>("/dashboard/resumo"),
};

export const centrosCusto = {
  listar: (apenasAtivos = false) => request<CentroCustoResponse[]>(`/centros-custo${buildQuery({ apenasAtivos })}`),
  criar: (payload: CentroCustoRequest) =>
    request<CentroCustoResponse>("/centros-custo", { method: "POST", body: json(payload) }),
  atualizar: (id: number, payload: CentroCustoRequest) =>
    request<CentroCustoResponse>(`/centros-custo/${id}`, { method: "PUT", body: json(payload) }),
  excluir: (id: number) => request<void>(`/centros-custo/${id}`, { method: "DELETE" }),
};

export interface FiltroLancamentos {
  obraId?: number | "";
  centroCustoId?: number | "";
  tipo?: TipoLancamento | "";
  statusPagamento?: StatusPagamento | "";
  dataInicio?: string;
  dataFim?: string;
  page?: number;
  size?: number;
}

export const lancamentos = {
  listar: (f: FiltroLancamentos = {}) =>
    request<PageResponse<LancamentoResponse>>(
      `/lancamentos${buildQuery({
        obraId: f.obraId || undefined,
        centroCustoId: f.centroCustoId || undefined,
        tipo: f.tipo || undefined,
        statusPagamento: f.statusPagamento || undefined,
        dataInicio: f.dataInicio || undefined,
        dataFim: f.dataFim || undefined,
        page: f.page ?? 0,
        size: f.size ?? 15,
      })}`
    ),
  criar: (payload: LancamentoRequest) =>
    request<LancamentoResponse>("/lancamentos", { method: "POST", body: json(payload) }),
  atualizar: (id: number, payload: LancamentoRequest) =>
    request<LancamentoResponse>(`/lancamentos/${id}`, { method: "PUT", body: json(payload) }),
  atualizarPagamento: (id: number, payload: LancamentoPagamentoUpdateRequest) =>
    request<LancamentoResponse>(`/lancamentos/${id}/pagamento`, { method: "PATCH", body: json(payload) }),
  excluir: (id: number) => request<void>(`/lancamentos/${id}`, { method: "DELETE" }),
};
