import { buildQuery, json, request } from "./http";
import type {
  LancamentoResponse,
  ObraDetalheResponse,
  ObraRequest,
  ObraResponse,
  ObraStatusUpdateRequest,
  PageResponse,
  StatusObra,
  StatusPagamento,
  TipoLancamento,
} from "@/types/api";

export const obras = {
  listar: (params?: { status?: StatusObra | ""; busca?: string; page?: number; size?: number }) =>
    request<PageResponse<ObraResponse>>(
      `/obras${buildQuery({
        status: params?.status || undefined,
        busca: params?.busca,
        page: params?.page ?? 0,
        size: params?.size ?? 10,
      })}`
    ),
  buscarPorId: (id: number) => request<ObraDetalheResponse>(`/obras/${id}`),
  criar: (payload: ObraRequest) => request<ObraResponse>("/obras", { method: "POST", body: json(payload) }),
  atualizar: (id: number, payload: ObraRequest) =>
    request<ObraResponse>(`/obras/${id}`, { method: "PUT", body: json(payload) }),
  atualizarStatus: (id: number, payload: ObraStatusUpdateRequest) =>
    request<ObraResponse>(`/obras/${id}/status`, { method: "PATCH", body: json(payload) }),
  excluir: (id: number) => request<void>(`/obras/${id}`, { method: "DELETE" }),
  listarLancamentos: (
    id: number,
    params?: { tipo?: TipoLancamento | ""; statusPagamento?: StatusPagamento | ""; page?: number; size?: number }
  ) =>
    request<PageResponse<LancamentoResponse>>(
      `/obras/${id}/lancamentos${buildQuery({
        tipo: params?.tipo || undefined,
        statusPagamento: params?.statusPagamento || undefined,
        page: params?.page ?? 0,
        size: params?.size ?? 20,
      })}`
    ),
};
