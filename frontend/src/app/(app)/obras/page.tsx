"use client";

import { AlertTriangle, Building2, Calendar, MapPin, Pencil, Plus, Search, Trash2, User } from "lucide-react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { Suspense, useEffect, useState } from "react";
import { ObraFormModal } from "@/components/obras/ObraFormModal";
import { EmptyState, ErrorBanner, PageHeader, Pagination, ProgressBar, Skeleton, StatusObraBadge } from "@/components/ui";
import { useDebounce } from "@/hooks/useDebounce";
import { invalidarDadosOperacionais, mensagemDeErro, useApiQuery } from "@/hooks/useApiQuery";
import { api } from "@/lib/api";
import { ALL_STATUS_OBRA, formatCurrency, formatDate, STATUS_OBRA_LABELS } from "@/lib/format";
import { useAuth } from "@/providers/AuthProvider";
import type { ObraResponse, StatusObra } from "@/types/api";

const POR_PAGINA = 9;

function ObrasConteudo() {
  const { isAdmin } = useAuth();
  const router = useRouter();
  const params = useSearchParams();
  const [status, setStatus] = useState<StatusObra | "">("");
  const [busca, setBusca] = useState("");
  const buscaAtrasada = useDebounce(busca.trim());
  const [page, setPage] = useState(0);
  const [modalAberto, setModalAberto] = useState(false);
  const [editando, setEditando] = useState<ObraResponse | null>(null);
  const [erroAcao, setErroAcao] = useState<string | null>(null);

  const { data, error, loading, recarregar } = useApiQuery(
    `obras:lista:${status}:${buscaAtrasada}:${page}`,
    () => api.obras.listar({ status, busca: buscaAtrasada || undefined, page, size: POR_PAGINA }),
    { mensagemErro: "Não foi possível carregar as obras." }
  );

  // Atalho "Nova Obra" vindo do Dashboard.
  useEffect(() => {
    if (params.get("nova") === "1") {
      setEditando(null);
      setModalAberto(true);
      router.replace("/obras");
    }
  }, [params, router]);

  async function excluir(obra: ObraResponse) {
    if (!window.confirm(`Excluir a obra "${obra.nome}"? Obras com lançamentos não podem ser excluídas (use o status Cancelada).`)) return;
    setErroAcao(null);
    try {
      await api.obras.excluir(obra.id);
      invalidarDadosOperacionais();
    } catch (err) {
      setErroAcao(mensagemDeErro(err, "Erro ao excluir a obra."));
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="Obras"
        description="Cadastre projetos e acompanhe prazos, progresso físico e orçamento."
        actions={
          <button
            type="button"
            onClick={() => {
              setEditando(null);
              setModalAberto(true);
            }}
            className="btn-primary"
          >
            <Plus className="h-4 w-4" aria-hidden />
            Nova Obra
          </button>
        }
      />

      <div className="flex flex-col gap-3 2xl:flex-row">
        <div className="relative min-w-[220px] flex-1">
          <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" aria-hidden />
          <input
            type="search"
            value={busca}
            onChange={(e) => {
              setBusca(e.target.value);
              setPage(0);
            }}
            placeholder="Buscar por obra, cliente ou responsável…"
            aria-label="Buscar obras"
            className="input-field pl-10"
          />
        </div>
        <div className="flex min-w-0 gap-2 overflow-x-auto scrollbar-none" role="group" aria-label="Filtrar por status">
          {(["", ...ALL_STATUS_OBRA] as const).map((s) => (
            <button
              key={s || "todos"}
              type="button"
              aria-pressed={status === s}
              onClick={() => {
                setStatus(s);
                setPage(0);
              }}
              className={`whitespace-nowrap rounded-xl border px-3.5 py-2 text-sm font-medium transition ${
                status === s
                  ? "border-brand-600 bg-brand-600 text-brand-fg"
                  : "border-slate-200 bg-surface text-slate-600 hover:bg-slate-100"
              }`}
            >
              {s ? STATUS_OBRA_LABELS[s] : "Todas"}
            </button>
          ))}
        </div>
      </div>

      {(error || erroAcao) && <ErrorBanner message={(erroAcao ?? error)!} onRetry={erroAcao ? undefined : recarregar} />}

      {!data ? (
        loading && (
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2 2xl:grid-cols-3">
            {Array.from({ length: 6 }).map((_, i) => (
              <Skeleton key={i} className="h-[268px]" />
            ))}
          </div>
        )
      ) : data.content.length === 0 ? (
        <div className="card">
          <EmptyState
            icon={Building2}
            title="Nenhuma obra encontrada"
            description={busca || status ? "Ajuste a busca ou os filtros." : "Cadastre a primeira obra para começar."}
          />
        </div>
      ) : (
        <>
          <ul className="grid grid-cols-1 gap-4 md:grid-cols-2 2xl:grid-cols-3">
            {data.content.map((obra) => (
              <li key={obra.id} className="card group relative flex flex-col p-5 transition hover:-translate-y-0.5 hover:shadow-float">
                <div className="flex items-start justify-between gap-3">
                  <div className="min-w-0">
                    <Link
                      href={`/obras/${obra.id}`}
                      className="line-clamp-2 text-base font-semibold text-slate-900 after:absolute after:inset-0 hover:text-brand-700"
                    >
                      {obra.nome}
                    </Link>
                    <p className="mt-0.5 truncate text-xs text-slate-500">{obra.cliente || "Cliente não informado"}</p>
                  </div>
                  <StatusObraBadge status={obra.status} />
                </div>

                <dl className="mt-4 space-y-1.5 text-xs text-slate-600">
                  <div className="flex items-center gap-2">
                    <User className="h-3.5 w-3.5 shrink-0 text-slate-400" aria-hidden />
                    <dt className="sr-only">Responsável</dt>
                    <dd className="truncate">{obra.responsavel}</dd>
                  </div>
                  <div className="flex items-center gap-2">
                    <MapPin className="h-3.5 w-3.5 shrink-0 text-slate-400" aria-hidden />
                    <dt className="sr-only">Endereço</dt>
                    <dd className="truncate">{obra.endereco}</dd>
                  </div>
                  <div className="flex items-center gap-2">
                    <Calendar className="h-3.5 w-3.5 shrink-0 text-slate-400" aria-hidden />
                    <dt className="sr-only">Período</dt>
                    <dd>
                      {formatDate(obra.dataInicio)} → {formatDate(obra.previsaoFim)}
                    </dd>
                  </div>
                </dl>

                <div className="mt-4">
                  <div className="mb-1.5 flex items-center justify-between text-xs">
                    <span className="text-slate-500">Progresso físico</span>
                    <span className="font-semibold text-slate-900">{obra.progressoPercentual}%</span>
                  </div>
                  <ProgressBar value={obra.progressoPercentual} label={`Progresso de ${obra.nome}`} />
                </div>

                {obra.atrasada && (
                  <p className="mt-3 inline-flex w-fit items-center gap-1.5 rounded-lg bg-rose-50 px-2 py-1 text-xs font-medium text-rose-700">
                    <AlertTriangle className="h-3.5 w-3.5" aria-hidden />
                    Prazo previsto vencido
                  </p>
                )}

                <div className="flex-1" />
                <div className="mt-4 flex items-end justify-between border-t border-slate-100 pt-4">
                  <div>
                    <p className="section-label">Orçamento</p>
                    <p className="money text-base font-bold text-slate-900">{formatCurrency(obra.orcamentoPrevisto)}</p>
                  </div>
                  {/* z-10 mantém os botões clicáveis acima do link que cobre o cartão */}
                  <div className="relative z-10 flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() => {
                        setEditando(obra);
                        setModalAberto(true);
                      }}
                      className="icon-btn"
                      aria-label={`Editar ${obra.nome}`}
                    >
                      <Pencil className="h-4 w-4" />
                    </button>
                    {isAdmin && (
                      <button type="button" onClick={() => excluir(obra)} className="icon-btn-danger" aria-label={`Excluir ${obra.nome}`}>
                        <Trash2 className="h-4 w-4" />
                      </button>
                    )}
                  </div>
                </div>
              </li>
            ))}
          </ul>
          <div className="card">
            <Pagination page={data.page} onPageChange={setPage} />
          </div>
        </>
      )}

      <ObraFormModal open={modalAberto} obra={editando} onClose={() => setModalAberto(false)} onSaved={() => undefined} />
    </div>
  );
}

export default function ObrasPage() {
  return (
    <Suspense>
      <ObrasConteudo />
    </Suspense>
  );
}
