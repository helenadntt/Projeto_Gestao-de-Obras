"use client";

import { LogOut, Mic } from "lucide-react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useAuth } from "@/providers/AuthProvider";
import { Marca } from "./Marca";
import { ativo, NAV_CONTA, NAV_PRINCIPAL, type ItemNav } from "./navegacao";

function LinkNav({ item, pathname }: { item: ItemNav; pathname: string }) {
  const atual = ativo(pathname, item.href);
  const Icon = item.icon;
  return (
    <Link
      href={item.href}
      aria-current={atual ? "page" : undefined}
      className={`group flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition ${
        atual ? "bg-brand-600 text-brand-fg shadow-sm" : "text-slate-600 hover:bg-slate-100 hover:text-slate-900"
      }`}
    >
      <Icon className="h-[18px] w-[18px]" aria-hidden />
      {item.label}
    </Link>
  );
}

export function Sidebar({ onVoz }: { onVoz: () => void }) {
  const pathname = usePathname();
  const { usuario, sair } = useAuth();
  const iniciais = (usuario?.nome ?? "?")
    .split(" ")
    .map((p) => p[0])
    .slice(0, 2)
    .join("")
    .toUpperCase();

  return (
    <aside className="sticky top-0 hidden h-dvh w-[260px] shrink-0 flex-col border-r border-slate-200/80 bg-surface lg:flex">
      <div className="flex h-[72px] items-center px-5">
        <Marca />
      </div>

      <nav aria-label="Menu principal" className="flex-1 space-y-6 overflow-y-auto px-3 py-4">
        <div className="space-y-1">
          <p className="section-label px-3 pb-1">Principal</p>
          {NAV_PRINCIPAL.map((item) => (
            <LinkNav key={item.href} item={item} pathname={pathname} />
          ))}
        </div>
        <div className="space-y-1">
          <p className="section-label px-3 pb-1">Conta</p>
          {NAV_CONTA.map((item) => (
            <LinkNav key={item.href} item={item} pathname={pathname} />
          ))}
        </div>
      </nav>

      <div className="space-y-3 p-3">
        <button
          type="button"
          onClick={onVoz}
          className="flex w-full items-center gap-3 rounded-2xl border border-slate-200 bg-slate-50 p-3 text-left transition hover:border-brand-300 hover:bg-brand-50"
        >
          <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-brand-600 text-brand-fg">
            <Mic className="h-4 w-4" aria-hidden />
          </span>
          <span>
            <span className="block text-sm font-semibold text-slate-900">Lançar por voz</span>
            <span className="block text-[11px] text-slate-500">Dite despesas e progresso</span>
          </span>
        </button>

        <div className="flex items-center gap-3 rounded-2xl px-2 py-2">
          <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-slate-200 text-xs font-bold text-slate-700">
            {iniciais}
          </div>
          <div className="min-w-0 flex-1">
            <p className="truncate text-sm font-semibold text-slate-900">{usuario?.nome}</p>
            <p className="truncate text-[11px] text-slate-500">{usuario?.perfil === "ADMIN" ? "Administrador" : "Usuário"}</p>
          </div>
          <button type="button" onClick={sair} className="icon-btn border-transparent" aria-label="Sair" title="Sair">
            <LogOut className="h-4 w-4" />
          </button>
        </div>
      </div>
    </aside>
  );
}
