"use client";

import { useEffect, useState } from "react";
import { Download, ShieldCheck } from "lucide-react";
import { AsyncButton, ErrorBanner, Modal, ProgressBar } from "@/components/ui";
import { formatCurrency, formatDate, formatPercent } from "@/lib/format";
import { api } from "@/lib/api";
import type {
  FormatoRelatorioCliente,
  ObraResponse,
  RelatorioClienteObraResponse,
} from "@/types/api";

interface Props {
  open: boolean;
  fixedObraId?: number;
  onClose: () => void;
}

export function ExportarClienteModal({ open, fixedObraId, onClose }: Props) {
  const [obras, setObras] = useState<ObraResponse[]>([]);
  const [selectedObraId, setSelectedObraId] = useState<number | "">(
    fixedObraId ?? ""
  );
  const [ocultarValores, setOcultarValores] = useState(false);
  const [incluirCategorias, setIncluirCategorias] = useState(true);
  const [preview, setPreview] = useState<RelatorioClienteObraResponse | null>(
    null
  );
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!open) return;
    setError(null);
    if (fixedObraId) {
      setSelectedObraId(fixedObraId);
    } else {
      api.obras
        .listar({ size: 50 })
        .then((res) => {
          setObras(res.content);
          if (res.content.length > 0) {
            setSelectedObraId((prev) => prev || res.content[0].id);
          }
        })
        .catch(() => setError("Não foi possível listar as obras."));
    }
  }, [open, fixedObraId]);

  useEffect(() => {
    if (!open || !selectedObraId) {
      setPreview(null);
      return;
    }
    setLoading(true);
    setError(null);
    api.relatorioCliente
      .obter(Number(selectedObraId), {
        ocultarValoresAbsolutos: ocultarValores,
        incluirCategorias,
      })
      .then((data) => setPreview(data))
      .catch(() =>
        setError("Erro ao gerar pré-visualização do relatório para cliente.")
      )
      .finally(() => setLoading(false));
  }, [open, selectedObraId, ocultarValores, incluirCategorias]);

  const formatos: { fmt: FormatoRelatorioCliente; label: string }[] = [
    { fmt: "PDF", label: "PDF Executivo" },
    { fmt: "JPG", label: "JPG (WhatsApp)" },
    { fmt: "PNG", label: "PNG Alta Res." },
    { fmt: "CSV", label: "CSV (Excel)" },
  ];

  return (
    <Modal
      open={open}
      title="Exportar para Cliente"
      onClose={onClose}
      maxWidth="max-w-2xl"
    >
      <div className="space-y-4">
        <div className="flex items-start gap-2.5 rounded-xl border border-emerald-200 bg-emerald-50 p-3.5 text-xs text-emerald-900">
          <ShieldCheck className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" />
          <p>
            <strong>Modo Cliente Ativo:</strong> observações internas, notas/fornecedores privados, margens e lançamentos cancelados são automaticamente removidos da exportação.
          </p>
        </div>

        {error && <ErrorBanner message={error} />}

        {!fixedObraId && (
          <div>
            <label className="label-field">Selecione a Obra</label>
            <select
              value={selectedObraId}
              onChange={(e) =>
                setSelectedObraId(e.target.value ? Number(e.target.value) : "")
              }
              className="input-field"
            >
              <option value="">Escolha uma obra...</option>
              {obras.map((o) => (
                <option key={o.id} value={o.id}>
                  {o.nome}
                </option>
              ))}
            </select>
          </div>
        )}

        <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
          <label className="flex cursor-pointer items-center gap-2 rounded-lg border border-slate-200 px-3 py-2 text-xs text-slate-700">
            <input
              type="checkbox"
              checked={ocultarValores}
              onChange={(e) => setOcultarValores(e.target.checked)}
              className="h-4 w-4 accent-brand-600"
            />
            Ocultar valores em R$ (exibir apenas percentuais)
          </label>
          <label className="flex cursor-pointer items-center gap-2 rounded-lg border border-slate-200 px-3 py-2 text-xs text-slate-700">
            <input
              type="checkbox"
              checked={incluirCategorias}
              onChange={(e) => setIncluirCategorias(e.target.checked)}
              className="h-4 w-4 accent-brand-600"
            />
            Incluir resumo agregado por categoria
          </label>
        </div>

        {/* Pré-visualização do que o cliente vai receber */}
        {loading ? (
          <div className="h-40 animate-pulse rounded-xl bg-slate-100" />
        ) : preview ? (
          <div className="space-y-4 rounded-xl border border-slate-200 bg-slate-50 p-4 text-sm">
            <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-200 pb-3">
              <div>
                <p className="font-bold text-slate-900">{preview.nomeObra}</p>
                <p className="text-xs text-slate-500">
                  Cliente: {preview.cliente || "Não informado"} • Previsão:{" "}
                  {formatDate(preview.previsaoFim)}
                </p>
              </div>
              <span className="rounded-full bg-slate-200 px-2.5 py-0.5 text-xs font-semibold text-slate-700">
                {preview.status}
              </span>
            </div>

            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <div>
                <div className="mb-1 flex justify-between text-xs">
                  <span className="text-slate-600">Progresso Físico</span>
                  <strong className="text-slate-900">
                    {preview.progressoPercentual}%
                  </strong>
                </div>
                <ProgressBar value={preview.progressoPercentual} />
              </div>

              <div>
                <div className="mb-1 flex justify-between text-xs">
                  <span className="text-slate-600">Execução Orçamentária</span>
                  <strong className="text-slate-900">
                    {formatPercent(preview.percentualOrcamentoExecutado)}
                  </strong>
                </div>
                <ProgressBar
                  value={preview.percentualOrcamentoExecutado}
                  danger={preview.percentualOrcamentoExecutado > 100}
                />
              </div>
            </div>

            {!preview.valoresAbsolutosOcultos && (
              <div className="grid grid-cols-3 gap-2 rounded-lg bg-surface p-3 text-center text-xs">
                <div>
                  <p className="text-slate-400">Previsto</p>
                  <p className="font-bold text-slate-900">
                    {formatCurrency(preview.orcamentoPrevisto)}
                  </p>
                </div>
                <div>
                  <p className="text-slate-400">Executado</p>
                  <p className="font-bold text-brand-600">
                    {formatCurrency(preview.totalExecutado)}
                  </p>
                </div>
                <div>
                  <p className="text-slate-400">Disponível</p>
                  <p className="font-bold text-emerald-700">
                    {formatCurrency(preview.saldoOrcamento)}
                  </p>
                </div>
              </div>
            )}

            {preview.distribuicaoPorCategoria.length > 0 && (
              <div className="space-y-1.5">
                <p className="text-xs font-semibold uppercase text-slate-500">
                  Resumo por Categoria
                </p>
                {preview.distribuicaoPorCategoria.map((c) => (
                  <div
                    key={c.categoria}
                    className="flex items-center justify-between text-xs"
                  >
                    <span className="text-slate-700">{c.categoria}</span>
                    <span className="font-semibold text-slate-900">
                      {formatPercent(c.percentualDoGasto)}
                      {!preview.valoresAbsolutosOcultos &&
                      c.valorExecutado !== undefined
                        ? ` (${formatCurrency(c.valorExecutado)})`
                        : ""}
                    </span>
                  </div>
                ))}
              </div>
            )}
          </div>
        ) : null}

        <div className="flex flex-wrap items-center justify-between gap-2 border-t border-slate-200 pt-4">
          <div className="flex flex-wrap gap-2">
            {selectedObraId &&
              formatos.map(({ fmt, label }) => (
                <AsyncButton
                  key={fmt}
                  onClick={() =>
                    api.relatorioCliente.baixar(Number(selectedObraId), fmt, {
                      ocultarValoresAbsolutos: ocultarValores,
                      incluirCategorias,
                    })
                  }
                  onError={setError}
                  className={fmt === "PDF" ? "btn-primary btn-sm" : "btn-secondary btn-sm"}
                >
                  <Download className="h-3.5 w-3.5" aria-hidden />
                  {label}
                </AsyncButton>
              ))}
          </div>
          <button type="button" onClick={onClose} className="btn-secondary">
            Fechar
          </button>
        </div>
      </div>
    </Modal>
  );
}
