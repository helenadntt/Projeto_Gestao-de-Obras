"use client";

import { Camera, Download, FileArchive, FileText, ReceiptText, Trash2 } from "lucide-react";
import { AsyncButton, Badge, EmptyState } from "@/components/ui";
import { invalidarDadosOperacionais, mensagemDeErro } from "@/hooks/useApiQuery";
import { api } from "@/lib/api";
import { formatCurrency, formatDate } from "@/lib/format";
import type { DocumentoObraResponse } from "@/types/api";

const FORMATOS = ["PDF", "JPG", "PNG"] as const;

export function DocumentosObra({
  obraId,
  documentos,
  onImportar,
  onLancar,
  onErro,
}: {
  obraId: number;
  documentos: DocumentoObraResponse[];
  onImportar: () => void;
  onLancar: (doc: DocumentoObraResponse) => void;
  onErro: (m: string) => void;
}) {
  async function excluir(doc: DocumentoObraResponse) {
    if (!window.confirm(`Excluir o documento "${doc.nomeOriginal}"?`)) return;
    try {
      await api.documentos.excluir(doc.id);
      invalidarDadosOperacionais();
    } catch (err) {
      onErro(mensagemDeErro(err, "Erro ao excluir o documento."));
    }
  }

  return (
    <section className="card overflow-hidden">
      <div className="card-header">
        <div className="flex items-center gap-2">
          <FileText className="h-5 w-5 text-brand-700" aria-hidden />
          <h2 className="card-title">Notas Fiscais &amp; Documentos</h2>
          <Badge>{documentos.length}</Badge>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          {documentos.length > 0 && (
            <AsyncButton onClick={() => api.documentos.baixarPacote(obraId, "PDF")} onError={onErro}>
              <FileArchive className="h-4 w-4" aria-hidden />
              Baixar ZIP
            </AsyncButton>
          )}
          <button type="button" onClick={onImportar} className="btn-primary btn-sm">
            <span className="sm:hidden">
              <Camera className="h-4 w-4" aria-hidden />
            </span>
            <span className="hidden sm:inline">
              <ReceiptText className="h-4 w-4" aria-hidden />
            </span>
            <span className="sm:hidden">Fotografar Nota</span>
            <span className="hidden sm:inline">Importar Nota Fiscal</span>
          </button>
        </div>
      </div>

      {documentos.length === 0 ? (
        <EmptyState
          icon={ReceiptText}
          title="Nenhum documento nesta obra"
          description="Envie o XML da NF-e, o PDF ou uma foto (JPG/PNG) para leitura automática e registro da despesa."
        />
      ) : (
        <ul className="divide-y divide-slate-100">
          {documentos.map((doc) => (
            <li key={doc.id} className="flex flex-col gap-3 px-5 py-4 lg:flex-row lg:items-center lg:justify-between">
              <div className="min-w-0 space-y-1">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="truncate text-sm font-semibold text-slate-900">{doc.nomeOriginal}</span>
                  <Badge>{doc.tipoDocumento.replace("_", " ")}</Badge>
                  {doc.lancamentoId ? (
                    <Badge tom="sucesso">Lançado #{doc.lancamentoId}</Badge>
                  ) : doc.statusProcessamento === "REVISAO_PENDENTE" ? (
                    <Badge tom="alerta">Revisão pendente</Badge>
                  ) : (
                    <Badge tom="info">Sem lançamento</Badge>
                  )}
                </div>
                <p className="text-xs text-slate-500">
                  {[
                    doc.fornecedorNome,
                    doc.fornecedorCnpj && `CNPJ ${doc.fornecedorCnpj}`,
                    doc.valorExtraido !== undefined && doc.valorExtraido !== null && formatCurrency(doc.valorExtraido),
                    formatDate(doc.dataEmissao ?? doc.createdAt.slice(0, 10)),
                  ]
                    .filter(Boolean)
                    .join(" · ")}
                </p>
              </div>
              <div className="flex flex-wrap items-center gap-1.5">
                {!doc.lancamentoId && (
                  <button type="button" onClick={() => onLancar(doc)} className="btn-sm btn border border-brand-200 bg-brand-50 text-brand-700 hover:bg-brand-100">
                    Lançar despesa
                  </button>
                )}
                {FORMATOS.map((fmt) => (
                  <AsyncButton
                    key={fmt}
                    onClick={() => api.documentos.baixar(doc.id, fmt)}
                    onError={onErro}
                    title={`Baixar como ${fmt}`}
                  >
                    <Download className="h-3 w-3" aria-hidden />
                    {fmt}
                  </AsyncButton>
                ))}
                <button type="button" onClick={() => excluir(doc)} className="icon-btn-danger h-8 w-8" aria-label={`Excluir ${doc.nomeOriginal}`}>
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
