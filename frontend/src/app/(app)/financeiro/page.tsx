"use client";

import { Plus, Receipt, RotateCcw, SlidersHorizontal } from "lucide-react";
import { useSearchParams } from "next/navigation";
import { Suspense, useState } from "react";
import { LancamentoFormModal } from "@/components/financeiro/LancamentoFormModal";
import { LancamentosTabela } from "@/components/financeiro/LancamentosTabela";
import { EmptyState, ErrorBanner, PageHeader, Pagination, Skeleton } from "@/components/ui";
import { useApiQuery } from "@/hooks/useApiQuery";
import { api, type FiltroLancamentos } from "@/lib/api";
import type { LancamentoResponse, StatusPagamento, TipoLancamento } from "@/types/api";

const FILTROS_VAZIOS: FiltroLancamentos = {
  obraId: "",
  centroCustoId: "",
  tipo: "",
  statusPagamento: "",
  dataInicio: "",
  dataFim: "",
};

function FinanceiroConteudo() {
  const params = useSearchParams();
  const tipoInicial = params.get("tipo");
  const [filtros, setFiltros] = useState<FiltroLancamentos>({
    ...FILTROS_VAZIOS,
    tipo: tipoInicial === "RECEITA" || tipoInicial === "DESPESA" ? tipoInicial : "",
  });
  const [page, setPage] = useState(0);
  const [filtrosAbertos, setFiltrosAbertos] = useState(false);
  const [modalAberto, setModalAberto] = useState(false);
  const [editando, setEditando] = useState<LancamentoResponse | null>(null);
  const [erroAcao, setErroAcao] = useState<string | null>(null);

  const obras = useApiQuery("obras:opcoes", () => api.obras.listar({ size: 100 }));
  const centros = useApiQuery("centros:todos", () => api.centrosCusto.listar(false));
  const lista = useApiQuery(
    `lancamentos:lista:${JSON.stringify(filtros)}:${page}`,
    () => api.lancamentos.listar({ ...filtros, page, size: 15 }),
    { mensagemErro: "Não foi possível carregar os lançamentos." }
  );

  const opcoesObras = obras.data?.content ?? [];
  const filtrosAtivos = Object.values(filtros).filter(Boolean).length;

  function atualizar<K extends keyof FiltroLancamentos>(campo: K, valor: FiltroLancamentos[K]) {
    setFiltros((f) => ({ ...f, [campo]: valor }));
    setPage(0);
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="Financeiro"
        description="Receitas, despesas e pagamentos de todas as obras."
        actions={
          <button
            type="button"
            onClick={() => {
              setEditando(null);
              setModalAberto(true);
            }}
            disabled={opcoesObras.length === 0}
            title={opcoesObras.length === 0 ? "Cadastre uma obra antes de registrar lançamentos" : undefined}
            className="btn-primary"
          >
            <Plus className="h-4 w-4" aria-hidden />
            Novo Lançamento
          </button>
        }
      />

      <div className="card p-4">
        <div className="flex flex-wrap items-center gap-2">
          <div className="flex rounded-xl bg-slate-100 p-1" role="group" aria-label="Tipo de lançamento">
            {(
              [
                ["", "Todos"],
                ["RECEITA", "Receitas"],
                ["DESPESA", "Despesas"],
              ] as [TipoLancamento | "", string][]
            ).map(([valor, rotulo]) => (
              <button
                key={rotulo}
                type="button"
                aria-pressed={filtros.tipo === valor}
                onClick={() => atualizar("tipo", valor)}
                className={`rounded-lg px-3.5 py-1.5 text-sm font-medium transition ${
                  filtros.tipo === valor ? "bg-surface text-slate-900 shadow-sm" : "text-slate-500 hover:text-slate-800"
                }`}
              >
                {rotulo}
              </button>
            ))}
          </div>
          <button
            type="button"
            onClick={() => setFiltrosAbertos((v) => !v)}
            aria-expanded={filtrosAbertos}
            className="btn-secondary btn-sm ml-auto sm:ml-0"
          >
            <SlidersHorizontal className="h-4 w-4" aria-hidden />
            Filtros{filtrosAtivos > (filtros.tipo ? 1 : 0) ? ` (${filtrosAtivos - (filtros.tipo ? 1 : 0)})` : ""}
          </button>
          {filtrosAtivos > 0 && (
            <button
              type="button"
              onClick={() => {
                setFiltros(FILTROS_VAZIOS);
                setPage(0);
              }}
              className="btn-ghost btn-sm"
            >
              <RotateCcw className="h-3.5 w-3.5" aria-hidden />
              Limpar
            </button>
          )}
        </div>

        {filtrosAbertos && (
          <div className="mt-4 grid grid-cols-1 gap-3 border-t border-slate-200/80 pt-4 sm:grid-cols-2 lg:grid-cols-5">
            <div>
              <label htmlFor="f-obra" className="label-field">
                Obra
              </label>
              <select
                id="f-obra"
                value={filtros.obraId}
                onChange={(e) => atualizar("obraId", e.target.value ? Number(e.target.value) : "")}
                className="input-field"
              >
                <option value="">Todas as obras</option>
                {opcoesObras.map((o) => (
                  <option key={o.id} value={o.id}>
                    {o.nome}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label htmlFor="f-centro" className="label-field">
                Centro de custo
              </label>
              <select
                id="f-centro"
                value={filtros.centroCustoId}
                onChange={(e) => atualizar("centroCustoId", e.target.value ? Number(e.target.value) : "")}
                className="input-field"
              >
                <option value="">Todos centros de custo</option>
                {(centros.data ?? []).map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.nome}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label htmlFor="f-status" className="label-field">
                Status
              </label>
              <select
                id="f-status"
                value={filtros.statusPagamento}
                onChange={(e) => atualizar("statusPagamento", e.target.value as StatusPagamento | "")}
                className="input-field"
              >
                <option value="">Todos status</option>
                <option value="PENDENTE">Pendente</option>
                <option value="PAGO">Pago</option>
                <option value="CANCELADO">Cancelado</option>
              </select>
            </div>
            <div>
              <label htmlFor="f-inicio" className="label-field">
                Competência de
              </label>
              <input
                id="f-inicio"
                type="date"
                value={filtros.dataInicio}
                onChange={(e) => atualizar("dataInicio", e.target.value)}
                className="input-field"
              />
            </div>
            <div>
              <label htmlFor="f-fim" className="label-field">
                Até
              </label>
              <input
                id="f-fim"
                type="date"
                value={filtros.dataFim}
                onChange={(e) => atualizar("dataFim", e.target.value)}
                className="input-field"
              />
            </div>
          </div>
        )}
      </div>

      {(lista.error || erroAcao) && (
        <ErrorBanner message={(erroAcao ?? lista.error)!} onRetry={erroAcao ? () => setErroAcao(null) : lista.recarregar} />
      )}

      <div className="card overflow-hidden">
        {!lista.data ? (
          lista.loading && <Skeleton className="m-5 h-56" />
        ) : lista.data.content.length === 0 ? (
          <EmptyState icon={Receipt} title="Nenhum lançamento encontrado" description="Ajuste os filtros ou registre um novo lançamento." />
        ) : (
          <>
            <LancamentosTabela
              itens={lista.data.content}
              mostrarObra
              onEditar={(l) => {
                setEditando(l);
                setModalAberto(true);
              }}
              onErro={setErroAcao}
            />
            <Pagination page={lista.data.page} onPageChange={setPage} />
          </>
        )}
      </div>

      <LancamentoFormModal
        open={modalAberto}
        lancamento={editando}
        obras={opcoesObras}
        centrosCusto={centros.data ?? []}
        onClose={() => setModalAberto(false)}
        onSaved={() => undefined}
      />
    </div>
  );
}

export default function FinanceiroPage() {
  return (
    <Suspense>
      <FinanceiroConteudo />
    </Suspense>
  );
}
