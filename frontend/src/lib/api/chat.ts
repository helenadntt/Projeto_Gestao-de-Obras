import { json, request } from "./http";
import type { ChatAcao, ChatConversa, ChatResposta, ChatStatus } from "@/types/api";

/** O frontend fala só com o backend; o provedor de IA (e sua chave) nunca chegam ao navegador. */
export const chat = {
  status: () => request<ChatStatus>("/chat/status"),
  conversaAtual: () => request<ChatConversa | undefined>("/chat/conversas/atual"),
  enviar: (mensagem: string, conversaId: number | null, paginaAtual: string) =>
    request<ChatResposta>("/chat/mensagens", { method: "POST", body: json({ mensagem, conversaId, paginaAtual }) }, 120_000),
  confirmarAcao: (id: number) => request<ChatResposta>(`/chat/acoes/${id}/confirmar`, { method: "POST" }),
  cancelarAcao: (id: number) => request<ChatAcao>(`/chat/acoes/${id}/cancelar`, { method: "POST" }),
  excluirConversa: (id: number) => request<void>(`/chat/conversas/${id}`, { method: "DELETE" }),
};
