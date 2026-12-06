"use client";

import { HardHat } from "lucide-react";
import { useTheme } from "@/providers/ThemeProvider";

export function Marca({ compacta = false }: { compacta?: boolean }) {
  const { aparencia, logoUrl } = useTheme();
  return (
    <div className="flex min-w-0 items-center gap-3">
      {logoUrl ? (
        // eslint-disable-next-line @next/next/no-img-element
        <img src={logoUrl} alt="" className="h-9 w-9 shrink-0 rounded-xl border border-slate-200 bg-white object-contain p-0.5" />
      ) : (
        <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-brand-600 text-brand-fg shadow-sm">
          <HardHat className="h-5 w-5" aria-hidden />
        </div>
      )}
      {!compacta && (
        <div className="min-w-0">
          <p className="truncate text-sm font-bold tracking-tight text-slate-900">{aparencia.nomeEmpresa}</p>
          <p className="truncate text-[11px] text-slate-500">Gestão de obras</p>
        </div>
      )}
    </div>
  );
}
