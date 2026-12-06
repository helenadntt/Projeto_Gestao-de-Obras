"use client";

import {
  AlertOctagon,
  AlertTriangle,
  ArrowDownLeft,
  ArrowRight,
  ArrowUpRight,
  Building2,
  CheckCircle2,
  PieChart,
  Plus,
  RefreshCw,
  Share2,
  Wallet,
} from "lucide-react";
import dynamic from "next/dynamic";
import Link from "next/link";
import { useState } from "react";
import { Gauge } from "@/components/charts/Gauge";
import { useResumoDashboard } from "@/components/layout/RightPanel";
import { ExportarClienteModal } from "@/components/relatorio/ExportarClienteModal";
import { Badge, EmptyState, ErrorBanner, PageHeader, ProgressBar, Skeleton, StatCard, StatusObraBadge } from "@/components/ui";
import { ALL_STATUS_OBRA, formatCurrency, formatPercent, STATUS_OBRA_LABELS, TIPO_ALERTA_LABELS } from "@/lib/format";
import { useAuth } from "@/providers/AuthProvider";
import type { DashboardResumoResponse } from "@/types/api";

// Recharts fica em um chunk separado, baixado só no Dashboard.
const FluxoCaixaChart = dynamic(() => import("@/components/charts/FluxoCaixaChart"), {
  ssr: false,
  loading: () => <Skeleton className="h-full" />,
});
const DespesasDonut = dynamic(() => import("@/components/charts/DespesasDonut"), {
  ssr: false,
  loading: () => <Skeleton className="h-[200px]" />,
});

function saudacao(): string {
  const h = new Date().getHours();
  return h < 12 ? "Bom dia" : h < 18 ? "Boa tarde" : "Boa noite";
}

export default function DashboardPage() {
  const { usuario } = useAuth();
  const { data: resumo, error, loading, recarregar } = useResumoDashboard();
  const [exportar, setExportar] = useState(false);
  const primeiroNome = usuario?.nome.split(" ")[0] ?? "";

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow={
          <span className="text-sm text-slate-500">
            {saudacao()}, <strong className="font-semibold text-slate-700">{primeiroNome}</strong> ·{" "}
            {new Date().toLocaleDateString("pt-BR", { weekday: "long", day: "numeric", month: "long" })}
          </span>
        }
        title="Visão geral"
        actions={
          <>
            <button type="button" onClick={() => setExportar(true)} className="btn-secondary">
              <Share2 className="h-4 w-4" aria-hidden />
              <span className="hidden sm:inline">Exportar para Cliente</span>
              <span className="sm:hidden">Exportar</span>
            </button>
            <button type="button" onClick={recarregar} disabled={loading} className="icon-btn h-[42px] w-[42px]" aria-label="Atualizar indicadores">
              <RefreshCw className={`h-4 w-4 ${loading ? "animate-spin" : ""}`} />
            </button>
            <Link href="/obras?nova=1" className="btn-primary">
              <Plus className="h-4 w-4" aria-hidden />
              Nova Obra
            </Link>
          </>
        }
      />

      {error && <ErrorBanner message={error} onRetry={recarregar} />}

      {!resumo ? (
        loading && <CarregandoDashboard />
      ) : resumo.totalObras === 0 ? (
        <div className="card">
          <EmptyState
            icon={Building2}
            title="Nenhuma obra cadastrada ainda"
            description="Cadastre a primeira obra para acompanhar prazo, progresso, orçamento e despesas aqui."
            action={
              <Link href="/obras?nova=1" className="btn-primary">
                <Plus className="h-4 w-4" aria-hidden /> Cadastrar obra
              </Link>
            }
          />
        </div>
      ) : (
        <Conteudo resumo={resumo} />
      )}

      <ExportarClienteModal open={exportar} onClose={() => setExportar(false)} />
    </div>
  );
}

function CarregandoDashboard() {
  return (
    <div className="space-y-6" aria-busy="true">
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 2xl:grid-cols-4">
        {Array.from({ length: 4 }).map((_, i) => (
          <Skeleton key={i} className="h-[168px]" />
        ))}
      </div>
      <div className="grid gap-6 lg:grid-cols-3">
        <Skeleton className="h-[360px] lg:col-span-2" />
        <Skeleton className="h-[360px]" />
      </div>
    </div>
  );
}

