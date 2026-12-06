"use client";

import { createContext, useContext } from "react";

interface ShellContextValue {
  /** Abre o assistente, opcionalmente já enviando uma pergunta. */
  abrirAssistente: (pergunta?: string) => void;
  abrirVoz: () => void;
}

export const ShellContext = createContext<ShellContextValue>({
  abrirAssistente: () => undefined,
  abrirVoz: () => undefined,
});

export const useShell = () => useContext(ShellContext);
