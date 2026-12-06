"use client";

import { usePathname, useRouter } from "next/navigation";
import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { limparCache } from "@/hooks/useApiQuery";
import { api } from "@/lib/api";
import { registrarAoNaoAutenticado } from "@/lib/api/http";
import { lerToken, limparToken, salvarToken } from "@/lib/auth/token";
import type { LoginResponse, Usuario } from "@/types/api";

type Status = "carregando" | "autenticado" | "anonimo";

interface AuthContextValue {
  status: Status;
  usuario: Usuario | null;
  isAdmin: boolean;
  entrar: (email: string, senha: string) => Promise<void>;
  sair: () => void;
  /** Atualiza a sessão com um novo token (ex.: após trocar a senha). */
  renovarSessao: (r: LoginResponse) => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const router = useRouter();
  const pathname = usePathname();
  const [status, setStatus] = useState<Status>("carregando");
  const [usuario, setUsuario] = useState<Usuario | null>(null);

  const encerrar = useCallback(
    (motivo?: "expirada") => {
      limparToken();
      limparCache();
      setUsuario(null);
      setStatus("anonimo");
      if (pathname !== "/login") {
        const params = new URLSearchParams();
        if (pathname && pathname !== "/") params.set("next", pathname);
        if (motivo) params.set("motivo", motivo);
        const qs = params.toString();
        router.replace(`/login${qs ? `?${qs}` : ""}`);
      }
    },
    [pathname, router]
  );

  useEffect(() => {
    registrarAoNaoAutenticado(() => encerrar("expirada"));
    return () => registrarAoNaoAutenticado(null);
  }, [encerrar]);

  useEffect(() => {
    if (!lerToken()) {
      setStatus("anonimo");
      return;
    }
    api.auth
      .me()
      .then((u) => {
        setUsuario(u);
        setStatus("autenticado");
      })
      .catch(() => {
        // 401 já é tratado pelo cliente HTTP; outros erros (offline) mantêm o usuário fora.
        setStatus((s) => (s === "carregando" ? "anonimo" : s));
      });
  }, []);

  const entrar = useCallback(async (email: string, senha: string) => {
    const r = await api.auth.login(email, senha);
    salvarToken(r.token, r.expiraEm);
    limparCache();
    setUsuario(r.usuario);
    setStatus("autenticado");
  }, []);

  const renovarSessao = useCallback((r: LoginResponse) => {
    salvarToken(r.token, r.expiraEm);
    setUsuario(r.usuario);
  }, []);

  const sair = useCallback(() => encerrar(), [encerrar]);

  const value = useMemo<AuthContextValue>(
    () => ({ status, usuario, isAdmin: usuario?.perfil === "ADMIN", entrar, sair, renovarSessao }),
    [status, usuario, entrar, sair, renovarSessao]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error("useAuth deve ser usado dentro de AuthProvider");
  return ctx;
}
