package br.com.gestaoobras.api.service.chat.tools;

import br.com.gestaoobras.api.domain.enums.StatusObra;
import br.com.gestaoobras.api.domain.enums.StatusPagamento;
import br.com.gestaoobras.api.domain.enums.TipoLancamento;
import br.com.gestaoobras.api.dto.centrocusto.CentroCustoResponseDTO;
import br.com.gestaoobras.api.dto.lancamento.LancamentoRequestDTO;
import br.com.gestaoobras.api.dto.lancamento.LancamentoResponseDTO;
import br.com.gestaoobras.api.dto.obra.ObraResponseDTO;
import br.com.gestaoobras.api.security.UsuarioAutenticado;
import br.com.gestaoobras.api.service.CentroCustoService;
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
class CriarLancamentoTool implements FerramentaAcao {

    private final ObraResolver obraResolver;
    private final CentroCustoService centroCustoService;
    private final LancamentoFinanceiroService lancamentoService;
    private final ValidacaoDto validacao;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Override
    public String nome() {
        return "criar_lancamento";
    }

    @Override
    public String descricao() {
        return "PREPARA um novo lançamento (receita ou despesa) para o usuário confirmar. Não grava nada: o usuário "
                + "verá um cartão com o resumo e decidirá. Datas no formato AAAA-MM-DD; sem data, usa hoje.";
    }

    @Override
    public Map<String, Object> parametros() {
        return Esquema.objeto()
                .inteiro("obraId", "Id da obra (preferencial)", false)
                .texto("nomeObra", "Nome da obra, se o id não for conhecido", false)
                .enumeracao("tipo", "RECEITA ou DESPESA", true, TipoLancamento.values())
                .texto("descricao", "Descrição curta do lançamento (até 200 caracteres)", true)
                .numero("valor", "Valor em reais, maior que zero (ex.: 1850.00)", true)
                .texto("dataCompetencia", "Data de competência AAAA-MM-DD (padrão: hoje)", false)
                .enumeracao("statusPagamento", "PENDENTE ou PAGO (padrão: PENDENTE)", false,
                        StatusPagamento.PENDENTE, StatusPagamento.PAGO)
                .texto("dataPagamento", "Obrigatória se PAGO (AAAA-MM-DD; padrão: data de competência)", false)
                .inteiro("centroCustoId", "Id do centro de custo (opcional; use listar_centros_custo)", false)
                .build();
    }

    @Override
    public AcaoPreparada preparar(Argumentos args, UsuarioAutenticado usuario) {
        ObraResponseDTO obra = obraResolver.resolver(args);
        if (obra.status() == StatusObra.CANCELADA) {
            throw new FerramentaInvalidaException("A obra " + obra.nome() + " está cancelada e não aceita lançamentos.");
        }
        LocalDate competencia = args.data("dataCompetencia");
        if (competencia == null) {
            competencia = LocalDate.now(clock);
        }
        StatusPagamento status = args.enumeracao("statusPagamento", StatusPagamento.class);
        if (status == null) {
            status = StatusPagamento.PENDENTE;
        }
        if (status == StatusPagamento.CANCELADO) {
            throw new FerramentaInvalidaException("Não é possível criar um lançamento já cancelado.");
        }
        LocalDate pagamento = args.data("dataPagamento");
        if (status == StatusPagamento.PAGO && pagamento == null) {
            pagamento = competencia;
        }
        if (status == StatusPagamento.PENDENTE) {
            pagamento = null;
        }
        Long centroId = args.id("centroCustoId");
        String centroNome = "Automático (sugerido pelo sistema)";
        if (centroId != null) {
            CentroCustoResponseDTO centro = centroCustoService.buscarPorId(centroId);
            centroNome = centro.nome();
        }

        LancamentoRequestDTO dto = validacao.validar(new LancamentoRequestDTO(
                obra.id(), centroId, args.textoObrigatorio("descricao", 200),
                args.enumeracao("tipo", TipoLancamento.class), args.decimal("valor"),
                competencia, pagamento, status, null, "Registrado via assistente virtual"));

        String resumo = String.join("\n",
                "Tipo: " + (dto.tipo() == TipoLancamento.RECEITA ? "Receita" : "Despesa"),
                "Obra: " + obra.nome(),
                "Descrição: " + dto.descricao(),
                "Valor: " + Formatos.moeda(dto.valor()),
                "Competência: " + Formatos.data(dto.dataCompetencia()),
                "Status: " + (status == StatusPagamento.PAGO ? "Pago em " + Formatos.data(pagamento) : "Pendente"),
                "Centro de custo: " + centroNome);
        return new AcaoPreparada("Criar lançamento", resumo, objectMapper.valueToTree(dto));
    }

    @Override
    public String executar(JsonNode argumentos, UsuarioAutenticado usuario) {
        LancamentoRequestDTO dto = validacao.validar(objectMapper.convertValue(argumentos, LancamentoRequestDTO.class));
        LancamentoResponseDTO criado = lancamentoService.criar(dto);
        return "Lançamento #" + criado.id() + " criado: " + criado.descricao() + " — "
                + Formatos.moeda(criado.valor()) + " na obra " + criado.obraNome() + ".";
    }
}
