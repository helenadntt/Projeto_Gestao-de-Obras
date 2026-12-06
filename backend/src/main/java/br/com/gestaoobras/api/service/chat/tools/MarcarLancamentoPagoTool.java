package br.com.gestaoobras.api.service.chat.tools;

import br.com.gestaoobras.api.domain.enums.StatusPagamento;
import br.com.gestaoobras.api.dto.lancamento.LancamentoPagamentoUpdateDTO;
import br.com.gestaoobras.api.dto.lancamento.LancamentoResponseDTO;
import br.com.gestaoobras.api.security.UsuarioAutenticado;
import br.com.gestaoobras.api.service.LancamentoFinanceiroService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;

@Component
@RequiredArgsConstructor
class MarcarLancamentoPagoTool implements FerramentaAcao {

    private final LancamentoFinanceiroService lancamentoService;
    private final ValidacaoDto validacao;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Override
    public String nome() {
        return "marcar_lancamento_pago";
    }

    @Override
    public String descricao() {
        return "PREPARA a baixa de um lançamento pendente como PAGO, para o usuário confirmar. "
                + "Use listar_lancamentos para achar o id.";
    }

    @Override
    public Map<String, Object> parametros() {
        return Esquema.objeto()
                .inteiro("lancamentoId", "Id do lançamento", true)
                .texto("dataPagamento", "Data do pagamento AAAA-MM-DD (padrão: hoje)", false)
                .build();
    }

    @Override
    public AcaoPreparada preparar(Argumentos args, UsuarioAutenticado usuario) {
        Long id = args.id("lancamentoId");
        if (id == null) {
            throw new FerramentaInvalidaException("Informe lancamentoId.");
        }
        LancamentoResponseDTO l = lancamentoService.buscarPorId(id);
        if (l.statusPagamento() != StatusPagamento.PENDENTE) {
            throw new FerramentaInvalidaException("O lançamento #" + id + " não está pendente (status atual: "
                    + l.statusPagamento() + ").");
        }
        LocalDate data = args.data("dataPagamento");
        LancamentoPagamentoUpdateDTO dto = validacao.validar(new LancamentoPagamentoUpdateDTO(
                StatusPagamento.PAGO, data != null ? data : LocalDate.now(clock)));
        String resumo = String.join("\n",
                "Lançamento: #" + l.id() + " — " + l.descricao(),
                "Obra: " + l.obraNome(),
                "Valor: " + Formatos.moeda(l.valor()),
                "Novo status: Pago em " + Formatos.data(dto.dataPagamento()));
        return new AcaoPreparada("Marcar como pago",
                resumo, objectMapper.valueToTree(Map.of("lancamentoId", id, "pagamento", dto)));
    }

    @Override
    public String executar(JsonNode argumentos, UsuarioAutenticado usuario) {
        Long id = argumentos.path("lancamentoId").asLong();
        LancamentoPagamentoUpdateDTO dto = validacao.validar(
                objectMapper.convertValue(argumentos.path("pagamento"), LancamentoPagamentoUpdateDTO.class));
        LancamentoResponseDTO l = lancamentoService.atualizarPagamento(id, dto);
        return "Lançamento #" + l.id() + " marcado como pago em " + Formatos.data(l.dataPagamento()) + ".";
    }
}
