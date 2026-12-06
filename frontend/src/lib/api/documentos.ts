import { baixarArquivo, buildQuery, json, request } from "./http";
import type {
  ComandoVozInterpretadoResponse,
  ComandoVozRequest,
  DocumentoObraResponse,
  FormatoExportacaoDocumento,
  FormatoRelatorioCliente,
  RegistrarLancamentoDocumentoRequest,
  RelatorioClienteObraResponse,
  StatusPagamento,
  TipoDocumento,
} from "@/types/api";

export interface ImportarNotaParams {
  arquivo: File;
  registrarLancamento?: boolean;
  centroCustoId?: number | null;
  statusPagamento?: StatusPagamento;
  valor?: number;
  descricao?: string;
  fornecedorNome?: string;
  dataEmissao?: string;
  visivelCliente?: boolean;
}

export const documentos = {
  listarPorObra: (obraId: number, tipoDocumento?: TipoDocumento | "") =>
    request<DocumentoObraResponse[]>(
      `/obras/${obraId}/documentos${buildQuery({ tipoDocumento: tipoDocumento || undefined })}`
    ),
  importarNotaFiscal: (obraId: number, p: ImportarNotaParams) => {
    const form = new FormData();
    form.append("arquivo", p.arquivo);
    const qs = buildQuery({
      registrarLancamento: p.registrarLancamento ?? true,
      centroCustoId: p.centroCustoId ?? undefined,
      statusPagamento: p.statusPagamento ?? "PAGO",
      valor: p.valor,
      descricao: p.descricao,
      fornecedorNome: p.fornecedorNome,
      dataEmissao: p.dataEmissao,
      visivelCliente: p.visivelCliente ?? false,
    });
    // Leitura por IA de fotos pode levar mais tempo.
    return request<DocumentoObraResponse>(`/obras/${obraId}/documentos/nota-fiscal${qs}`, { method: "POST", body: form }, 120_000);
  },
  registrarLancamento: (documentoId: number, payload: RegistrarLancamentoDocumentoRequest) =>
    request<DocumentoObraResponse>(`/documentos/${documentoId}/registrar-lancamento`, {
      method: "POST",
      body: json(payload),
    }),
  baixar: (documentoId: number, formato: FormatoExportacaoDocumento = "ORIGINAL") =>
    baixarArquivo(`/documentos/${documentoId}/export?formato=${formato}`, `documento-${documentoId}.${formato.toLowerCase()}`),
  baixarPacote: (obraId: number, formato: FormatoExportacaoDocumento = "PDF") =>
    baixarArquivo(`/obras/${obraId}/documentos/pacote?formato=${formato}`, `documentos-obra-${obraId}.zip`),
  excluir: (id: number) => request<void>(`/documentos/${id}`, { method: "DELETE" }),
};

export const voz = {
  interpretar: (payload: ComandoVozRequest) =>
    request<ComandoVozInterpretadoResponse>("/voz/interpretar", { method: "POST", body: json(payload) }),
};

export interface OpcoesRelatorio {
  ocultarValoresAbsolutos?: boolean;
  incluirCategorias?: boolean;
}

export const relatorioCliente = {
  obter: (obraId: number, o?: OpcoesRelatorio) =>
    request<RelatorioClienteObraResponse>(
      `/obras/${obraId}/relatorio-cliente${buildQuery({
        ocultarValoresAbsolutos: o?.ocultarValoresAbsolutos ?? false,
        incluirCategorias: o?.incluirCategorias ?? true,
      })}`
    ),
  baixar: (obraId: number, formato: FormatoRelatorioCliente, o?: OpcoesRelatorio) =>
    baixarArquivo(
      `/obras/${obraId}/relatorio-cliente/export${buildQuery({
        formato,
        ocultarValoresAbsolutos: o?.ocultarValoresAbsolutos ?? false,
        incluirCategorias: o?.incluirCategorias ?? true,
      })}`,
      `relatorio-obra-${obraId}.${formato.toLowerCase()}`
    ),
};
