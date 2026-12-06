"use client";

import { useEffect, useState } from "react";
import { useTheme } from "@/providers/ThemeProvider";

const NOMES = [
  "brand-600",
  "brand-400",
  "emerald-500",
  "rose-500",
  "sky-500",
  "amber-500",
  "indigo-500",
  "n-400",
  "n-500",
  "n-200",
  "n-100",
  "surface",
] as const;

export type CoresTema = Record<(typeof NOMES)[number], string>;

/** Lê as cores atuais do tema (variáveis CSS) para uso em SVG/Recharts, que não resolvem var(). */
export function useCoresTema(): CoresTema | null {
  const { modo, aparencia } = useTheme();
  const [cores, setCores] = useState<CoresTema | null>(null);

  useEffect(() => {
    // Aguarda o ThemeProvider aplicar as variáveis no mesmo ciclo.
    const id = requestAnimationFrame(() => {
      const estilo = getComputedStyle(document.documentElement);
      const lidas = Object.fromEntries(
        NOMES.map((n) => [n, `rgb(${estilo.getPropertyValue(`--${n}`).trim().replace(/ /g, ",")})`])
      ) as CoresTema;
      setCores(lidas);
    });
    return () => cancelAnimationFrame(id);
  }, [modo, aparencia.corPrimaria]);

  return cores;
}

/** Ordem de cores categóricas: marca primeiro, depois matizes bem distintos entre si. */
export function serieCategorica(c: CoresTema): string[] {
  return [c["brand-600"], c["sky-500"], c["emerald-500"], c["amber-500"], c["indigo-500"], c["rose-500"], c["n-400"]];
}
