"use client";

import { useEffect, useState } from "react";
import { ErrorBanner, Modal } from "@/components/ui";
import { invalidarDadosOperacionais, mensagemDeErro } from "@/hooks/useApiQuery";
import { api } from "@/lib/api";
import type { CentroCustoResponse } from "@/types/api";

export function CentroCustoFormModal({
  open,
  centro,
  onClose,
}: {
  open: boolean;
  centro: CentroCustoResponse | null;
  onClose: () => void;
}) {
  const [nome, setNome] = useState("");
  const [descricao, setDescricao] = useState("");
  const [ativo, setAtivo] = useState(true);
  const [salvando, setSalvando] = useState(false);
  const [erro, setErro] = useState<string | null>(null);

  useEffect(() => {
    if (!open) return;
    setNome(centro?.nome ?? "");
    setDescricao(centro?.descricao ?? "");
    setAtivo(centro?.ativo ?? true);
    setErro(null);
  }, [open, centro]);

  async function salvar(e: React.FormEvent) {
    e.preventDefault();
    setSalvando(true);
    setErro(null);
    try {
      const payload = { nome: nome.trim(), descricao: descricao.trim() || undefined, ativo };
      if (centro) await api.centrosCusto.atualizar(centro.id, payload);
      else await api.centrosCusto.criar(payload);
      invalidarDadosOperacionais();
      onClose();
    } catch (err) {
      setErro(mensagemDeErro(err, "Erro ao salvar o centro de custo."));
    } finally {
      setSalvando(false);
    }
  }

  return (
    <Modal open={open} title={centro ? "Editar centro de custo" : "Novo centro de custo"} onClose={onClose} maxWidth="max-w-lg">
      <form onSubmit={salvar} className="space-y-4">
        {erro && <ErrorBanner message={erro} />}
        <div>
          <label htmlFor="cc-nome" className="label-field">
            Nome *
          </label>
          <input
            id="cc-nome"
            required
            maxLength={100}
            value={nome}
            onChange={(e) => setNome(e.target.value)}
            placeholder="Ex.: Instalações Elétricas"
            className="input-field"
            data-autofocus
          />
        </div>
        <div>
          <label htmlFor="cc-desc" className="label-field">
            Descrição
          </label>
          <textarea
            id="cc-desc"
            rows={3}
            maxLength={255}
            value={descricao}
            onChange={(e) => setDescricao(e.target.value)}
            placeholder="Quais custos pertencem a esta categoria…"
            className="input-field"
          />
        </div>
        <label className="flex cursor-pointer items-center justify-between gap-3 rounded-xl border border-slate-200 px-4 py-3 text-sm text-slate-700">
          <span>
            <span className="block font-medium text-slate-900">Ativo</span>
            <span className="text-xs text-slate-500">Disponível para novos lançamentos</span>
          </span>
          <input type="checkbox" checked={ativo} onChange={(e) => setAtivo(e.target.checked)} className="h-5 w-5 accent-brand-600" />
        </label>
        <div className="flex justify-end gap-3 border-t border-slate-200/80 pt-4">
          <button type="button" onClick={onClose} className="btn-secondary">
            Cancelar
          </button>
          <button type="submit" disabled={salvando || !nome.trim()} className="btn-primary">
            {salvando ? "Salvando…" : "Salvar"}
          </button>
        </div>
      </form>
    </Modal>
  );
}
