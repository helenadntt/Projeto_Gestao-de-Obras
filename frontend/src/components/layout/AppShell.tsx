"use client";

import { Sparkles } from "lucide-react";
import dynamic from "next/dynamic";
import { useCallback, useEffect, useMemo, useState, type ReactNode } from "react";
import { VoiceCommandModal } from "@/components/voz/VoiceCommandModal";
import { MobileNav } from "./MobileNav";
import { RightPanel, useResumoDashboard } from "./RightPanel";
import { ShellContext } from "./ShellContext";
import { Sidebar } from "./Sidebar";
import { Topbar } from "./Topbar";

// O assistente (e seu código) só é baixado quando o usuário o abre pela primeira vez.
const ChatPanel = dynamic(() => import("@/components/chat/ChatPanel").then((m) => m.ChatPanel), { ssr: false });

const CHAVE_PAINEL = "go-painel-lateral";

export function AppShell({ children }: { children: ReactNode }) {
  const [vozAberta, setVozAberta] = useState(false);
  const [chatAberto, setChatAberto] = useState(false);
  const [chatCarregado, setChatCarregado] = useState(false);
  const [perguntaInicial, setPerguntaInicial] = useState<string | undefined>();
  const [painelAberto, setPainelAberto] = useState(false);
  const { data: resumo } = useResumoDashboard();

  // Em telas largas o painel começa aberto (preferência lembrada); nas demais, fechado.
  useEffect(() => {
    const salvo = localStorage.getItem(CHAVE_PAINEL);
    const largo = window.matchMedia("(min-width: 1280px)").matches;
    setPainelAberto(largo && salvo !== "fechado");
  }, []);

  const alternarPainel = useCallback(() => {
    setPainelAberto((v) => {
      if (window.matchMedia("(min-width: 1280px)").matches) {
        localStorage.setItem(CHAVE_PAINEL, v ? "fechado" : "aberto");
      }
      return !v;
    });
  }, []);

  const abrirAssistente = useCallback((pergunta?: string) => {
    setPerguntaInicial(pergunta);
    setChatCarregado(true);
    setChatAberto(true);
  }, []);
  const abrirVoz = useCallback(() => setVozAberta(true), []);
  const shell = useMemo(() => ({ abrirAssistente, abrirVoz }), [abrirAssistente, abrirVoz]);

  return (
    <ShellContext.Provider value={shell}>
      <a
        href="#conteudo"
        className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-[100] focus:rounded-xl focus:bg-surface focus:px-4 focus:py-2"
      >
        Pular para o conteúdo
      </a>
      <div className="flex min-h-dvh">
        <Sidebar onVoz={abrirVoz} />
        <div className="flex min-w-0 flex-1 flex-col">
          <Topbar
            totalAlertas={resumo?.alertasObras.length ?? 0}
            painelAberto={painelAberto}
            onAlternarPainel={alternarPainel}
          />
          <main id="conteudo" className="flex-1 px-4 pb-32 pt-6 sm:px-6 lg:px-8 lg:pb-12">
            <div className="mx-auto max-w-[1400px]">{children}</div>
          </main>
        </div>
        <RightPanel aberto={painelAberto} onFechar={() => setPainelAberto(false)} />
      </div>

      <MobileNav onVoz={abrirVoz} />

      {!chatAberto && (
        <button
          type="button"
          onClick={() => abrirAssistente()}
          className={`fixed bottom-24 right-4 z-40 flex h-14 items-center gap-2 rounded-full bg-slate-900 px-5 text-sm font-semibold text-white shadow-float transition hover:scale-[1.03] dark:bg-brand-600 dark:text-brand-fg lg:bottom-6 lg:right-6 ${painelAberto ? "xl:right-[344px]" : ""}`}
          aria-label="Abrir assistente virtual"
        >
          <Sparkles className="h-5 w-5" aria-hidden />
          <span className="hidden sm:inline">Assistente</span>
        </button>
      )}
      {chatCarregado && (
        <ChatPanel aberto={chatAberto} perguntaInicial={perguntaInicial} onFechar={() => setChatAberto(false)} />
      )}

      <VoiceCommandModal open={vozAberta} onClose={() => setVozAberta(false)} />
    </ShellContext.Provider>
  );
}
