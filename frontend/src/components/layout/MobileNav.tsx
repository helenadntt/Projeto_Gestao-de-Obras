"use client";

import { Building2, LayoutDashboard, Mic, Tags, Wallet } from "lucide-react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { ativo } from "./navegacao";

const ITENS_ESQ = [
  { href: "/", label: "Início", icon: LayoutDashboard },
  { href: "/obras", label: "Obras", icon: Building2 },
];
const ITENS_DIR = [
  { href: "/financeiro", label: "Financeiro", icon: Wallet },
  { href: "/centros-custo", label: "Custos", icon: Tags },
];

/** Barra inferior estilo app nativo, com botões grandes (uso com luvas no canteiro). */
export function MobileNav({ onVoz }: { onVoz: () => void }) {
  const pathname = usePathname();
  const item = ({ href, label, icon: Icon }: (typeof ITENS_ESQ)[number]) => {
    const atual = ativo(pathname, href);
    return (
      <Link
        key={href}
        href={href}
        aria-current={atual ? "page" : undefined}
        className={`flex min-h-[52px] flex-col items-center justify-center gap-0.5 rounded-xl text-[11px] font-semibold transition ${
          atual ? "text-brand-700" : "text-slate-500"
        }`}
      >
        <span className={`flex h-8 w-12 items-center justify-center rounded-full ${atual ? "bg-brand-50" : ""}`}>
          <Icon className="h-5 w-5" aria-hidden />
        </span>
        {label}
      </Link>
    );
  };

  return (
    <nav
      aria-label="Navegação principal"
      className="fixed inset-x-0 bottom-0 z-40 border-t border-slate-200/80 bg-surface/95 px-2 pb-[max(env(safe-area-inset-bottom),0.875rem)] pt-1.5 backdrop-blur-md lg:hidden"
    >
      <div className="mx-auto grid max-w-md grid-cols-5 items-end">
        {ITENS_ESQ.map(item)}
        <button
          type="button"
          onClick={onVoz}
          className="mx-auto -mt-6 mb-1 flex h-14 w-14 items-center justify-center rounded-full bg-brand-600 text-brand-fg shadow-float ring-4 ring-canvas active:scale-95"
          aria-label="Lançar por voz"
        >
          <Mic className="h-6 w-6" />
        </button>
        {ITENS_DIR.map(item)}
      </div>
    </nav>
  );
}
