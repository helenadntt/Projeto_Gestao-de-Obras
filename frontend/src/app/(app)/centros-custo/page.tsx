"use client";

import { Pencil, Plus, Tags, Trash2 } from "lucide-react";
import { useState } from "react";
import { CentroCustoFormModal } from "@/components/centros-custo/CentroCustoFormModal";
import { Badge, EmptyState, ErrorBanner, PageHeader, Skeleton } from "@/components/ui";
import { invalidarDadosOperacionais, mensagemDeErro, useApiQuery } from "@/hooks/useApiQuery";
import { api } from "@/lib/api";
import { useAuth } from "@/providers/AuthProvider";
import type { CentroCustoResponse } from "@/types/api";

export default function CentrosCustoPage() {
  const { isAdmin } = useAuth();
  const [apenasAtivos, setApenasAtivos] = useState(false);
  const [modalAberto, setModalAberto] = useState(false);
  const [editando, setEditando] = useState<CentroCustoResponse | null>(null);
  const [erroAcao, setErroAcao] = useState<string | null>(null);
  const { data, error, loading, recarregar } = useApiQuery(
    `centros:lista:${apenasAtivos}`,
    () => api.centrosCusto.listar(apenasAtivos),
    { mensagemErro: "Não foi possível carregar os centros de custo." }
  );

  async function excluir(cc: CentroCustoResponse) {
    if (!window.confirm(`Excluir o centro de custo "${cc.nome}"?`)) return;
    setErroAcao(null);
    try {
      await api.centrosCusto.excluir(cc.id);
      invalidarDadosOperacionais();
    } catch (err) {
      setErroAcao(mensagemDeErro(err, "Erro ao excluir o centro de custo."));
    }
  }

  function abrir(cc: CentroCustoResponse | null) {
    setEditando(cc);
    setModalAberto(true);
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="Centros de Custo"
        description="Categorias usadas para classificar despesas nos relatórios e no dashboard."
        actions={
          <button type="button" onClick={() => abrir(null)} className="btn-primary">
            <Plus className="h-4 w-4" aria-hidden /> Novo Centro de Custo
          </button>
        }
      />

      <div className="flex items-center justify-between">
        <label className="inline-flex cursor-pointer items-center gap-2.5 text-sm text-slate-700">
          <input
            type="checkbox"
            checked={apenasAtivos}
            onChange={(e) => setApenasAtivos(e.target.checked)}
            className="h-4 w-4 accent-brand-600"
          />
          Mostrar apenas ativos
        </label>
        <span className="text-xs text-slate-500">{data?.length ?? 0} cadastrados</span>
      </div>

      {(error || erroAcao) && <ErrorBanner message={(erroAcao ?? error)!} onRetry={erroAcao ? undefined : recarregar} />}

      {!data ? (
        loading && <Skeleton className="h-56" />
      ) : data.length === 0 ? (
        <div className="card">
          <EmptyState icon={Tags} title="Nenhum centro de custo encontrado" />
        </div>
      ) : (
        <ul className="grid grid-cols-1 gap-3 md:grid-cols-2 xl:grid-cols-3">
          {data.map((cc) => (
            <li key={cc.id} className="card flex items-start gap-4 p-4">
              <span
                className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl ${
                  cc.ativo ? "bg-brand-50 text-brand-700" : "bg-slate-100 text-slate-400"
                }`}
              >
                <Tags className="h-5 w-5" aria-hidden />
              </span>
              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-center gap-2">
                  <p className="truncate font-semibold text-slate-900">{cc.nome}</p>
                  <Badge tom={cc.ativo ? "sucesso" : "neutro"}>{cc.ativo ? "Ativo" : "Inativo"}</Badge>
                </div>
                <p className="mt-0.5 line-clamp-2 text-sm text-slate-500">{cc.descricao || "Sem descrição"}</p>
              </div>
              <div className="flex shrink-0 gap-1.5">
                <button type="button" onClick={() => abrir(cc)} className="icon-btn" aria-label={`Editar ${cc.nome}`}>
                  <Pencil className="h-4 w-4" />
                </button>
                {isAdmin && (
                  <button type="button" onClick={() => excluir(cc)} className="icon-btn-danger" aria-label={`Excluir ${cc.nome}`}>
                    <Trash2 className="h-4 w-4" />
                  </button>
                )}
              </div>
            </li>
          ))}
        </ul>
      )}

      <CentroCustoFormModal open={modalAberto} centro={editando} onClose={() => setModalAberto(false)} />
    </div>
  );
}
