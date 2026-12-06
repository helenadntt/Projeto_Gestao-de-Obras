"use client";

import { Bell, LogOut, Moon, PanelRight, Settings, Sun } from "lucide-react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { useAuth } from "@/providers/AuthProvider";
import { useTheme } from "@/providers/ThemeProvider";
import { Marca } from "./Marca";
import { tituloDaRota } from "./navegacao";

export function Topbar({
  totalAlertas,
  painelAberto,
  onAlternarPainel,
}: {
  totalAlertas: number;
  painelAberto: boolean;
  onAlternarPainel: () => void;
}) {
  const pathname = usePathname();
  const { modo, alternarModo } = useTheme();
  const { usuario, sair } = useAuth();
  const [menuAberto, setMenuAberto] = useState(false);
  const menuRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!menuAberto) return;
    const fechar = (e: MouseEvent | KeyboardEvent) => {
      if (e instanceof KeyboardEvent ? e.key === "Escape" : !menuRef.current?.contains(e.target as Node)) {
        setMenuAberto(false);
      }
    };
    document.addEventListener("mousedown", fechar);
    document.addEventListener("keydown", fechar);
    return () => {
      document.removeEventListener("mousedown", fechar);
      document.removeEventListener("keydown", fechar);
    };
  }, [menuAberto]);

  return (
    <header className="sticky top-0 z-30 flex h-[64px] items-center justify-between gap-3 border-b border-slate-200/80 bg-canvas/85 px-4 backdrop-blur-md sm:px-6 lg:h-[72px] lg:px-8">
      <div className="flex min-w-0 items-center gap-3">
        <div className="lg:hidden">
          <Marca compacta />
        </div>
        <nav aria-label="Você está em" className="min-w-0 text-sm">
          <span className="hidden text-slate-400 sm:inline">Painel / </span>
          <span className="font-semibold text-slate-900">{tituloDaRota(pathname)}</span>
        </nav>
      </div>

      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={alternarModo}
          className="icon-btn"
          aria-label={modo === "escuro" ? "Usar tema claro" : "Usar tema escuro"}
          title={modo === "escuro" ? "Tema claro" : "Tema escuro"}
        >
          {modo === "escuro" ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
        </button>

        <button
          type="button"
          onClick={onAlternarPainel}
          className="icon-btn relative"
          aria-label={`Alertas (${totalAlertas})`}
          aria-expanded={painelAberto}
          title="Alertas e atividades"
        >
          <span className="xl:hidden">
            <Bell className="h-4 w-4" />
          </span>
          <span className="hidden xl:inline">
            <PanelRight className="h-4 w-4" />
          </span>
          {totalAlertas > 0 && (
            <span className="absolute -right-1 -top-1 flex h-[18px] min-w-[18px] items-center justify-center rounded-full bg-rose-500 px-1 text-[10px] font-bold text-white">
              {totalAlertas > 9 ? "9+" : totalAlertas}
            </span>
          )}
        </button>

        <div ref={menuRef} className="relative lg:hidden">
          <button
            type="button"
            onClick={() => setMenuAberto((v) => !v)}
            className="flex h-9 w-9 items-center justify-center rounded-full bg-slate-200 text-xs font-bold text-slate-700"
            aria-label="Menu da conta"
            aria-expanded={menuAberto}
            aria-haspopup="menu"
          >
            {(usuario?.nome ?? "?").slice(0, 1).toUpperCase()}
          </button>
          {menuAberto && (
            <div role="menu" className="absolute right-0 top-11 w-56 animate-fade-up rounded-2xl border border-slate-200 bg-surface p-1.5 shadow-float">
              <div className="px-3 py-2">
                <p className="truncate text-sm font-semibold text-slate-900">{usuario?.nome}</p>
                <p className="truncate text-xs text-slate-500">{usuario?.email}</p>
              </div>
              <Link
                role="menuitem"
                href="/configuracoes"
                onClick={() => setMenuAberto(false)}
                className="flex items-center gap-2 rounded-xl px-3 py-2 text-sm text-slate-700 hover:bg-slate-100"
              >
                <Settings className="h-4 w-4" aria-hidden /> Configurações
              </Link>
              <button
                role="menuitem"
                type="button"
                onClick={sair}
                className="flex w-full items-center gap-2 rounded-xl px-3 py-2 text-sm text-rose-700 hover:bg-rose-50"
              >
                <LogOut className="h-4 w-4" aria-hidden /> Sair
              </button>
            </div>
          )}
        </div>
      </div>
    </header>
  );
}
