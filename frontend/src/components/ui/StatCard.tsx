import type { LucideIcon } from "lucide-react";
import type { ReactNode } from "react";

/**
 * Cartão de indicador. `destaque` usa o fundo da cor da empresa (como o KPI principal das referências).
 */
export function StatCard({
  label,
  value,
  icon: Icon,
  hint,
  badge,
  destaque = false,
  valueClassName = "",
}: {
  label: string;
  value: ReactNode;
  icon?: LucideIcon;
  hint?: ReactNode;
  badge?: ReactNode;
  destaque?: boolean;
  valueClassName?: string;
}) {
  return (
    <div
      className={`relative overflow-hidden rounded-2xl p-5 ${
        destaque ? "bg-brand-600 text-brand-fg shadow-float" : "card"
      }`}
    >
      {destaque && (
        <div
          aria-hidden
          className="pointer-events-none absolute -right-10 -top-10 h-36 w-36 rounded-full bg-white/10 blur-0"
        />
      )}
      <div className="relative flex items-start justify-between gap-3">
        {Icon && (
          <div
            className={`flex h-10 w-10 items-center justify-center rounded-xl ${
              destaque ? "bg-white/15" : "bg-brand-50 text-brand-700"
            }`}
          >
            <Icon className="h-5 w-5" aria-hidden />
          </div>
        )}
        {badge}
      </div>
      <p className={`relative mt-4 text-sm font-medium ${destaque ? "opacity-80" : "text-slate-500"}`}>{label}</p>
      <p className={`money relative mt-1 break-words text-2xl font-bold leading-tight tracking-tight sm:text-[26px] ${valueClassName}`}>{value}</p>
      {hint && <p className={`relative mt-1.5 text-xs ${destaque ? "opacity-75" : "text-slate-500"}`}>{hint}</p>}
    </div>
  );
}
