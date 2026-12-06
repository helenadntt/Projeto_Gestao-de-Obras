import type { ReactNode } from "react";
import { STATUS_OBRA_LABELS, STATUS_OBRA_TONS, STATUS_PAGAMENTO_LABELS, STATUS_PAGAMENTO_TONS } from "@/lib/format";
import type { StatusObra, StatusPagamento } from "@/types/api";

export type Tom = "neutro" | "marca" | "sucesso" | "perigo" | "alerta" | "info";

const TONS: Record<Tom, string> = {
  neutro: "bg-slate-100 text-slate-700 ring-slate-200",
  marca: "bg-brand-50 text-brand-700 ring-brand-200",
  sucesso: "bg-emerald-50 text-emerald-700 ring-emerald-200",
  perigo: "bg-rose-50 text-rose-700 ring-rose-200",
  alerta: "bg-amber-50 text-amber-800 ring-amber-200",
  info: "bg-sky-50 text-sky-700 ring-sky-200",
};

export function Badge({ tom = "neutro", children, className = "" }: { tom?: Tom; children: ReactNode; className?: string }) {
  return (
    <span
      className={`inline-flex items-center gap-1 whitespace-nowrap rounded-full px-2.5 py-0.5 text-xs font-medium ring-1 ring-inset ${TONS[tom]} ${className}`}
    >
      {children}
    </span>
  );
}

export function StatusObraBadge({ status }: { status: StatusObra }) {
  return <Badge tom={STATUS_OBRA_TONS[status]}>{STATUS_OBRA_LABELS[status]}</Badge>;
}

export function StatusPagamentoBadge({ status }: { status: StatusPagamento }) {
  return <Badge tom={STATUS_PAGAMENTO_TONS[status]}>{STATUS_PAGAMENTO_LABELS[status]}</Badge>;
}
