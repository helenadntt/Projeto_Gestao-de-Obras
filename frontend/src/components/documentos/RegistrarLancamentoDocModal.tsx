"use client";

import { invalidarDadosOperacionais } from "@/hooks/useApiQuery";
import { useEffect, useState } from "react";
import { ErrorBanner, Modal } from "@/components/ui";
import { api, ApiClientError } from "@/lib/api";
import type {
  CentroCustoResponse,
  DocumentoObraResponse,
  StatusPagamento,
} from "@/types/api";

interface Props {
  open: boolean;
  documento: DocumentoObraResponse | null;
  centrosCusto: CentroCustoResponse[];
  onClose: () => void;
  onSaved: () => void;
}

const todayIso = () => new Date().toISOString().slice(0, 10);

export function RegistrarLancamentoDocModal({
  open,
  documento,
  centrosCusto,
  onClose,
  onSaved,
}: Props) {
  const [descricao, setDescricao] = useState("");
  const [valor, setValor] = useState("");
  const [centroCustoId, setCentroCustoId] = useState("");
  const [dataCompetencia, setDataCompetencia] = useState(todayIso());
  const [statusPagamento, setStatusPagamento] =
    useState<StatusPagamento>("PAGO");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!open || !documento) return;
    setDescricao(
      documento.fornecedorNome
        ? `NF ${documento.numeroDocumento ?? ""} - ${documento.fornecedorNome}`.trim()
        : `Documento - ${documento.nomeOriginal}`
    );
    setValor(documento.valorExtraido ? String(documento.valorExtraido) : "");
    setCentroCustoId("");
    setDataCompetencia(documento.dataEmissao ?? todayIso());
    setStatusPagamento("PAGO");
    setError(null);
  }, [open, documento]);

  if (!documento) return null;

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!documento) return;
    setSaving(true);
    setError(null);
    try {
      await api.documentos.registrarLancamento(documento.id, {
        centroCustoId: centroCustoId ? Number(centroCustoId) : null,
        descricao,
        tipo: "DESPESA",
        valor: Number(valor),
        dataCompetencia,
        statusPagamento,
        dataPagamento: statusPagamento === "PAGO" ? dataCompetencia : null,
      });
      invalidarDadosOperacionais();
      onSaved();
      onClose();
    } catch (err) {
      if (err instanceof ApiClientError) {
        setError(err.message);
      } else {
        setError("Erro ao registrar lançamento do documento.");
      }
    } finally {
      setSaving(false);
    }
  }

  return (
    <Modal
      open={open}
      title="Confirmar Lançamento da Nota Fiscal"
      onClose={onClose}
      maxWidth="max-w-lg"
    >
      <form onSubmit={handleSubmit} className="space-y-4">
        {error && <ErrorBanner message={error} />}

        <div>
          <label className="label-field">Descrição *</label>
          <input
            type="text"
            required
            maxLength={200}
            value={descricao}
            onChange={(e) => setDescricao(e.target.value)}
            className="input-field"
          />
        </div>

        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
          <div>
            <label className="label-field">Valor (R$) *</label>
            <input
              type="number"
              required
              min="0.01"
              step="0.01"
              value={valor}
              onChange={(e) => setValor(e.target.value)}
              className="input-field"
            />
          </div>
          <div>
            <label className="label-field">Data de Competência *</label>
            <input
              type="date"
              required
              value={dataCompetencia}
              onChange={(e) => setDataCompetencia(e.target.value)}
              className="input-field"
            />
          </div>
          <div>
            <label className="label-field">Centro de Custo</label>
            <select
              value={centroCustoId}
              onChange={(e) => setCentroCustoId(e.target.value)}
              className="input-field"
            >
              <option value="">Sem centro de custo</option>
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
            <label className="label-field">Status</label>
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

        <div className="flex justify-end gap-3 border-t border-slate-200 pt-4">
          <button type="button" onClick={onClose} className="btn-secondary">
            Cancelar
          </button>
          <button type="submit" disabled={saving} className="btn-primary">
            {saving ? "Registrando..." : "Descontar no Dashboard"}
          </button>
        </div>
      </form>
    </Modal>
  );
}
