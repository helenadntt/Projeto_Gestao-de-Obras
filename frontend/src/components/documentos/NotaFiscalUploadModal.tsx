"use client";

import { invalidarDadosOperacionais } from "@/hooks/useApiQuery";
import { useEffect, useState } from "react";
import { Camera, CheckCircle2, FileUp, ReceiptText } from "lucide-react";
import { AsyncButton, ErrorBanner, Modal } from "@/components/ui";
import { formatCurrency } from "@/lib/format";
import { api, ApiClientError } from "@/lib/api";
import type {
  CentroCustoResponse,
  DocumentoObraResponse,
  StatusPagamento,
} from "@/types/api";

interface Props {
  open: boolean;
  obraId: number;
  obraNome: string;
  centrosCusto: CentroCustoResponse[];
  onClose: () => void;
  onImported: () => void;
}

export function NotaFiscalUploadModal({
  open,
  obraId,
  obraNome,
  centrosCusto,
  onClose,
  onImported,
}: Props) {
  const [arquivo, setArquivo] = useState<File | null>(null);
  const [registrarLancamento, setRegistrarLancamento] = useState(true);
  const [centroCustoId, setCentroCustoId] = useState("");
  const [statusPagamento, setStatusPagamento] =
    useState<StatusPagamento>("PAGO");
  const [valorManual, setValorManual] = useState("");
  const [descricaoManual, setDescricaoManual] = useState("");
  const [fornecedorManual, setFornecedorManual] = useState("");
  const [dataEmissaoManual, setDataEmissaoManual] = useState("");
  const [uploading, setUploading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [resultado, setResultado] = useState<DocumentoObraResponse | null>(null);

  useEffect(() => {
    if (!open) return;
    setArquivo(null);
    setRegistrarLancamento(true);
    setCentroCustoId("");
    setStatusPagamento("PAGO");
    setValorManual("");
    setDescricaoManual("");
    setFornecedorManual("");
    setDataEmissaoManual("");
    setError(null);
    setResultado(null);
  }, [open]);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!arquivo) {
      setError("Selecione um arquivo XML, PDF, JPG, JPEG ou PNG.");
      return;
    }

    setUploading(true);
    setError(null);
    try {
      const doc = await api.documentos.importarNotaFiscal(obraId, {
        arquivo,
        registrarLancamento,
        centroCustoId: centroCustoId ? Number(centroCustoId) : null,
        statusPagamento,
        valor: valorManual ? Number(valorManual) : undefined,
        descricao: descricaoManual || undefined,
        fornecedorNome: fornecedorManual || undefined,
        dataEmissao: dataEmissaoManual || undefined,
      });
      setResultado(doc);
      invalidarDadosOperacionais();
      onImported();
    } catch (err) {
      if (err instanceof ApiClientError) {
        setError(err.message);
      } else {
        setError("Falha ao importar a nota fiscal. Tente novamente.");
      }
    } finally {
      setUploading(false);
    }
  }

  return (
    <Modal
      open={open}
      title={`Importar Nota Fiscal — ${obraNome}`}
      onClose={onClose}
    >
      {resultado ? (
        <div className="space-y-4">
          {error && <ErrorBanner message={error} />}
          <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-4">
            <div className="flex items-center gap-2 text-emerald-800">
              <CheckCircle2 className="h-5 w-5" />
              <h3 className="font-semibold">Nota fiscal armazenada com sucesso!</h3>
            </div>
            <dl className="mt-3 grid grid-cols-1 gap-2 text-sm sm:grid-cols-2">
              <div>
                <dt className="text-xs text-slate-500">Arquivo</dt>
                <dd className="font-medium text-slate-900">
                  {resultado.nomeOriginal}
                </dd>
              </div>
              <div>
                <dt className="text-xs text-slate-500">Status</dt>
                <dd className="font-medium text-slate-900">
                  {resultado.statusProcessamento === "PROCESSADO"
                    ? "Processado"
                    : "Revisão pendente (informe o valor para lançar)"}
                </dd>
              </div>
              {resultado.fornecedorNome && (
                <div>
                  <dt className="text-xs text-slate-500">Fornecedor</dt>
                  <dd className="font-medium text-slate-900">
                    {resultado.fornecedorNome}
                  </dd>
                </div>
              )}
              {resultado.valorExtraido !== undefined && (
                <div>
                  <dt className="text-xs text-slate-500">Valor extraído</dt>
                  <dd className="font-bold text-rose-700">
                    {formatCurrency(resultado.valorExtraido)}
                  </dd>
                </div>
              )}
            </dl>
            {resultado.lancamentoId && (
              <p className="mt-3 rounded-lg bg-surface px-3 py-2 text-xs font-medium text-emerald-800">
                Despesa registrada automaticamente (Lançamento #{resultado.lancamentoId}) e descontada do orçamento no dashboard.
              </p>
            )}
          </div>

          <div className="flex flex-wrap items-center justify-between gap-2 border-t border-slate-200 pt-4">
            <div className="flex flex-wrap gap-1.5">
              {(["PDF", "JPG", "JPEG", "PNG"] as const).map((fmt) => (
                <AsyncButton
                  key={fmt}
                  onClick={() => api.documentos.baixar(resultado.id, fmt)}
                  onError={setError}
                >
                  Baixar {fmt}
                </AsyncButton>
              ))}
            </div>
            <button type="button" onClick={onClose} className="btn-primary">
              Concluir
            </button>
          </div>
        </div>
      ) : (
        <form onSubmit={handleSubmit} className="space-y-4">
          {error && <ErrorBanner message={error} />}

          <div className="rounded-xl border-2 border-dashed border-slate-300 bg-slate-50 p-5 text-center">
            <ReceiptText className="mx-auto h-8 w-8 text-brand-600" />
            <p className="mt-2 text-sm font-medium text-slate-800">
              Envie NF-e em XML, DANFE em PDF ou foto (JPG, JPEG, PNG)
            </p>
            <p className="mt-0.5 text-xs text-slate-500">
              XML e PDFs digitais têm leitura automática instantânea; fotos usam IA se configurada ou campos opcionais abaixo.
            </p>
            <div className="mt-3 flex flex-wrap items-center justify-center gap-2">
              <label className="btn-primary cursor-pointer">
                <FileUp className="h-4 w-4" />
                {arquivo ? "Trocar arquivo" : "Escolher XML / PDF / Imagem"}
                <input
                  type="file"
                  accept=".xml,.pdf,.jpg,.jpeg,.png,application/xml,text/xml,application/pdf,image/jpeg,image/png"
                  onChange={(e) => setArquivo(e.target.files?.[0] ?? null)}
                  className="hidden"
                />
              </label>
              <label className="btn-secondary cursor-pointer">
                <Camera className="h-4 w-4" />
                Fotografar Nota
                <input
                  type="file"
                  accept="image/*"
                  capture="environment"
                  onChange={(e) => setArquivo(e.target.files?.[0] ?? null)}
                  className="hidden"
                />
              </label>
            </div>
            {arquivo && (
              <p className="mt-2 text-xs font-semibold text-slate-700">
                Selecionado: {arquivo.name} ({(arquivo.size / 1024).toFixed(1)} KB)
              </p>
            )}
          </div>

          <label className="flex cursor-pointer items-center gap-2 rounded-lg border border-slate-200 bg-slate-50 px-3.5 py-2.5 text-sm text-slate-700">
            <input
              type="checkbox"
              checked={registrarLancamento}
              onChange={(e) => setRegistrarLancamento(e.target.checked)}
              className="h-4 w-4 accent-brand-600"
            />
            Descontar e registrar automaticamente como despesa nos dashboards
          </label>

          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div>
              <label className="label-field">Centro de Custo (auto se vazio)</label>
              <select
                value={centroCustoId}
                onChange={(e) => setCentroCustoId(e.target.value)}
                className="input-field"
              >
                <option value="">Detectar automaticamente</option>
                {centrosCusto
                  .filter((c) => c.ativo)
                  .map((cc) => (
                    <option key={cc.id} value={cc.id}>
                      {cc.nome}
                    </option>
                  ))}
              </select>
            </div>

            <div>
              <label className="label-field">Status do Pagamento</label>
              <select
                value={statusPagamento}
                onChange={(e) =>
                  setStatusPagamento(e.target.value as StatusPagamento)
                }
                className="input-field"
              >
                <option value="PAGO">Pago</option>
                <option value="PENDENTE">Pendente</option>
              </select>
            </div>
          </div>

          <details className="rounded-lg border border-slate-200 p-3 text-sm">
            <summary className="cursor-pointer text-xs font-semibold uppercase tracking-wide text-slate-600">
              Preenchimento manual opcional (útil para recibos em foto)
            </summary>
            <div className="mt-3 grid grid-cols-1 gap-3 sm:grid-cols-2">
              <div>
                <label className="label-field">Valor (R$)</label>
                <input
                  type="number"
                  min="0.01"
                  step="0.01"
                  value={valorManual}
                  onChange={(e) => setValorManual(e.target.value)}
                  placeholder="Sobrescrever valor extraído"
                  className="input-field"
                />
              </div>
              <div>
                <label className="label-field">Data de Emissão</label>
                <input
                  type="date"
                  value={dataEmissaoManual}
                  onChange={(e) => setDataEmissaoManual(e.target.value)}
                  className="input-field"
                />
              </div>
              <div>
                <label className="label-field">Fornecedor</label>
                <input
                  type="text"
                  value={fornecedorManual}
                  onChange={(e) => setFornecedorManual(e.target.value)}
                  placeholder="Ex.: Depósito Central"
                  className="input-field"
                />
              </div>
              <div>
                <label className="label-field">Descrição</label>
                <input
                  type="text"
                  value={descricaoManual}
                  onChange={(e) => setDescricaoManual(e.target.value)}
                  placeholder="Ex.: Compra de areia e brita"
                  className="input-field"
                />
              </div>
            </div>
          </details>

          <div className="flex justify-end gap-3 border-t border-slate-200 pt-4">
            <button type="button" onClick={onClose} className="btn-secondary">
              Cancelar
            </button>
            <button
              type="submit"
              disabled={uploading || !arquivo}
              className="btn-primary"
            >
              {uploading ? "Lendo e armazenando..." : "Importar Nota Fiscal"}
            </button>
          </div>
        </form>
      )}
    </Modal>
  );
}
