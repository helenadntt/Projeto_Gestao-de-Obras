package br.com.gestaoobras.api.dto.documento;

import br.com.gestaoobras.api.domain.enums.StatusPagamento;
import br.com.gestaoobras.api.domain.enums.TipoLancamento;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RegistrarLancamentoDocumentoDTO(
        Long centroCustoId,

        @NotBlank(message = "A descrição do lançamento é obrigatória.")
        @Size(max = 200)
        String descricao,

        TipoLancamento tipo,

        @NotNull(message = "O valor é obrigatório.")
        @DecimalMin(value = "0.01", message = "O valor deve ser maior que zero.")
        @Digits(integer = 13, fraction = 2)
        BigDecimal valor,

        @NotNull(message = "A data de competência é obrigatória.")
        LocalDate dataCompetencia,

        StatusPagamento statusPagamento,

        LocalDate dataPagamento,

        String observacoes
) {}
