package br.com.gestaoobras.api.dto.documento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DadosNotaFiscalExtraidos(
        String numeroDocumento,
        String chaveAcessoNfe,
        String fornecedorNome,
        String fornecedorCnpj,
        BigDecimal valorTotal,
        LocalDate dataEmissao,
        String descricaoSugerida,
        String categoriaSugerida,
        String fonteExtracao,
        List<ItemNotaDTO> itens
) {
    public record ItemNotaDTO(String descricao, String quantidade, BigDecimal valorTotal) {}
}
