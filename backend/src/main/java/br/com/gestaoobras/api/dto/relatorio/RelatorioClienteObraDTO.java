package br.com.gestaoobras.api.dto.relatorio;

import br.com.gestaoobras.api.domain.enums.StatusObra;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Visão sanitizada e segura da obra para compartilhamento com clientes.
 * Omite propositalmente observações internas, fornecedores, comprovantes privados,
 * receitas/margens internas e lançamentos cancelados.
 */
public record RelatorioClienteObraDTO(
        Long obraId,
        String nomeObra,
        String cliente,
        String endereco,
        String responsavelTecnico,
        StatusObra status,
        Integer progressoPercentual,
        LocalDate dataInicio,
        LocalDate previsaoFim,
        LocalDate dataConclusao,
        Long diasRestantes,
        boolean valoresAbsolutosOcultos,
        BigDecimal orcamentoPrevisto,
        BigDecimal totalExecutado,
        BigDecimal saldoOrcamento,
        BigDecimal percentualOrcamentoExecutado,
        List<CategoriaClienteDTO> distribuicaoPorCategoria,
        LocalDate dataGeracao
) {
    public record CategoriaClienteDTO(
            String categoria,
            BigDecimal percentualDoGasto,
            BigDecimal valorExecutado
    ) {}
}
