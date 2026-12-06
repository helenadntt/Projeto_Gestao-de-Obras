/**
 * Armazenamento do token JWT. Fica em localStorage para a sessão sobreviver ao fechamento do PWA;
 * a API não usa cookies, então não há superfície de CSRF. O risco correspondente (XSS) é mitigado
 * por não renderizar HTML vindo de usuários/IA (sem dangerouslySetInnerHTML) e por expiração curta.
 */
const CHAVE = "go-sessao";

interface Sessao {
  token: string;
  expiraEm: string;
}

export function lerToken(): string | null {
  if (typeof window === "undefined") return null;
  try {
    const s = JSON.parse(localStorage.getItem(CHAVE) || "null") as Sessao | null;
    if (!s?.token) return null;
    if (new Date(s.expiraEm).getTime() <= Date.now()) {
      localStorage.removeItem(CHAVE);
      return null;
    }
    return s.token;
  } catch {
    return null;
  }
}

export function salvarToken(token: string, expiraEm: string) {
  localStorage.setItem(CHAVE, JSON.stringify({ token, expiraEm } satisfies Sessao));
}

export function limparToken() {
  localStorage.removeItem(CHAVE);
}
