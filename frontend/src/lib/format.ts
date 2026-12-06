import type { Tom } from "@/components/ui/Badge";
import type { StatusObra, StatusPagamento, TipoAlerta, TipoLancamento } from "@/types/api";

const brlFormatter = new Intl.NumberFormat("pt-BR", {
  style: "currency",
  currency: "BRL",
});

export function formatCurrency(value: number | undefined | null): string {
  return brlFormatter.format(Number(value ?? 0));
}

export function formatDate(isoDate?: string | null): string {
  if (!isoDate) return "—";
  const parts = isoDate.split("-");
  if (parts.length !== 3) return isoDate;
  return `${parts[2]}/${parts[1]}/${parts[0]}`;
}

export function formatPercent(value: number | undefined | null): string {
  return `${Number(value ?? 0).toFixed(1)}%`;
}

export const STATUS_OBRA_LABELS: Record<StatusObra, string> = {
  PLANEJAMENTO: "Planejamento",
  EM_ANDAMENTO: "Em andamento",
  PARALISADA: "Paralisada",
  CONCLUIDA: "Concluída",
  CANCELADA: "Cancelada",
};

export const STATUS_OBRA_TONS: Record<StatusObra, Tom> = {
  PLANEJAMENTO: "info",
  EM_ANDAMENTO: "marca",
  PARALISADA: "alerta",
  CONCLUIDA: "sucesso",
  CANCELADA: "neutro",
};

export const STATUS_PAGAMENTO_LABELS: Record<StatusPagamento, string> = {
  PENDENTE: "Pendente",
  PAGO: "Pago",
  CANCELADO: "Cancelado",
};

export const STATUS_PAGAMENTO_TONS: Record<StatusPagamento, Tom> = {
  PENDENTE: "alerta",
  PAGO: "sucesso",
  CANCELADO: "neutro",
};

export const TIPO_LANCAMENTO_LABELS: Record<TipoLancamento, string> = {
  RECEITA: "Receita",
  DESPESA: "Despesa",
};

export const ALL_STATUS_OBRA: StatusObra[] = [
  "PLANEJAMENTO",
  "EM_ANDAMENTO",
  "PARALISADA",
  "CONCLUIDA",
  "CANCELADA",
];

export const TIPO_ALERTA_LABELS: Record<TipoAlerta, string> = {
  PRAZO_VENCIDO: "Prazo vencido",
  ORCAMENTO_ESTOURADO: "Orçamento estourado",
  PRAZO_PROXIMO: "Prazo próximo",
  ORCAMENTO_EM_RISCO: "Orçamento em risco",
  AVANCO_DEFASADO: "Avanço defasado",
};

const compacto = new Intl.NumberFormat("pt-BR", { notation: "compact", maximumFractionDigits: 1 });

/** "1,2 mi" — eixos de gráfico (o contexto já indica que é moeda). */
export function formatCompact(value: number | undefined | null): string {
  return compacto.format(Number(value ?? 0));
}

/** "R$ 1,2 mi" — para espaços estreitos. */
export function formatCurrencyCompact(value: number | undefined | null): string {
  return `R$ ${compacto.format(Number(value ?? 0))}`;
}

/** "2026-03" → "mar/26" */
export function formatMesCurto(yyyyMm: string): string {
  const [ano, mes] = yyyyMm.split("-").map(Number);
  if (!ano || !mes) return yyyyMm;
  const nome = new Date(ano, mes - 1, 1).toLocaleDateString("pt-BR", { month: "short" }).replace(".", "");
  return `${nome}/${String(ano).slice(2)}`;
}

/** Data local de hoje no formato do input date (AAAA-MM-DD), sem deslocamento de fuso. */
export function hojeIso(): string {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
}
