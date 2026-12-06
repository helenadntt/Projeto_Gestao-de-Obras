"use client";

import { AlertOctagon, AlertTriangle, ArrowDownLeft, ArrowUpRight, CheckCircle2, Sparkles, X } from "lucide-react";
import Link from "next/link";
import { Skeleton } from "@/components/ui";
import { useApiQuery } from "@/hooks/useApiQuery";
import { api } from "@/lib/api";
import { formatCurrency, formatDate, TIPO_ALERTA_LABELS } from "@/lib/format";
import type { DashboardResumoResponse } from "@/types/api";
import { useShell } from "./ShellContext";

export const CHAVE_RESUMO = "dashboard:resumo";
export const CHAVE_RECENTES = "lancamentos:recentes";

export function useResumoDashboard() {
  return useApiQuery<DashboardResumoResponse>(CHAVE_RESUMO, () => api.dashboard.resumo(), {
    mensagemErro: "Não foi possível carregar os indicadores.",
  });
}

function Secao({ titulo, children, acao }: { titulo: string; children: React.ReactNode; acao?: React.ReactNode }) {
  return (
    <section className="space-y-3">
      <div className="flex items-center justify-between">
        <h2 className="text-sm font-semibold text-slate-900">{titulo}</h2>
        {acao}
      </div>
      {children}
    </section>
  );
}

export function RightPanelConteudo({ onNavegar }: { onNavegar?: () => void }) {
  const { abrirAssistente } = useShell();
  const resumo = useResumoDashboard();
  const recentes = useApiQuery(CHAVE_RECENTES, () => api.lancamentos.listar({ size: 6 }));
  const alertas = resumo.data?.alertasObras ?? [];

  return (
    <div className="space-y-7">
      <Secao
        titulo={`Alertas${alertas.length ? ` (${alertas.length})` : ""}`}
        acao={
          alertas.length > 4 ? (
            <Link href="/" onClick={onNavegar} className="text-xs font-semibold text-brand-700 hover:underline">
              Ver todos
            </Link>
          ) : null
        }
      >
        {resumo.loading && !resumo.data ? (
          <Skeleton className="h-28" />
        ) : alertas.length === 0 ? (
          <div className="flex items-center gap-3 rounded-2xl bg-emerald-50 p-3 text-sm text-emerald-800">
            <CheckCircle2 className="h-5 w-5 shrink-0" aria-hidden />
            Nenhuma obra com prazo ou orçamento em risco.
          </div>
        ) : (
          <ul className="space-y-1">
            {alertas.slice(0, 4).map((a) => {
              const critico = a.severidade === "CRITICO";
              const Icon = critico ? AlertOctagon : AlertTriangle;
              return (
                <li key={a.obraId}>
                  <Link
                    href={`/obras/${a.obraId}`}
                    onClick={onNavegar}
                    className="flex items-start gap-3 rounded-xl p-2 transition hover:bg-slate-100"
                  >
                    <span
                      className={`mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-full ${
                        critico ? "bg-rose-50 text-rose-600" : "bg-amber-50 text-amber-600"
                      }`}
                    >
                      <Icon className="h-4 w-4" aria-hidden />
                    </span>
                    <span className="min-w-0">
                      <span className="block truncate text-sm font-medium text-slate-900">{a.obraNome}</span>
                      <span className="block text-xs text-slate-500">
                        {a.tipos.map((t) => TIPO_ALERTA_LABELS[t]).join(" · ")}
                      </span>
                    </span>
                  </Link>
                </li>
              );
            })}
          </ul>
        )}
      </Secao>

      <Secao
        titulo="Atividade recente"
        acao={
          <Link href="/financeiro" onClick={onNavegar} className="text-xs font-semibold text-brand-700 hover:underline">
            Extrato
          </Link>
        }
      >
        {recentes.loading && !recentes.data ? (
          <Skeleton className="h-40" />
        ) : !recentes.data?.content.length ? (
          <p className="text-sm text-slate-500">Nenhum lançamento ainda.</p>
        ) : (
          <ol className="relative space-y-4 border-l border-slate-200 pl-5">
            {recentes.data.content.map((l) => {
              const receita = l.tipo === "RECEITA";
              return (
                <li key={l.id} className="relative">
                  <span
                    className={`absolute -left-[29px] flex h-[18px] w-[18px] items-center justify-center rounded-full ring-4 ring-surface ${
                      receita ? "bg-emerald-500 text-white" : "bg-rose-500 text-white"
                    }`}
                    aria-hidden
                  >
                    {receita ? <ArrowDownLeft className="h-3 w-3" /> : <ArrowUpRight className="h-3 w-3" />}
                  </span>
                  <p className="truncate text-sm font-medium text-slate-900">{l.descricao}</p>
                  <p className="text-xs text-slate-500">
                    <span className={`money font-semibold ${receita ? "text-emerald-700" : "text-rose-700"}`}>
                      {receita ? "+" : "−"} {formatCurrency(l.valor)}
                    </span>{" "}
                    · {l.obraNome} · {formatDate(l.dataCompetencia)}
                  </p>
                </li>
              );
            })}
          </ol>
        )}
      </Secao>

      <section className="relative overflow-hidden rounded-3xl bg-slate-900 p-5 text-white dark:bg-brand-50 dark:text-slate-900">
        <div aria-hidden className="absolute -right-8 -top-8 h-28 w-28 rounded-full bg-brand-600/40 blur-2xl" />
        <span className="relative inline-flex items-center gap-1.5 rounded-full bg-white/10 px-2.5 py-1 text-[11px] font-semibold dark:bg-brand-600 dark:text-brand-fg">
          <Sparkles className="h-3.5 w-3.5" aria-hidden /> Assistente
        </span>
        <p className="relative mt-3 text-lg font-bold leading-snug">Pergunte, consulte e lance sem sair da tela.</p>
        <p className="relative mt-1 text-xs opacity-70">Ex.: “quanto já gastei na obra Aurora este mês?”</p>
        <button
          type="button"
          onClick={() => {
            onNavegar?.();
            abrirAssistente();
          }}
          className="btn relative mt-4 w-full bg-brand-600 text-brand-fg hover:brightness-110"
        >
          Abrir assistente
        </button>
      </section>
    </div>
  );
}

/** Painel lateral: coluna fixa em telas largas, gaveta deslizante nas demais. */
export function RightPanel({ aberto, onFechar }: { aberto: boolean; onFechar: () => void }) {
  return (
    <>
      <aside
        aria-label="Alertas e atividades"
        className={`sticky top-0 hidden h-dvh w-[320px] shrink-0 overflow-y-auto border-l border-slate-200/80 bg-surface px-5 py-6 scrollbar-thin ${
          aberto ? "xl:block" : ""
        }`}
      >
        <RightPanelConteudo />
      </aside>

      {aberto && (
        <div className="fixed inset-0 z-50 xl:hidden" role="dialog" aria-modal="true" aria-label="Alertas e atividades">
          <button type="button" aria-label="Fechar" className="absolute inset-0 bg-slate-950/40" onClick={onFechar} />
          <div className="absolute inset-y-0 right-0 w-[88%] max-w-sm animate-fade-up overflow-y-auto bg-surface px-5 pb-10 pt-5 shadow-float">
            <div className="mb-5 flex justify-end">
              <button type="button" onClick={onFechar} className="icon-btn" aria-label="Fechar painel">
                <X className="h-4 w-4" />
              </button>
            </div>
            <RightPanelConteudo onNavegar={onFechar} />
          </div>
        </div>
      )}
    </>
  );
}
