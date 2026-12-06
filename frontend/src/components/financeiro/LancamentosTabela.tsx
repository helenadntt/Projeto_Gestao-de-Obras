"use client";

import { CheckCircle2, Pencil, Trash2 } from "lucide-react";
import Link from "next/link";
import { StatusPagamentoBadge } from "@/components/ui";
import { invalidarDadosOperacionais, mensagemDeErro } from "@/hooks/useApiQuery";
import { api } from "@/lib/api";
import { formatCurrency, formatDate, hojeIso } from "@/lib/format";
import type { LancamentoResponse } from "@/types/api";

/**
 * Lista de lançamentos com ações (pagar, editar, excluir). Usada no Financeiro e nos detalhes da obra.
 * Tabela em telas médias+; cartões empilhados no celular.
 */
export function LancamentosTabela({
  itens,
  mostrarObra = false,
  onEditar,
  onErro,
}: {
  itens: LancamentoResponse[];
  mostrarObra?: boolean;
  onEditar: (l: LancamentoResponse) => void;
  onErro: (mensagem: string) => void;
}) {
  async function marcarPago(l: LancamentoResponse) {
    try {
      await api.lancamentos.atualizarPagamento(l.id, { statusPagamento: "PAGO", dataPagamento: hojeIso() });
      invalidarDadosOperacionais();
    } catch (err) {
      onErro(mensagemDeErro(err, "Erro ao registrar o pagamento."));
    }
  }

  async function excluir(l: LancamentoResponse) {
    if (!window.confirm(`Excluir o lançamento "${l.descricao}"?`)) return;
    try {
      await api.lancamentos.excluir(l.id);
      invalidarDadosOperacionais();
    } catch (err) {
      onErro(mensagemDeErro(err, "Erro ao excluir o lançamento."));
    }
  }

  const valor = (l: LancamentoResponse) => (
    <span className={`money font-semibold ${l.tipo === "RECEITA" ? "text-emerald-700" : "text-slate-900"}`}>
      {l.tipo === "RECEITA" ? "+ " : "− "}
      {formatCurrency(l.valor)}
    </span>
  );

  const acoes = (l: LancamentoResponse) => (
    <div className="flex justify-end gap-1.5">
      {l.statusPagamento === "PENDENTE" && (
        <button
          type="button"
          onClick={() => marcarPago(l)}
          className="icon-btn text-emerald-700 hover:bg-emerald-50 hover:text-emerald-700"
          aria-label={`Marcar "${l.descricao}" como pago hoje`}
          title="Marcar como pago hoje"
        >
          <CheckCircle2 className="h-4 w-4" />
        </button>
      )}
      <button type="button" onClick={() => onEditar(l)} className="icon-btn" aria-label={`Editar "${l.descricao}"`}>
        <Pencil className="h-4 w-4" />
      </button>
      <button type="button" onClick={() => excluir(l)} className="icon-btn-danger" aria-label={`Excluir "${l.descricao}"`}>
        <Trash2 className="h-4 w-4" />
      </button>
    </div>
  );

  return (
    <>
      <div className="hidden overflow-x-auto md:block">
        <table className="table-base">
          <thead>
            <tr>
              <th>Descrição</th>
              {mostrarObra && <th>Obra</th>}
              <th>Centro de custo</th>
              <th>Competência</th>
              <th>Status</th>
              <th className="text-right">Valor</th>
              <th className="text-right">
                <span className="sr-only">Ações</span>
              </th>
            </tr>
          </thead>
          <tbody>
            {itens.map((l) => (
              <tr key={l.id}>
                <td className="max-w-[280px] font-medium text-slate-900">
                  <span className="line-clamp-2">{l.descricao}</span>
                </td>
                {mostrarObra && (
                  <td>
                    <Link href={`/obras/${l.obraId}`} className="font-medium text-brand-700 hover:underline">
                      {l.obraNome}
                    </Link>
                  </td>
                )}
                <td className="text-slate-600">{l.centroCustoNome || "—"}</td>
                <td className="whitespace-nowrap text-slate-600">{formatDate(l.dataCompetencia)}</td>
                <td>
                  <StatusPagamentoBadge status={l.statusPagamento} />
                </td>
                <td className="whitespace-nowrap text-right">{valor(l)}</td>
                <td>{acoes(l)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <ul className="divide-y divide-slate-100 md:hidden">
        {itens.map((l) => (
          <li key={l.id} className="space-y-2 px-4 py-3.5">
            <div className="flex items-start justify-between gap-3">
              <p className="min-w-0 text-sm font-medium text-slate-900">{l.descricao}</p>
              <span className="shrink-0 text-sm">{valor(l)}</span>
            </div>
            <div className="flex flex-wrap items-center gap-x-2 gap-y-1 text-xs text-slate-500">
              <StatusPagamentoBadge status={l.statusPagamento} />
              <span>{formatDate(l.dataCompetencia)}</span>
              {mostrarObra && <span>· {l.obraNome}</span>}
              {l.centroCustoNome && <span>· {l.centroCustoNome}</span>}
            </div>
            {acoes(l)}
          </li>
        ))}
      </ul>
    </>
  );
}
