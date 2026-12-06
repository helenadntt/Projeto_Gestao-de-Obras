"use client";

import { Area, AreaChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { formatCompact, formatCurrency, formatMesCurto } from "@/lib/format";
import type { FluxoMensal } from "@/types/api";
import { TooltipCard } from "./TooltipCard";
import { useCoresTema } from "./useCoresTema";

export default function FluxoCaixaChart({ dados }: { dados: FluxoMensal[] }) {
  const c = useCoresTema();
  if (!c) return <div className="h-full" />;
  const serie = dados.map((d) => ({ ...d, rotulo: formatMesCurto(d.mes) }));

  return (
    <ResponsiveContainer width="100%" height="100%">
      <AreaChart data={serie} margin={{ top: 8, right: 8, left: 0, bottom: 0 }}>
        <defs>
          <linearGradient id="gradReceitas" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor={c["emerald-500"]} stopOpacity={0.35} />
            <stop offset="100%" stopColor={c["emerald-500"]} stopOpacity={0} />
          </linearGradient>
          <linearGradient id="gradDespesas" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor={c["brand-600"]} stopOpacity={0.35} />
            <stop offset="100%" stopColor={c["brand-600"]} stopOpacity={0} />
          </linearGradient>
        </defs>
        <CartesianGrid vertical={false} stroke={c["n-200"]} strokeDasharray="3 4" />
        <XAxis dataKey="rotulo" tickLine={false} axisLine={false} tick={{ fill: c["n-500"], fontSize: 12 }} dy={6} />
        <YAxis
          width={56}
          tickLine={false}
          axisLine={false}
          tick={{ fill: c["n-500"], fontSize: 12 }}
          tickFormatter={(v: number) => formatCompact(v)}
        />
        <Tooltip
          cursor={{ stroke: c["n-400"], strokeDasharray: "3 3" }}
          content={({ active, payload, label }) =>
            active && payload?.length ? (
              <TooltipCard
                titulo={label}
                linhas={payload.map((p) => ({
                  cor: String(p.color),
                  nome: p.name === "receitas" ? "Receitas" : "Despesas",
                  valor: formatCurrency(Number(p.value)),
                }))}
              />
            ) : null
          }
        />
        <Area
          type="monotone"
          dataKey="receitas"
          stroke={c["emerald-500"]}
          strokeWidth={2.5}
          fill="url(#gradReceitas)"
          activeDot={{ r: 5, strokeWidth: 2, stroke: c.surface }}
        />
        <Area
          type="monotone"
          dataKey="despesas"
          stroke={c["brand-600"]}
          strokeWidth={2.5}
          fill="url(#gradDespesas)"
          activeDot={{ r: 5, strokeWidth: 2, stroke: c.surface }}
        />
      </AreaChart>
    </ResponsiveContainer>
  );
}
