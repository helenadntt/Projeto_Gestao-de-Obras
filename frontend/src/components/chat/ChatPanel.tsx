"use client";

import { ArrowRight, ArrowUp, BookOpen, Loader2, RotateCw, Sparkles, Trash2, X } from "lucide-react";
import { usePathname, useRouter } from "next/navigation";
import { useCallback, useEffect, useRef, useState } from "react";
import { invalidarDadosOperacionais, mensagemDeErro } from "@/hooks/useApiQuery";
import { api } from "@/lib/api";
import { useAuth } from "@/providers/AuthProvider";
import type { ChatAcao, ChatMensagem } from "@/types/api";
import { AcaoCard } from "./AcaoCard";
import { MarkdownLite } from "./MarkdownLite";
import { sugestoesPara } from "./sugestoes";

let idTemporario = -1;

function mensagemLocal(conteudo: string): ChatMensagem {
  return {
    id: idTemporario--,
    papel: "USUARIO",
    conteudo,
    acoes: [],
    acoesCliente: [],
    fontes: [],
    criadaEm: new Date().toISOString(),
  };
}

export function ChatPanel({
  aberto,
  perguntaInicial,
  onFechar,
}: {
  aberto: boolean;
  perguntaInicial?: string;
  onFechar: () => void;
}) {
  const { usuario } = useAuth();
  const pathname = usePathname();
  const router = useRouter();
  const [conversaId, setConversaId] = useState<number | null>(null);
  const [mensagens, setMensagens] = useState<ChatMensagem[]>([]);
  const [iaDisponivel, setIaDisponivel] = useState<boolean | null>(null);
  const [carregando, setCarregando] = useState(true);
  const [enviando, setEnviando] = useState(false);
  const [erro, setErro] = useState<{ texto: string; pergunta: string } | null>(null);
  const [texto, setTexto] = useState("");
  const listaRef = useRef<HTMLDivElement>(null);
  const inputRef = useRef<HTMLTextAreaElement>(null);
  const perguntaProcessada = useRef<string | undefined>(undefined);

  // Histórico e status do provedor, uma vez por montagem.
  useEffect(() => {
    let ativo = true;
    Promise.allSettled([api.chat.status(), api.chat.conversaAtual()]).then(([status, conversa]) => {
      if (!ativo) return;
      if (status.status === "fulfilled") setIaDisponivel(status.value.iaDisponivel);
      if (conversa.status === "fulfilled" && conversa.value) {
        setConversaId(conversa.value.id);
        setMensagens(conversa.value.mensagens);
      }
      setCarregando(false);
    });
    return () => {
      ativo = false;
    };
  }, []);

  useEffect(() => {
    listaRef.current?.scrollTo({ top: listaRef.current.scrollHeight, behavior: "smooth" });
  }, [mensagens, enviando]);

  useEffect(() => {
    if (!aberto) return;
    inputRef.current?.focus();
    const onKey = (e: KeyboardEvent) => e.key === "Escape" && onFechar();
    document.addEventListener("keydown", onKey);
    return () => document.removeEventListener("keydown", onKey);
  }, [aberto, onFechar]);

  const enviar = useCallback(
    async (pergunta: string) => {
      const limpa = pergunta.trim();
      if (!limpa || enviando) return;
      setErro(null);
      setTexto("");
      setMensagens((m) => [...m, mensagemLocal(limpa)]);
      setEnviando(true);
      try {
        const r = await api.chat.enviar(limpa, conversaId, pathname);
        setConversaId(r.conversaId);
        setIaDisponivel(r.iaDisponivel);
        setMensagens((m) => [...m, r.mensagem]);
      } catch (err) {
        setErro({ texto: mensagemDeErro(err, "Não foi possível falar com o assistente."), pergunta: limpa });
      } finally {
        setEnviando(false);
      }
    },
    [conversaId, enviando, pathname]
  );

  useEffect(() => {
    if (aberto && !carregando && perguntaInicial && perguntaProcessada.current !== perguntaInicial) {
      perguntaProcessada.current = perguntaInicial;
      void enviar(perguntaInicial);
    }
  }, [aberto, carregando, perguntaInicial, enviar]);

  const atualizarAcao = (atualizada: Partial<ChatAcao> & { id: number }) =>
    setMensagens((ms) =>
      ms.map((m) => ({ ...m, acoes: m.acoes.map((a) => (a.id === atualizada.id ? { ...a, ...atualizada } : a)) }))
    );

  async function confirmar(id: number) {
    try {
      const r = await api.chat.confirmarAcao(id);
      const acao = r.mensagem.acoes.find((a) => a.id === id);
      if (acao) atualizarAcao(acao);
      // A mensagem de resultado já mostra o cartão atualizado; não repetimos o cartão.
      setMensagens((m) => [...m, { ...r.mensagem, acoes: [] }]);
      invalidarDadosOperacionais();
    } catch (err) {
      setErro({ texto: mensagemDeErro(err, "Não foi possível confirmar a ação."), pergunta: "" });
    }
  }

  async function cancelar(id: number) {
    try {
      atualizarAcao(await api.chat.cancelarAcao(id));
    } catch (err) {
      setErro({ texto: mensagemDeErro(err, "Não foi possível cancelar a ação."), pergunta: "" });
    }
  }

  async function limpar() {
    if (!conversaId) {
      setMensagens([]);
      return;
    }
    if (!window.confirm("Apagar esta conversa? O histórico será removido.")) return;
    try {
      await api.chat.excluirConversa(conversaId);
      setConversaId(null);
      setMensagens([]);
      setErro(null);
    } catch (err) {
      setErro({ texto: mensagemDeErro(err, "Não foi possível apagar a conversa."), pergunta: "" });
    }
  }

  function navegar(rota: string) {
    // Rotas vêm de uma lista fechada no servidor; ainda assim aceitamos apenas caminhos internos.
    if (!rota.startsWith("/") || rota.startsWith("//")) return;
    router.push(rota);
    if (window.matchMedia("(max-width: 640px)").matches) onFechar();
  }

  if (!aberto) return null;

  const sugestoes = sugestoesPara(pathname);

  return (
    <div
      role="dialog"
      aria-modal="false"
      aria-label="Assistente virtual"
      className="fixed inset-0 z-[55] flex animate-fade-up flex-col bg-surface sm:inset-auto sm:bottom-6 sm:right-6 sm:h-[min(680px,calc(100dvh-3rem))] sm:w-[420px] sm:overflow-hidden sm:rounded-3xl sm:border sm:border-slate-200 sm:shadow-float"
    >
      <header className="flex items-center gap-3 border-b border-slate-200/80 px-4 py-3 pt-[max(0.75rem,env(safe-area-inset-top))]">
        <div className="flex h-10 w-10 items-center justify-center rounded-2xl bg-brand-600 text-brand-fg">
          <Sparkles className="h-5 w-5" aria-hidden />
        </div>
        <div className="min-w-0 flex-1">
          <p className="text-sm font-semibold text-slate-900">Assistente</p>
          <p className="flex items-center gap-1.5 text-xs text-slate-500">
            <span
              className={`h-2 w-2 rounded-full ${iaDisponivel ? "bg-emerald-500" : iaDisponivel === false ? "bg-amber-500" : "bg-slate-300"}`}
              aria-hidden
            />
            {iaDisponivel === false ? "Modo documentação (IA não configurada)" : "Responde com base nos seus dados e na documentação"}
          </p>
        </div>
        <button type="button" onClick={limpar} className="icon-btn border-transparent" aria-label="Limpar conversa" title="Limpar conversa">
          <Trash2 className="h-4 w-4" />
        </button>
        <button type="button" onClick={onFechar} className="icon-btn border-transparent" aria-label="Fechar assistente">
          <X className="h-5 w-5" />
        </button>
      </header>

      <div ref={listaRef} role="log" aria-live="polite" aria-relevant="additions" className="flex-1 space-y-4 overflow-y-auto px-4 py-5 scrollbar-thin">
        {carregando ? (
          <div className="flex justify-center py-10 text-slate-400">
            <Loader2 className="h-5 w-5 animate-spin" aria-label="Carregando conversa" />
          </div>
        ) : mensagens.length === 0 ? (
          <div className="space-y-4">
            <div className="rounded-2xl bg-slate-50 p-4 text-sm text-slate-700">
              <p className="font-semibold text-slate-900">Olá, {usuario?.nome.split(" ")[0]}! 👋</p>
              <p className="mt-1">
                Posso explicar como usar o sistema, consultar obras e lançamentos e preparar registros para você confirmar.
              </p>
            </div>
            <div>
              <p className="section-label mb-2">Sugestões</p>
              <div className="flex flex-col gap-2">
                {sugestoes.map((s) => (
                  <button
                    key={s}
                    type="button"
                    onClick={() => enviar(s)}
                    className="flex items-center justify-between gap-2 rounded-xl border border-slate-200 px-3.5 py-2.5 text-left text-sm text-slate-700 transition hover:border-brand-300 hover:bg-brand-50"
                  >
                    {s}
                    <ArrowRight className="h-4 w-4 shrink-0 text-slate-400" aria-hidden />
                  </button>
                ))}
              </div>
            </div>
          </div>
        ) : (
          mensagens.map((m) =>
            m.papel === "USUARIO" ? (
              <div key={m.id} className="flex justify-end">
                <div className="max-w-[85%] whitespace-pre-wrap rounded-2xl rounded-br-md bg-brand-600 px-3.5 py-2.5 text-sm text-brand-fg">
                  {m.conteudo}
                </div>
              </div>
            ) : (
              <div key={m.id} className="flex gap-2.5">
                <div className="mt-0.5 flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-slate-100 text-brand-700">
                  <Sparkles className="h-3.5 w-3.5" aria-hidden />
                </div>
                <div className="min-w-0 max-w-[88%] text-sm text-slate-800">
                  <div className="rounded-2xl rounded-tl-md bg-slate-50 px-3.5 py-2.5">
                    <MarkdownLite texto={m.conteudo} />
                  </div>
                  {m.acoes.map((a) => (
                    <AcaoCard key={a.id} acao={a} onConfirmar={confirmar} onCancelar={cancelar} />
                  ))}
                  {m.acoesCliente.length > 0 && (
                    <div className="mt-2 flex flex-wrap gap-2">
                      {m.acoesCliente.map((a) => (
                        <button key={a.rota} type="button" onClick={() => navegar(a.rota)} className="btn-secondary btn-sm">
                          {a.rotulo}
                          <ArrowRight className="h-3.5 w-3.5" aria-hidden />
                        </button>
                      ))}
                    </div>
                  )}
                  {m.fontes.length > 0 && (
                    <details className="mt-1.5 text-[11px] text-slate-500">
                      <summary className="flex cursor-pointer list-none items-center gap-1 hover:text-slate-700">
                        <BookOpen className="h-3 w-3" aria-hidden /> Baseado em {m.fontes.length} {m.fontes.length === 1 ? "fonte" : "fontes"}
                      </summary>
                      <ul className="mt-1 space-y-0.5 pl-4">
                        {m.fontes.map((f) => (
                          <li key={f} className="list-disc">
                            {f}
                          </li>
                        ))}
                      </ul>
                    </details>
                  )}
                </div>
              </div>
            )
          )
        )}

        {enviando && (
          <div className="flex gap-2.5" aria-label="Assistente digitando">
            <div className="flex h-7 w-7 items-center justify-center rounded-full bg-slate-100 text-brand-700">
              <Sparkles className="h-3.5 w-3.5" aria-hidden />
            </div>
            <div className="flex items-center gap-1 rounded-2xl rounded-tl-md bg-slate-50 px-4 py-3">
              {[0, 1, 2].map((i) => (
                <span key={i} className="h-1.5 w-1.5 animate-blink rounded-full bg-slate-400" style={{ animationDelay: `${i * 0.2}s` }} />
              ))}
            </div>
          </div>
        )}

        {erro && (
          <div role="alert" className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-xs text-rose-800">
            <span>{erro.texto}</span>
            {erro.pergunta && (
              <button
                type="button"
                onClick={() => {
                  // Remove a mensagem otimista que falhou antes de reenviar.
                  setMensagens((m) => (m.length && m[m.length - 1].id < 0 ? m.slice(0, -1) : m));
                  void enviar(erro.pergunta);
                }}
                className="btn-secondary btn-sm"
              >
                <RotateCw className="h-3.5 w-3.5" aria-hidden /> Tentar novamente
              </button>
            )}
          </div>
        )}
      </div>

      <form
        onSubmit={(e) => {
          e.preventDefault();
          void enviar(texto);
        }}
        className="border-t border-slate-200/80 p-3 pb-[max(0.75rem,env(safe-area-inset-bottom))]"
      >
        <div className="flex items-end gap-2 rounded-2xl border border-slate-200 bg-canvas p-1.5 focus-within:border-brand-500 focus-within:ring-4 focus-within:ring-brand-500/15">
          <label htmlFor="chat-input" className="sr-only">
            Mensagem para o assistente
          </label>
          <textarea
            id="chat-input"
            ref={inputRef}
            rows={1}
            maxLength={2000}
            value={texto}
            onChange={(e) => setTexto(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === "Enter" && !e.shiftKey && !e.nativeEvent.isComposing) {
                e.preventDefault();
                void enviar(texto);
              }
            }}
            placeholder="Pergunte ou peça algo…"
            className="max-h-32 min-h-[40px] flex-1 resize-none bg-transparent px-2.5 py-2 text-sm text-slate-900 outline-none placeholder:text-slate-400"
          />
          <button
            type="submit"
            disabled={!texto.trim() || enviando}
            className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-brand-600 text-brand-fg transition disabled:opacity-40"
            aria-label="Enviar mensagem"
          >
            {enviando ? <Loader2 className="h-4 w-4 animate-spin" /> : <ArrowUp className="h-4 w-4" />}
          </button>
        </div>
        <p className="mt-1.5 px-1 text-[10px] text-slate-400">
          Alterações só acontecem depois que você confirma. A IA pode errar: confira os dados.
        </p>
      </form>
    </div>
  );
}
