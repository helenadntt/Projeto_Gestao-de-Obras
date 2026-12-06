import { API_BASE_URL, json, request } from "./http";
import type {
  Aparencia,
  AparenciaUpdateRequest,
  LoginResponse,
  Usuario,
  UsuarioCreateRequest,
  UsuarioUpdateRequest,
} from "@/types/api";

export const auth = {
  login: (email: string, senha: string) =>
    request<LoginResponse>("/auth/login", { method: "POST", body: json({ email, senha }) }),
  me: () => request<Usuario>("/auth/me"),
  alterarSenha: (senhaAtual: string, novaSenha: string) =>
    request<LoginResponse>("/auth/senha", { method: "PUT", body: json({ senhaAtual, novaSenha }) }),
};

export const usuarios = {
  listar: () => request<Usuario[]>("/usuarios"),
  criar: (payload: UsuarioCreateRequest) => request<Usuario>("/usuarios", { method: "POST", body: json(payload) }),
  atualizar: (id: number, payload: UsuarioUpdateRequest) =>
    request<Usuario>(`/usuarios/${id}`, { method: "PUT", body: json(payload) }),
  excluir: (id: number) => request<void>(`/usuarios/${id}`, { method: "DELETE" }),
};

export const aparencia = {
  obter: () => request<Aparencia>("/configuracoes/aparencia"),
  atualizar: (payload: AparenciaUpdateRequest) =>
    request<Aparencia>("/configuracoes/aparencia", { method: "PUT", body: json(payload) }),
  enviarLogo: (arquivo: File) => {
    const form = new FormData();
    form.append("arquivo", arquivo);
    return request<Aparencia>("/configuracoes/aparencia/logo", { method: "POST", body: form });
  },
  removerLogo: () => request<Aparencia>("/configuracoes/aparencia/logo", { method: "DELETE" }),
  /** Endpoint público; a versão na query invalida o cache quando o logo muda. */
  logoUrl: (versao: number) => `${API_BASE_URL}/configuracoes/aparencia/logo?v=${versao}`,
};