function Conteudo({ resumo }: { resumo: DashboardResumoResponse }) {
  const despesasTotais = Number(resumo.totalDespesasPagas) + Number(resumo.totalDespesasPendentes);
  const execucao = resumo.orcamentoTotalPrevisto > 0 ? (despesasTotais / Number(resumo.orcamentoTotalPrevisto)) * 100 : 0;
  const emAndamento = resumo.obrasPorStatus.EM_ANDAMENTO ?? 0;
  const saldoPositivo = resumo.saldoRealizadoGeral >= 0;
  const temFluxo = resumo.fluxoMensal.some((m) => Number(m.receitas) > 0 || Number(m.despesas) > 0);

  return (
    <>
      <section aria-label="Indicadores" className="grid grid-cols-1 gap-4 sm:grid-cols-2 2xl:grid-cols-4">
        <StatCard
          destaque
          icon={Wallet}
          label="Saldo realizado"
          value={formatCurrency(resumo.saldoRealizadoGeral)}
          hint={<>Projetado: {formatCurrency(resumo.saldoProjetadoGeral)}</>}
          badge={
            <span className="rounded-full bg-white/20 px-2.5 py-1 text-[11px] font-semibold">
              {saldoPositivo ? "Positivo" : "Negativo"}
            </span>
          }
        />
        <StatCard
          icon={ArrowDownLeft}
          label="Receitas recebidas"
          value={formatCurrency(resumo.totalReceitasPagas)}
          hint={
            <>
              A receber: <strong className="money text-emerald-700">{formatCurrency(resumo.totalReceitasPendentes)}</strong>
            </>
          }
        />
        <StatCard
          icon={ArrowUpRight}
          label="Despesas pagas"
          value={formatCurrency(resumo.totalDespesasPagas)}
          hint={
            <>
              A pagar: <strong className="money text-amber-700">{formatCurrency(resumo.totalDespesasPendentes)}</strong>
            </>
          }
        />
        <StatCard
          icon={Building2}
          label="Obras em andamento"
          value={
            <>
              {emAndamento}
              <span className="text-base font-medium text-slate-400"> / {resumo.totalObras}</span>
            </>
          }
          hint={<>Progresso médio: {formatPercent(resumo.progressoMedioObras)}</>}
          badge={
            resumo.alertasObras.length > 0 ? (
              <Badge tom="alerta">
                <AlertTriangle className="h-3 w-3" aria-hidden /> {resumo.alertasObras.length}
              </Badge>
            ) : (
              <Badge tom="sucesso">Em dia</Badge>
            )
          }
        />
      </section>

      <section className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        <div className="card p-5 lg:col-span-2">
          <div className="flex flex-wrap items-start justify-between gap-3">
            <div>
              <h2 className="card-title">Fluxo de caixa</h2>
              <p className="text-xs text-slate-500">Receitas x despesas por competência · últimos 6 meses</p>
            </div>
            <div className="flex items-center gap-4 text-xs text-slate-500">
              <span className="flex items-center gap-1.5">
                <span className="h-2.5 w-2.5 rounded-full bg-emerald-500" aria-hidden /> Receitas
              </span>
              <span className="flex items-center gap-1.5">
                <span className="h-2.5 w-2.5 rounded-full bg-brand-600" aria-hidden /> Despesas
              </span>
            </div>
          </div>
          <div className="mt-4 h-[280px]">
            {temFluxo ? (
              <FluxoCaixaChart dados={resumo.fluxoMensal} />
            ) : (
              <EmptyState icon={Wallet} title="Sem movimentação nos últimos 6 meses" description="Os lançamentos aparecerão aqui." />
            )}
          </div>
        </div>

        <div className="card flex flex-col p-5">
          <h2 className="card-title">Execução do orçamento</h2>
          <p className="text-xs text-slate-500">Despesas (pagas + pendentes) sobre o orçamento total</p>
          <div className="relative mt-4 flex flex-1 flex-col items-center justify-center">
            <Gauge valor={execucao} rotulo="Execução do orçamento" />
            <div className="-mt-12 text-center">
              <p className="money text-3xl font-bold text-slate-900">{formatPercent(execucao)}</p>
              <p className="text-xs text-slate-500">de {formatCurrency(resumo.orcamentoTotalPrevisto)}</p>
            </div>
          </div>
          <div className="mt-5 space-y-3 border-t border-slate-200/80 pt-4">
            {ALL_STATUS_OBRA.map((st) => {
              const qtd = resumo.obrasPorStatus[st] ?? 0;
              if (qtd === 0) return null;
              return (
                <div key={st} className="flex items-center justify-between text-sm">
                  <StatusObraBadge status={st} />
                  <span className="font-semibold text-slate-900">
                    {qtd} <span className="font-normal text-slate-400">{qtd === 1 ? "obra" : "obras"}</span>
                  </span>
                </div>
              );
            })}
          </div>
        </div>
      </section>

      <section className="grid grid-cols-1 gap-6 lg:grid-cols-5">
        <div className="card p-5 lg:col-span-3">
          <div className="mb-5 flex items-start justify-between gap-3">
            <div>
              <h2 className="card-title">Despesas por centro de custo</h2>
              <p className="text-xs text-slate-500">Pagas + pendentes, sem lançamentos cancelados</p>
            </div>
            <Link href="/financeiro?tipo=DESPESA" className="text-xs font-semibold text-brand-700 hover:underline">
              Ver extrato
            </Link>
          </div>
          {resumo.despesasPorCentroCusto.length === 0 ? (
            <EmptyState icon={PieChart} title="Nenhuma despesa registrada" />
          ) : (
            <DespesasDonut itens={resumo.despesasPorCentroCusto} />
          )}
        </div>

        <div className="card overflow-hidden lg:col-span-2">
          <div className="card-header">
            <h2 className="card-title">Alertas de prazo e orçamento</h2>
            <Badge tom={resumo.alertasObras.length ? "alerta" : "sucesso"}>{resumo.alertasObras.length}</Badge>
          </div>
          {resumo.alertasObras.length === 0 ? (
            <EmptyState icon={CheckCircle2} title="Tudo em dia" description="Nenhuma obra com atraso ou orçamento em risco." />
          ) : (
            <ul className="max-h-[360px] divide-y divide-slate-100 overflow-y-auto scrollbar-thin">
              {resumo.alertasObras.map((a) => {
                const critico = a.severidade === "CRITICO";
                const Icon = critico ? AlertOctagon : AlertTriangle;
                return (
                  <li key={a.obraId}>
                    <Link href={`/obras/${a.obraId}`} className="flex items-center gap-3 px-5 py-3.5 transition hover:bg-slate-50">
                      <span
                        className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-xl ${
                          critico ? "bg-rose-50 text-rose-600" : "bg-amber-50 text-amber-600"
                        }`}
                      >
                        <Icon className="h-4 w-4" aria-hidden />
                      </span>
                      <span className="min-w-0 flex-1">
                        <span className="block truncate text-sm font-semibold text-slate-900">{a.obraNome}</span>
                        <span className="mt-1 flex flex-wrap gap-1">
                          {a.tipos.map((t) => (
                            <Badge key={t} tom={critico ? "perigo" : "alerta"} className="text-[11px]">
                              {TIPO_ALERTA_LABELS[t]}
                            </Badge>
                          ))}
                        </span>
                      </span>
                      <span className="hidden text-right sm:block">
                        <span className="block text-[11px] text-slate-400">Orçamento</span>
                        <span className="money text-sm font-semibold text-slate-900">
                          {formatPercent(a.percentualOrcamentoUtilizado)}
                        </span>
                      </span>
                      <ArrowRight className="h-4 w-4 shrink-0 text-slate-300" aria-hidden />
                    </Link>
                  </li>
                );
              })}
            </ul>
          )}
        </div>
      </section>

      <section className="card p-5">
        <h2 className="card-title">Obras por status</h2>
        <div className="mt-4 grid grid-cols-1 gap-x-8 gap-y-4 sm:grid-cols-2 lg:grid-cols-5">
          {ALL_STATUS_OBRA.map((st) => {
            const qtd = resumo.obrasPorStatus[st] ?? 0;
            const pct = resumo.totalObras > 0 ? (qtd / resumo.totalObras) * 100 : 0;
            return (
              <div key={st}>
                <div className="mb-1.5 flex items-center justify-between text-xs">
                  <span className="font-medium text-slate-600">{STATUS_OBRA_LABELS[st]}</span>
                  <span className="font-semibold text-slate-900">{qtd}</span>
                </div>
                <ProgressBar value={pct} label={`${STATUS_OBRA_LABELS[st]}: ${qtd}`} />
              </div>
            );
          })}
        </div>
      </section>
    </>
  );
}
