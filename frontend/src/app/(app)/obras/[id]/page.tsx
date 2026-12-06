"use client";

import { AlertTriangle, ArrowLeft, Calendar, Clock, MapPin, Pencil, Plus, Receipt, Share2, Trash2, User } from "lucide-react";
import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { useState } from "react";
import { NotaFiscalUploadModal } from "@/components/documentos/NotaFiscalUploadModal";
import { RegistrarLancamentoDocModal } from "@/components/documentos/RegistrarLancamentoDocModal";
import { LancamentoFormModal } from "@/components/financeiro/LancamentoFormModal";
import { LancamentosTabela } from "@/components/financeiro/LancamentosTabela";
import { AndamentoForm } from "@/components/obras/detalhe/AndamentoForm";
import { DocumentosObra } from "@/components/obras/detalhe/DocumentosObra";
import { ResumoFinanceiroObra } from "@/components/obras/detalhe/ResumoFinanceiroObra";
import { ObraFormModal } from "@/components/obras/ObraFormModal";
import { ExportarClienteModal } from "@/components/relatorio/ExportarClienteModal";
import { Badge, EmptyState, ErrorBanner, ProgressBar, Skeleton, StatusObraBadge } from "@/components/ui";
import { invalidarDadosOperacionais, mensagemDeErro, useApiQuery } from "@/hooks/useApiQuery";
import { api } from "@/lib/api";
import { formatDate } from "@/lib/format";
import { useAuth } from "@/providers/AuthProvider";
import type { DocumentoObraResponse, LancamentoResponse } from "@/types/api";

type ModalAberto = "editar" | "lancamento" | "nota" | "exportar" | null;

