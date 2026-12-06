"use client";

import { useEffect, useState } from "react";
import { invalidarDadosOperacionais, mensagemDeErro } from "@/hooks/useApiQuery";
import { api } from "@/lib/api";
import { ALL_STATUS_OBRA, STATUS_OBRA_LABELS } from "@/lib/format";
import type { ObraResponse, StatusObra } from "@/types/api";

export function AndamentoForm({ obra, onErro }: { obra: ObraResponse; onErro: (m: string) => void }) {
  const [status, setStatus] = useState<StatusObra>(obra.status);
  const [progresso, setProgresso] = useState(obra.progressoPercentual);
  const [salvando, setSalvando] = useState(false);

  useEffect(() => {
    setStatus(obra.status);
    setProgresso(obra.progressoPercentual);
  }, [obra.status, obra.progressoPercentual]);

  const alterado = status !== obra.status || progresso !== obra.progressoPercentual;

  async function salvar(e: React.FormEvent) {
    e.preventDefault();
    setSalvando(true);
    try {
      await api.obras.atualizarStatus(obra.id, { status, progressoPercentual: progresso });
      invalidarDadosOperacionais();
    } catch (err) {
      onErro(mensagemDeErro(err, "Erro ao atualizar o andamento da obra."));
    } finally {
      setSalvando(false);
    }
  }

  return (
    <form onSubmit={salvar} className="card flex flex-col gap-4 p-5">
      <h2 className="card-title">Atualizar andamento</h2>
      <div>
        <label htmlFor="status-obra" className="label-field">
          Status
        </label>
        <select id="status-obra" value={status} onChange={(e) => setStatus(e.target.value as StatusObra)} className="input-field">
          {ALL_STATUS_OBRA.map((s) => (
            <option key={s} value={s}>
              {STATUS_OBRA_LABELS[s]}
            </option>
          ))}
        </select>
      </div>
      <div>
        <div className="mb-1.5 flex items-center justify-between">
          <label htmlFor="progresso-obra" className="label-field mb-0">
            Progresso físico
          </label>
          <output htmlFor="progresso-obra" className="money text-lg font-bold text-brand-700">
            {progresso}%
          </output>
        </div>
        <input
          id="progresso-obra"
          type="range"
          min={0}
          max={100}
          step={1}
          value={progresso}
          onChange={(e) => setProgresso(Number(e.target.value))}
          className="h-2 w-full cursor-pointer accent-brand-600"
        />
        <div className="mt-1 flex justify-between text-[11px] text-slate-400">
          <span>0%</span>
          <span>50%</span>
          <span>100%</span>
        </div>
      </div>
      {status === "CONCLUIDA" && (
        <p className="rounded-xl bg-emerald-50 px-3 py-2 text-xs text-emerald-800">
          Ao concluir, o progresso vai para 100% e a data de conclusão é preenchida automaticamente.
        </p>
      )}
      <button type="submit" disabled={salvando || !alterado} className="btn-primary mt-auto w-full">
        {salvando ? "Salvando…" : "Salvar andamento"}
      </button>
    </form>
  );
}
