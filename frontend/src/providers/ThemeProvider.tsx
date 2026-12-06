"use client";

import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { api } from "@/lib/api";
import { COR_PADRAO, gerarPaleta } from "@/lib/theme/palette";
import { CHAVE_APARENCIA, CHAVE_MODO } from "@/lib/theme/storage";
import type { Aparencia } from "@/types/api";

type Modo = "claro" | "escuro";

interface ThemeContextValue {
  aparencia: Aparencia;
  modo: Modo;
  alternarModo: () => void;
  /** Aplica uma aparência (após salvar ou como pré-visualização). */
  aplicarAparencia: (a: Aparencia) => void;
  logoUrl: string | null;
}

const APARENCIA_PADRAO: Aparencia = {
  nomeEmpresa: "Gestão de Obras",
  corPrimaria: COR_PADRAO,
  temaPadrao: "SISTEMA",
  possuiLogo: false,
  logoVersao: 0,
};

const ThemeContext = createContext<ThemeContextValue | null>(null);

function lerCache(): Aparencia | null {
  try {
    return JSON.parse(localStorage.getItem(CHAVE_APARENCIA) || "null")?.aparencia ?? null;
  } catch {
    return null;
  }
}

function modoInicial(a: Aparencia): Modo {
  const salvo = localStorage.getItem(CHAVE_MODO);
  if (salvo === "claro" || salvo === "escuro") return salvo;
  if (a.temaPadrao === "ESCURO") return "escuro";
  if (a.temaPadrao === "CLARO") return "claro";
  return window.matchMedia("(prefers-color-scheme: dark)").matches ? "escuro" : "claro";
}

export function ThemeProvider({ children }: { children: ReactNode }) {
  const [aparencia, setAparencia] = useState<Aparencia>(APARENCIA_PADRAO);
  const [modo, setModo] = useState<Modo>("claro");
  const [pronto, setPronto] = useState(false);

  // Estado inicial a partir do cache local (o script do <head> já pintou a tela com ele).
  useEffect(() => {
    const cache = lerCache() ?? APARENCIA_PADRAO;
    setAparencia(cache);
    setModo(modoInicial(cache));
    setPronto(true);
    api.aparencia
      .obter()
      .then((a) => setAparencia(a))
      .catch(() => undefined); // offline: mantém o cache
  }, []);

  const paleta = useMemo(() => gerarPaleta(aparencia.corPrimaria), [aparencia.corPrimaria]);

  useEffect(() => {
    if (!pronto) return;
    const raiz = document.documentElement;
    raiz.classList.toggle("dark", modo === "escuro");
    const vars = modo === "escuro" ? paleta.escuro : paleta.claro;
    Object.entries(vars).forEach(([k, v]) => raiz.style.setProperty(k, v));
    localStorage.setItem(CHAVE_APARENCIA, JSON.stringify({ aparencia, temaPadrao: aparencia.temaPadrao, vars: paleta }));
    document.querySelector('meta[name="theme-color"]')?.setAttribute("content", aparencia.corPrimaria);
  }, [aparencia, modo, paleta, pronto]);

  // Segue o sistema quando o usuário não fixou um modo e a empresa usa "SISTEMA".
  useEffect(() => {
    if (aparencia.temaPadrao !== "SISTEMA") return;
    const mq = window.matchMedia("(prefers-color-scheme: dark)");
    const aoMudar = () => {
      if (!localStorage.getItem(CHAVE_MODO)) setModo(mq.matches ? "escuro" : "claro");
    };
    mq.addEventListener("change", aoMudar);
    return () => mq.removeEventListener("change", aoMudar);
  }, [aparencia.temaPadrao]);

  const alternarModo = useCallback(() => {
    setModo((m) => {
      const novo = m === "escuro" ? "claro" : "escuro";
      localStorage.setItem(CHAVE_MODO, novo);
      return novo;
    });
  }, []);

  const aplicarAparencia = useCallback((a: Aparencia) => setAparencia(a), []);

  const value = useMemo<ThemeContextValue>(
    () => ({
      aparencia,
      modo,
      alternarModo,
      aplicarAparencia,
      logoUrl: aparencia.possuiLogo ? api.aparencia.logoUrl(aparencia.logoVersao) : null,
    }),
    [aparencia, modo, alternarModo, aplicarAparencia]
  );

  return <ThemeContext.Provider value={value}>{children}</ThemeContext.Provider>;
}

export function useTheme(): ThemeContextValue {
  const ctx = useContext(ThemeContext);
  if (!ctx) throw new Error("useTheme deve ser usado dentro de ThemeProvider");
  return ctx;
}
