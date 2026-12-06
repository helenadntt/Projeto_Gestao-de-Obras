"use client";

import { CheckCircle2, Clock, Loader2, ShieldCheck, XCircle } from "lucide-react";
import { useState } from "react";
import type { ChatAcao } from "@/types/api";

const STATUS: Record<ChatAcao["status"], { rotulo: string; classe: string }> = {
  PENDENTE: { rotulo: "Aguardando sua confirmação", classe: "text-amber-700" },
  EXECUTANDO: { rotulo: "Executando…", classe: "text-sky-700" },
  EXECUTADA: { rotulo: "Executada", classe: "text-emerald-700" },
  CANCELADA: { rotulo: "Cancelada", classe: "text-slate-500" },
  FALHOU: { rotulo: "Não executada", classe: "text-rose-700" },
  EXPIRADA: { rotulo: "Expirada", classe: "text-slate-500" },
};

/** Cartão de confirmação: o resumo vem do servidor (não do texto da IA) e mostra exatamente o que será feito. */
export function AcaoCard({
  acao,
  onConfirmar,
  onCancelar,
}: {
  acao: ChatAcao;
  onConfirmar: (id: number) => Promise<void>;
  onCancelar: (id: number) => Promise<void>;
}) {
  const [ocupado, setOcupado] = useState<"confirmar" | "cancelar" | null>(null);
  const status = STATUS[acao.status];
  const pendente = acao.status === "PENDENTE";

  async function executar(tipo: "confirmar" | "cancelar") {
    setOcupado(tipo);
    try {
      await (tipo === "confirmar" ? onConfirmar(acao.id) : onCancelar(acao.id));
    } finally {
      setOcupado(null);
    }
  }

  return (
    <div className="mt-2 overflow-hidden rounded-2xl border border-slate-200 bg-surface">
      <div className="flex items-center justify-between gap-2 border-b border-slate-100 bg-slate-50 px-3.5 py-2">
        <span className="flex items-center gap-1.5 text-xs font-semibold text-slate-700">
          <ShieldCheck className="h-3.5 w-3.5 text-brand-700" aria-hidden />
          {acao.titulo}
        </span>
        <span className={`flex items-center gap-1 text-[11px] font-medium ${status.classe}`}>
          {acao.status === "EXECUTADA" && <CheckCircle2 className="h-3.5 w-3.5" aria-hidden />}
          {acao.status === "FALHOU" && <XCircle className="h-3.5 w-3.5" aria-hidden />}
          {pendente && <Clock className="h-3.5 w-3.5" aria-hidden />}
          {status.rotulo}
        </span>
      </div>
      <dl className="space-y-1 px-3.5 py-3 text-xs">
        {acao.resumo.split("\n").map((linha) => {
          const [rotulo, ...resto] = linha.split(": ");
          return (
            <div key={linha} className="flex gap-2">
              <dt className="w-24 shrink-0 text-slate-500">{rotulo}</dt>
              <dd className="font-medium text-slate-900">{resto.join(": ")}</dd>
            </div>
          );
        })}
      </dl>
      {acao.erro && <p className="px-3.5 pb-3 text-xs text-rose-700">{acao.erro}</p>}
      {pendente && (
        <div className="flex gap-2 border-t border-slate-100 p-2.5">
          <button type="button" disabled={!!ocupado} onClick={() => executar("cancelar")} className="btn-secondary btn-sm flex-1">
            {ocupado === "cancelar" && <Loader2 className="h-3.5 w-3.5 animate-spin" aria-hidden />}
            Cancelar
          </button>
          <button type="button" disabled={!!ocupado} onClick={() => executar("confirmar")} className="btn-primary btn-sm flex-1">
            {ocupado === "confirmar" && <Loader2 className="h-3.5 w-3.5 animate-spin" aria-hidden />}
            Confirmar
          </button>
        </div>
      )}
    </div>
  );
}
