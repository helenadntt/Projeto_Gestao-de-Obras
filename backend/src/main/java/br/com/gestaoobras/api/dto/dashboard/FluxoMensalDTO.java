package br.com.gestaoobras.api.dto.dashboard;

import java.math.BigDecimal;

/** Receitas x despesas (não canceladas) por mês de competência, formato "yyyy-MM". */
public record FluxoMensalDTO(
        String mes,
        BigDecimal receitas,
        BigDecimal despesas
) {}
