import { AlertTriangle } from "lucide-react";
import { Badge, ProgressBar } from "@/components/ui";
import { formatCurrency, formatPercent } from "@/lib/format";
import type { ResumoFinanceiroObra as Resumo } from "@/types/api";

function Indicador({ rotulo, valor, detalhe, cor = "text-slate-900" }: { rotulo: string; valor: number; detalhe: string; cor?: string }) {
  return (
    <div className="rounded-2xl bg-slate-50 p-4">
      <p className="text-xs font-medium text-slate-500">{rotulo}</p>
      <p className={`money mt-1 text-xl font-bold ${cor}`}>{formatCurrency(valor)}</p>
      <p className="money mt-1 text-xs text-slate-500">{detalhe}</p>
    </div>
  );
}

export function ResumoFinanceiroObra({ resumo }: { resumo: Resumo }) {
  return (
    <section className="card space-y-5 p-5">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h2 className="card-title">Resumo financeiro</h2>
        {resumo.orcamentoExcedido && (
          <Badge tom="perigo">
            <AlertTriangle className="h-3.5 w-3.5" aria-hidden />
            Orçamento excedido
          </Badge>
        )}
      </div>

      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 xl:grid-cols-4">
        <Indicador
          rotulo="Orçamento previsto"
          valor={resumo.orcamentoPrevisto}
          detalhe={`Disponível: ${formatCurrency(resumo.orcamentoDisponivel)}`}
        />
        <Indicador
          rotulo="Receitas recebidas"
          valor={resumo.totalReceitasPagas}
          detalhe={`A receber: ${formatCurrency(resumo.totalReceitasPendentes)}`}
          cor="text-emerald-700"
        />
        <Indicador
          rotulo="Despesas pagas"
          valor={resumo.totalDespesasPagas}
          detalhe={`A pagar: ${formatCurrency(resumo.totalDespesasPendentes)}`}
        />
        <Indicador
          rotulo="Saldo realizado"
          valor={resumo.saldoRealizado}
          detalhe={`Projetado: ${formatCurrency(resumo.saldoProjetado)}`}
          cor={resumo.saldoRealizado >= 0 ? "text-emerald-700" : "text-rose-700"}
        />
      </div>

      <div>
        <div className="mb-1.5 flex items-center justify-between text-xs">
          <span className="font-medium text-slate-600">Consumo do orçamento</span>
          <span className="money font-semibold text-slate-900">{formatPercent(resumo.percentualOrcamentoUtilizado)}</span>
        </div>
        <ProgressBar
          value={resumo.percentualOrcamentoUtilizado}
          danger={resumo.orcamentoExcedido}
          label="Consumo do orçamento"
        />
      </div>

      {resumo.despesasPorCentroCusto.length > 0 && (
        <div className="border-t border-slate-200/80 pt-4">
          <h3 className="section-label mb-3">Despesas por centro de custo</h3>
          <ul className="grid grid-cols-1 gap-2 sm:grid-cols-2 xl:grid-cols-3">
            {resumo.despesasPorCentroCusto.map((item, i) => (
              <li
                key={item.centroCustoId ?? `sem-${i}`}
                className="flex items-center justify-between gap-2 rounded-xl border border-slate-200/80 px-3.5 py-2.5 text-sm"
              >
                <span className="truncate text-slate-700">{item.centroCustoNome}</span>
                <span className="money shrink-0 font-semibold text-slate-900">{formatCurrency(item.totalValor)}</span>
              </li>
            ))}
          </ul>
        </div>
      )}
    </section>
  );
}
