import { lerToken } from "@/lib/auth/token";
import type { ApiErrorResponse } from "@/types/api";

export const API_BASE_URL =
  process.env.NEXT_PUBLIC_API_URL?.replace(/\/$/, "") || "http://localhost:8080/api";

export class ApiClientError extends Error {
  readonly status: number;
  readonly fieldErrors: Record<string, string>;
  readonly requestId?: string;

  constructor(message: string, status: number, fieldErrors: Record<string, string> = {}, requestId?: string) {
    super(message);
    this.name = "ApiClientError";
    this.status = status;
    this.fieldErrors = fieldErrors;
    this.requestId = requestId;
  }
}

/** Chamado quando a API responde 401 (sessão expirada/revogada). Registrado pelo AuthProvider. */
let aoNaoAutenticado: (() => void) | null = null;

export function registrarAoNaoAutenticado(fn: (() => void) | null) {
  aoNaoAutenticado = fn;
}

export type Query = Record<string, string | number | boolean | undefined | null>;

export function buildQuery(params: Query): string {
  const search = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== "") {
      search.set(key, String(value));
    }
  });
  const qs = search.toString();
  return qs ? `?${qs}` : "";
}

async function executar(path: string, init: RequestInit = {}, timeoutMs = 60_000): Promise<Response> {
  const headers = new Headers(init.headers);
  const token = lerToken();
  if (token) headers.set("Authorization", `Bearer ${token}`);

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  let response: Response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      ...init,
      headers,
      cache: "no-store",
      signal: init.signal ?? controller.signal,
    });
  } catch (err) {
    if ((err as Error).name === "AbortError") {
      throw new ApiClientError("A requisição demorou demais. Verifique sua conexão e tente novamente.", 0);
    }
    throw new ApiClientError("Não foi possível conectar ao servidor. Verifique sua conexão.", 0);
  } finally {
    clearTimeout(timer);
  }

  if (!response.ok) {
    throw await paraErro(response, path);
  }
  return response;
}

async function paraErro(response: Response, path: string): Promise<ApiClientError> {
  const requestId = response.headers.get("X-Request-Id") ?? undefined;
  let body: ApiErrorResponse | null = null;
  try {
    body = (await response.json()) as ApiErrorResponse;
  } catch {
    // corpo vazio ou não-JSON
  }
  if (response.status === 401 && !path.startsWith("/auth/login")) {
    aoNaoAutenticado?.();
  }
  const fieldMap: Record<string, string> = {};
  body?.fieldErrors?.forEach((item) => {
    fieldMap[item.field] = item.message;
  });
  const padrao =
    response.status === 429
      ? "Muitas requisições. Aguarde um instante e tente novamente."
      : response.status >= 500
        ? "O servidor encontrou um erro. Tente novamente em instantes."
        : `Erro HTTP ${response.status} ao comunicar com a API.`;
  return new ApiClientError(body?.message || padrao, response.status, fieldMap, requestId);
}

export async function request<T>(path: string, init?: RequestInit, timeoutMs?: number): Promise<T> {
  const headers = new Headers(init?.headers);
  if (init?.body && !(init.body instanceof FormData)) {
    headers.set("Content-Type", "application/json");
  }
  const response = await executar(path, { ...init, headers }, timeoutMs);
  if (response.status === 204) return undefined as T;
  const text = await response.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

export const json = (body: unknown): RequestInit["body"] => JSON.stringify(body);

/** Baixa um arquivo autenticado (fetch + Blob) e dispara o "salvar como" do navegador. */
export async function baixarArquivo(path: string, nomePadrao: string): Promise<void> {
  const response = await executar(path, {}, 90_000);
  const blob = await response.blob();
  const nome = extrairNomeArquivo(response.headers.get("Content-Disposition")) ?? nomePadrao;
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = nome;
  document.body.appendChild(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(url), 10_000);
}

function extrairNomeArquivo(header: string | null): string | null {
  if (!header) return null;
  const utf8 = /filename\*=UTF-8''([^;]+)/i.exec(header);
  if (utf8) return decodeURIComponent(utf8[1]);
  const simples = /filename="?([^";]+)"?/i.exec(header);
  return simples ? simples[1] : null;
}