export default function ObraDetalhePage() {
  const params = useParams<{ id: string }>();
  const obraId = Number(params.id);
  const valido = Number.isInteger(obraId) && obraId > 0;
  const router = useRouter();
  const { isAdmin } = useAuth();

  const detalhe = useApiQuery(valido ? `obras:detalhe:${obraId}` : null, () => api.obras.buscarPorId(obraId), {
    mensagemErro: "Não foi possível carregar a obra.",
  });
  const lancamentos = useApiQuery(valido ? `lancamentos:obra:${obraId}` : null, () =>
    api.obras.listarLancamentos(obraId, { size: 50 })
  );
  const documentos = useApiQuery(valido ? `documentos:obra:${obraId}` : null, () => api.documentos.listarPorObra(obraId));
  const centros = useApiQuery("centros:todos", () => api.centrosCusto.listar(false));

  const [modal, setModal] = useState<ModalAberto>(null);
  const [lancamentoEditado, setLancamentoEditado] = useState<LancamentoResponse | null>(null);
  const [docParaLancar, setDocParaLancar] = useState<DocumentoObraResponse | null>(null);
  const [erro, setErro] = useState<string | null>(null);

  async function excluirObra() {
    if (!detalhe.data) return;
    if (!window.confirm(`Excluir a obra "${detalhe.data.obra.nome}"? Obras com lançamentos não podem ser excluídas (use o status Cancelada).`)) return;
    try {
      await api.obras.excluir(obraId);
      invalidarDadosOperacionais();
      router.push("/obras");
    } catch (err) {
      setErro(mensagemDeErro(err, "Erro ao excluir a obra."));
    }
  }

  if (!detalhe.data) {
    return (
      <div className="space-y-6">
        <Link href="/obras" className="btn-ghost -ml-3 w-fit">
          <ArrowLeft className="h-4 w-4" aria-hidden /> Obras
        </Link>
        {detalhe.error ? (
          <ErrorBanner message={detalhe.error} onRetry={detalhe.recarregar} />
        ) : !valido ? (
          <ErrorBanner message="Obra inválida." />
        ) : (
          <div className="space-y-6" aria-busy="true">
            <Skeleton className="h-24" />
            <div className="grid gap-6 lg:grid-cols-3">
              <Skeleton className="h-64 lg:col-span-2" />
              <Skeleton className="h-64" />
            </div>
          </div>
        )}
      </div>
    );
  }

  const { obra, diasRestantes, resumoFinanceiro } = detalhe.data;
  const centrosCusto = centros.data ?? [];
  const prazo = obra.dataConclusao
    ? `Concluída em ${formatDate(obra.dataConclusao)}`
    : diasRestantes >= 0
      ? `${diasRestantes} dias restantes`
      : `${Math.abs(diasRestantes)} dias de atraso`;

  return (
    <div className="space-y-6">
      <div className="space-y-4">
        <Link href="/obras" className="btn-ghost -ml-3 w-fit py-1.5">
          <ArrowLeft className="h-4 w-4" aria-hidden /> Obras
        </Link>
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div className="min-w-0 space-y-2">
            <div className="flex flex-wrap items-center gap-2.5">
              <h1 className="text-2xl font-bold tracking-tight text-slate-900 sm:text-[28px]">{obra.nome}</h1>
              <StatusObraBadge status={obra.status} />
              {obra.atrasada && (
                <Badge tom="perigo">
                  <AlertTriangle className="h-3.5 w-3.5" aria-hidden /> Atrasada
                </Badge>
              )}
            </div>
            {obra.descricao && <p className="max-w-3xl text-sm text-slate-500">{obra.descricao}</p>}
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <button type="button" onClick={() => setModal("exportar")} className="btn-secondary">
              <Share2 className="h-4 w-4" aria-hidden /> Exportar para Cliente
            </button>
            <button type="button" onClick={() => setModal("editar")} className="btn-secondary">
              <Pencil className="h-4 w-4" aria-hidden /> Editar
            </button>
            {isAdmin && (
              <button type="button" onClick={excluirObra} className="btn-danger">
                <Trash2 className="h-4 w-4" aria-hidden /> Excluir
              </button>
            )}
          </div>
        </div>
      </div>

      {erro && <ErrorBanner message={erro} />}

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        <section className="card p-5 lg:col-span-2">
          <div className="flex flex-wrap items-end justify-between gap-4">
            <div>
              <p className="section-label">Progresso físico</p>
              <p className="money mt-1 text-4xl font-bold tracking-tight text-slate-900">{obra.progressoPercentual}%</p>
            </div>
            <p className={`flex items-center gap-1.5 text-sm font-medium ${obra.atrasada ? "text-rose-700" : "text-slate-600"}`}>
              <Clock className="h-4 w-4" aria-hidden /> {prazo}
            </p>
          </div>
          <ProgressBar value={obra.progressoPercentual} className="mt-3 h-3" label="Progresso físico" />

          <dl className="mt-6 grid grid-cols-1 gap-4 text-sm sm:grid-cols-2">
            {[
              { icon: User, rotulo: "Cliente", valor: obra.cliente || "Não informado" },
              { icon: User, rotulo: "Responsável técnico", valor: obra.responsavel },
              { icon: MapPin, rotulo: "Endereço", valor: obra.endereco, largo: true },
              {
                icon: Calendar,
                rotulo: "Período previsto",
                valor: `${formatDate(obra.dataInicio)} até ${formatDate(obra.previsaoFim)}`,
              },
            ].map(({ icon: Icon, rotulo, valor, largo }) => (
              <div key={rotulo} className={`flex gap-3 ${largo ? "sm:col-span-2" : ""}`}>
                <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-slate-100 text-slate-500">
                  <Icon className="h-4 w-4" aria-hidden />
                </span>
                <div className="min-w-0">
                  <dt className="text-xs text-slate-500">{rotulo}</dt>
                  <dd className="font-medium text-slate-900">{valor}</dd>
                </div>
              </div>
            ))}
          </dl>
        </section>

        <AndamentoForm obra={obra} onErro={setErro} />
      </div>

      <ResumoFinanceiroObra resumo={resumoFinanceiro} />

      <section className="card overflow-hidden">
        <div className="card-header">
          <div className="flex items-center gap-2">
            <h2 className="card-title">Lançamentos da obra</h2>
            <Badge>{lancamentos.data?.page.totalElements ?? 0}</Badge>
          </div>
          <button
            type="button"
            onClick={() => {
              setLancamentoEditado(null);
              setModal("lancamento");
            }}
            disabled={obra.status === "CANCELADA"}
            title={obra.status === "CANCELADA" ? "Obras canceladas não aceitam lançamentos" : undefined}
            className="btn-primary btn-sm"
          >
            <Plus className="h-4 w-4" aria-hidden /> Novo Lançamento
          </button>
        </div>
        {lancamentos.error ? (
          <div className="p-5">
            <ErrorBanner message={lancamentos.error} onRetry={lancamentos.recarregar} />
          </div>
        ) : !lancamentos.data ? (
          <Skeleton className="m-5 h-32" />
        ) : lancamentos.data.content.length === 0 ? (
          <EmptyState icon={Receipt} title="Nenhum lançamento nesta obra" description="Registre receitas e despesas ou importe uma nota fiscal." />
        ) : (
          <LancamentosTabela
            itens={lancamentos.data.content}
            onEditar={(l) => {
              setLancamentoEditado(l);
              setModal("lancamento");
            }}
            onErro={setErro}
          />
        )}
      </section>

      <DocumentosObra
        obraId={obraId}
        documentos={documentos.data ?? []}
        onImportar={() => setModal("nota")}
        onLancar={setDocParaLancar}
        onErro={setErro}
      />

      <ObraFormModal open={modal === "editar"} obra={obra} onClose={() => setModal(null)} onSaved={() => undefined} />
      <LancamentoFormModal
        open={modal === "lancamento"}
        lancamento={lancamentoEditado}
        fixedObraId={obraId}
        obras={[obra]}
        centrosCusto={centrosCusto}
        onClose={() => setModal(null)}
        onSaved={() => undefined}
      />
      <NotaFiscalUploadModal
        open={modal === "nota"}
        obraId={obraId}
        obraNome={obra.nome}
        centrosCusto={centrosCusto}
        onClose={() => setModal(null)}
        onImported={() => undefined}
      />
      <RegistrarLancamentoDocModal
        open={docParaLancar !== null}
        documento={docParaLancar}
        centrosCusto={centrosCusto}
        onClose={() => setDocParaLancar(null)}
        onSaved={() => undefined}
      />
      <ExportarClienteModal open={modal === "exportar"} fixedObraId={obraId} onClose={() => setModal(null)} />
    </div>
  );
}
