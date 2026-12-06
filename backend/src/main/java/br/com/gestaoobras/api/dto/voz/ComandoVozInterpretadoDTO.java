package br.com.gestaoobras.api.dto.voz;

import br.com.gestaoobras.api.domain.enums.AcaoVoz;
import br.com.gestaoobras.api.domain.enums.StatusObra;
import br.com.gestaoobras.api.domain.enums.StatusPagamento;
import br.com.gestaoobras.api.domain.enums.TipoLancamento;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ComandoVozInterpretadoDTO(
        AcaoVoz acao,
        String transcricaoOriginal,
        Long obraId,
        String obraNome,
        Long centroCustoId,
        String centroCustoNome,
        TipoLancamento tipoLancamento,
        BigDecimal valor,
        String descricao,
        LocalDate dataCompetencia,
        StatusPagamento statusPagamento,
        StatusObra statusObra,
        Integer progressoPercentual,
        String fonteInterpretacao,
        boolean executado,
        Long registroCriadoId,
        String mensagemResumo
) {}
