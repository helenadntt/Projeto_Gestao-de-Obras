import type { ReactNode } from "react";

export function TooltipCard({ titulo, linhas }: { titulo: ReactNode; linhas: { cor: string; nome: string; valor: string }[] }) {
  return (
    <div className="min-w-[160px] rounded-xl border border-slate-200 bg-surface px-3 py-2 text-xs shadow-float">
      <p className="mb-1.5 font-semibold text-slate-900">{titulo}</p>
      {linhas.map((l) => (
        <div key={l.nome} className="flex items-center justify-between gap-4 py-0.5">
          <span className="flex items-center gap-1.5 text-slate-500">
            <span className="h-2 w-2 rounded-full" style={{ background: l.cor }} aria-hidden />
            {l.nome}
          </span>
          <span className="money font-semibold text-slate-900">{l.valor}</span>
        </div>
      ))}
    </div>
  );
}
