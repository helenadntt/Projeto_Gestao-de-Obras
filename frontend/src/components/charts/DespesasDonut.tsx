"use client";

import { Cell, Pie, PieChart, ResponsiveContainer, Tooltip } from "recharts";
import { formatCurrency, formatCurrencyCompact } from "@/lib/format";
import type { GastoPorCentroCusto } from "@/types/api";
import { TooltipCard } from "./TooltipCard";
import { serieCategorica, useCoresTema } from "./useCoresTema";

const MAX_FATIAS = 5;

/** Rosca de despesas por centro de custo; categorias além das 5 maiores viram "Outros". */
export default function DespesasDonut({ itens }: { itens: GastoPorCentroCusto[] }) {
  const c = useCoresTema();
  const ordenados = [...itens].sort((a, b) => Number(b.totalValor) - Number(a.totalValor));
  const principais = ordenados.slice(0, MAX_FATIAS).map((i) => ({ nome: i.centroCustoNome, valor: Number(i.totalValor) }));
  const resto = ordenados.slice(MAX_FATIAS).reduce((s, i) => s + Number(i.totalValor), 0);
  const fatias = resto > 0 ? [...principais, { nome: "Outros", valor: resto }] : principais;
  const total = fatias.reduce((s, f) => s + f.valor, 0);
  const cores = c ? serieCategorica(c) : [];

  return (
    <div className="grid items-center gap-6 sm:grid-cols-[200px_1fr] lg:grid-cols-1 2xl:grid-cols-[200px_1fr]">
      <div className="relative mx-auto h-[200px] w-[200px]">
        {c && (
          <ResponsiveContainer width="100%" height="100%">
            <PieChart>
              <Pie
                data={fatias}
                dataKey="valor"
                nameKey="nome"
                innerRadius={66}
                outerRadius={96}
                paddingAngle={2}
                cornerRadius={6}
                stroke="none"
                isAnimationActive
              >
                {fatias.map((f, i) => (
                  <Cell key={f.nome} fill={cores[i % cores.length]} />
                ))}
              </Pie>
              <Tooltip
                content={({ active, payload }) =>
                  active && payload?.length ? (
                    <TooltipCard
                      titulo={String(payload[0].name)}
                      linhas={[
                        {
                          cor: String(payload[0].payload?.fill ?? cores[0]),
                          nome: `${((Number(payload[0].value) / total) * 100).toFixed(1)}% do total`,
                          valor: formatCurrency(Number(payload[0].value)),
                        },
                      ]}
                    />
                  ) : null
                }
              />
            </PieChart>
          </ResponsiveContainer>
        )}
        <div className="pointer-events-none absolute inset-0 flex flex-col items-center justify-center">
          <span className="money text-xl font-bold text-slate-900">{formatCurrencyCompact(total)}</span>
          <span className="text-xs text-slate-500">em despesas</span>
        </div>
      </div>

      <ul className="space-y-2.5">
        {fatias.map((f, i) => (
          <li key={f.nome} className="flex items-center gap-3 text-sm">
            <span className="h-2.5 w-2.5 shrink-0 rounded-full" style={{ background: cores[i % cores.length] }} aria-hidden />
            <span className="min-w-0 flex-1 truncate text-slate-600" title={f.nome}>
              {f.nome}
            </span>
            <span className="money shrink-0 font-semibold text-slate-900">{formatCurrency(f.valor)}</span>
            <span className="money w-10 shrink-0 text-right text-xs text-slate-400">
              {total ? ((f.valor / total) * 100).toFixed(0) : 0}%
            </span>
          </li>
        ))}
      </ul>
    </div>
  );
}
