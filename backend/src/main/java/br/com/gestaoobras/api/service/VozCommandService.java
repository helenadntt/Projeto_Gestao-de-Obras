package br.com.gestaoobras.api.service;

import br.com.gestaoobras.api.domain.entity.CentroCusto;
import br.com.gestaoobras.api.domain.entity.Obra;
import br.com.gestaoobras.api.domain.enums.AcaoVoz;
import br.com.gestaoobras.api.domain.enums.StatusObra;
import br.com.gestaoobras.api.domain.enums.StatusPagamento;
import br.com.gestaoobras.api.domain.enums.TipoLancamento;
import br.com.gestaoobras.api.dto.lancamento.LancamentoRequestDTO;
import br.com.gestaoobras.api.dto.lancamento.LancamentoResponseDTO;
import br.com.gestaoobras.api.dto.obra.ObraResponseDTO;
import br.com.gestaoobras.api.dto.obra.ObraStatusUpdateDTO;
import br.com.gestaoobras.api.dto.voz.ComandoVozInterpretadoDTO;
import br.com.gestaoobras.api.dto.voz.ComandoVozRequestDTO;
import br.com.gestaoobras.api.exception.BusinessRuleException;
import br.com.gestaoobras.api.repository.CentroCustoRepository;
import br.com.gestaoobras.api.repository.ObraRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class VozCommandService {

    private static final Pattern PERCENT_PATTERN = Pattern.compile(
            "(\\d{1,3})\\s*(?:%|por\\s*cento|porcento)",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern VALOR_NUM_PATTERN = Pattern.compile(
            "(?:r\\$\\s*)?([0-9]{1,3}(?:\\.[0-9]{3})*,[0-9]{1,2}|[0-9]+,[0-9]{1,2}|[0-9]{1,3}(?:\\.[0-9]{3})+|[0-9]+)(?:\\s*(mil))?(?:\\s*(?:reais|real))?",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern DATA_BR_PATTERN = Pattern.compile("\\b(\\d{2}/\\d{2}/\\d{4})\\b");

    private final ObraRepository obraRepository;
    private final CentroCustoRepository centroCustoRepository;
    private final LancamentoFinanceiroService lancamentoService;
    private final ObraService obraService;

    @Transactional
    public ComandoVozInterpretadoDTO interpretar(ComandoVozRequestDTO request) {
        String raw = request.transcricao().trim();
        String norm = normalize(raw);

        List<Obra> obras = obraRepository.findAll();
        Obra obraAlvo = resolverObra(norm, request.obraIdPadrao(), obras);

        if (isComandoProgresso(norm)) {
            return processarProgresso(raw, norm, obraAlvo, request.executarAutomaticamente());
        }

        return processarLancamento(raw, norm, obraAlvo, request.executarAutomaticamente());
    }

    private boolean isComandoProgresso(String norm) {
        return norm.contains("progresso")
                || norm.contains("andamento")
                || norm.contains("avanco")
                || norm.contains("por cento")
                || norm.contains("%")
                || norm.contains("concluir obra")
                || norm.contains("paralisar obra")
                || norm.contains("pausar obra");
    }

    private ComandoVozInterpretadoDTO processarProgresso(
            String raw,
            String norm,
            Obra obraAlvo,
            boolean executar
    ) {
        Integer progresso = extrairPercentual(norm);
        StatusObra status = detectarStatusObra(norm, progresso, obraAlvo);

        boolean executado = false;
        Long registroId = null;
        String resumo;

        if (executar) {
            if (obraAlvo == null) {
                throw new BusinessRuleException("Não foi possível identificar qual obra atualizar. Informe o nome da obra na fala.");
            }
            ObraResponseDTO atualizada = obraService.atualizarStatus(
                    obraAlvo.getId(),
                    new ObraStatusUpdateDTO(status, progresso, null)
            );
            executado = true;
            registroId = atualizada.id();
            resumo = String.format(
                    "Obra '%s' atualizada para status %s com %d%% de progresso.",
                    atualizada.nome(), atualizada.status(), atualizada.progressoPercentual()
            );
        } else {
            resumo = obraAlvo != null
                    ? String.format("Atualizar obra '%s' para %s (%s%%).", obraAlvo.getNome(), status, progresso != null ? progresso : obraAlvo.getProgressoPercentual())
                    : "Comando de progresso detectado, mas nenhuma obra foi identificada.";
        }

        return new ComandoVozInterpretadoDTO(
                AcaoVoz.ATUALIZAR_PROGRESSO_OBRA,
                raw,
                obraAlvo != null ? obraAlvo.getId() : null,
                obraAlvo != null ? obraAlvo.getNome() : null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                status,
                progresso,
                "HEURISTICA_PTBR",
                executado,
                registroId,
                resumo
        );
    }

    private ComandoVozInterpretadoDTO processarLancamento(
            String raw,
            String norm,
            Obra obraAlvo,
            boolean executar
    ) {
        BigDecimal valor = extrairValor(norm);
        if (valor == null || valor.compareTo(BigDecimal.ZERO) <= 0) {
            if (executar) {
                throw new BusinessRuleException("Não foi possível identificar o valor monetário no comando de voz.");
            }
            return new ComandoVozInterpretadoDTO(
                    AcaoVoz.DESCONHECIDO,
                    raw,
                    obraAlvo != null ? obraAlvo.getId() : null,
                    obraAlvo != null ? obraAlvo.getNome() : null,
                    null, null, null, null, raw, LocalDate.now(),
                    StatusPagamento.PENDENTE, null, null,
                    "HEURISTICA_PTBR", false, null,
                    "Não foi possível identificar um valor monetário ou ação clara na transcrição."
            );
        }

        TipoLancamento tipo = detectarTipoLancamento(norm);
        StatusPagamento statusPagamento = detectarStatusPagamento(norm);
        LocalDate data = extrairData(norm);
        List<CentroCusto> centros = centroCustoRepository.findAllByAtivoTrueOrderByNomeAsc();
        CentroCusto centroCusto = resolverCentroCusto(norm, tipo, centros);
        String descricao = extrairDescricao(raw);

        boolean executado = false;
        Long registroId = null;
        String resumo;

        if (executar) {
            if (obraAlvo == null) {
                throw new BusinessRuleException("Não foi possível identificar a obra para registrar o lançamento.");
            }
            LancamentoResponseDTO criado = lancamentoService.criar(new LancamentoRequestDTO(
                    obraAlvo.getId(),
                    centroCusto != null ? centroCusto.getId() : null,
                    descricao,
                    tipo,
                    valor,
                    data,
                    statusPagamento == StatusPagamento.PAGO ? data : null,
                    statusPagamento,
                    null,
                    "Registrado por comando de voz: \"" + raw + "\""
            ));
            executado = true;
            registroId = criado.id();
            resumo = String.format(
                    "%s de R$ %s registrada na obra '%s' (Lançamento #%d).",
                    tipo, valor.setScale(2, RoundingMode.HALF_UP), obraAlvo.getNome(), criado.id()
            );
        } else {
            resumo = String.format(
                    "Pronto para registrar %s de R$ %s%s.",
                    tipo,
                    valor.setScale(2, RoundingMode.HALF_UP),
                    obraAlvo != null ? " na obra '" + obraAlvo.getNome() + "'" : " (selecione a obra)"
            );
        }

        return new ComandoVozInterpretadoDTO(
                AcaoVoz.CRIAR_LANCAMENTO,
                raw,
                obraAlvo != null ? obraAlvo.getId() : null,
                obraAlvo != null ? obraAlvo.getNome() : null,
                centroCusto != null ? centroCusto.getId() : null,
                centroCusto != null ? centroCusto.getNome() : null,
                tipo,
                valor,
                descricao,
                data,
                statusPagamento,
                null,
                null,
                "HEURISTICA_PTBR",
                executado,
                registroId,
                resumo
        );
    }

    private Obra resolverObra(String norm, Long obraIdPadrao, List<Obra> obras) {
        if (obras.isEmpty()) {
            return null;
        }
        Obra melhor = null;
        int melhorScore = 0;

        for (Obra obra : obras) {
            String nomeNorm = normalize(obra.getNome());
            if (norm.contains(nomeNorm)) {
                return obra;
            }
            int score = 0;
            for (String token : nomeNorm.split("\\s+")) {
                if (token.length() >= 4 && norm.contains(token)) {
                    score += token.length();
                }
            }
            if (score > melhorScore) {
                melhorScore = score;
                melhor = obra;
            }
        }

        if (melhor != null && melhorScore >= 4) {
            return melhor;
        }

        if (obraIdPadrao != null) {
            return obras.stream().filter(o -> o.getId().equals(obraIdPadrao)).findFirst().orElse(null);
        }
        return obras.size() == 1 ? obras.getFirst() : null;
    }

    private CentroCusto resolverCentroCusto(String norm, TipoLancamento tipo, List<CentroCusto> centros) {
        if (centros.isEmpty()) {
            return null;
        }
        for (CentroCusto cc : centros) {
            String ccNorm = normalize(cc.getNome());
            if (norm.contains(ccNorm)) {
                return cc;
            }
        }
        String keywordTarget = null;
        if (tipo == TipoLancamento.RECEITA || norm.contains("aporte") || norm.contains("medicao")) {
            keywordTarget = "aporte";
        } else if (norm.contains("cimento") || norm.contains("areia") || norm.contains("tijolo")
                || norm.contains("aco") || norm.contains("tinta") || norm.contains("material")
                || norm.contains("materiais") || norm.contains("concreto") || norm.contains("porcelanato")) {
            keywordTarget = "materiais";
        } else if (norm.contains("pedreiro") || norm.contains("diaria") || norm.contains("mao de obra")
                || norm.contains("salario") || norm.contains("empreiteiro")) {
            keywordTarget = "mao de obra";
        } else if (norm.contains("betoneira") || norm.contains("andaime") || norm.contains("locacao")
                || norm.contains("equipamento") || norm.contains("maquina") || norm.contains("grua")) {
            keywordTarget = "equipamentos";
        } else if (norm.contains("alvara") || norm.contains("projeto") || norm.contains("licenca")
                || norm.contains("taxa") || norm.contains("art")) {
            keywordTarget = "projetos";
        } else if (norm.contains("cacamba") || norm.contains("entulho") || norm.contains("eletric")
                || norm.contains("terceiriz") || norm.contains("limpeza")) {
            keywordTarget = "terceirizados";
        }

        if (keywordTarget != null) {
            String target = keywordTarget;
            return centros.stream()
                    .filter(cc -> normalize(cc.getNome()).contains(target))
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    private TipoLancamento detectarTipoLancamento(String norm) {
        if (norm.contains("receita") || norm.contains("recebi") || norm.contains("recebimento")
                || norm.contains("entrada") || norm.contains("aporte") || norm.contains("medicao")) {
            return TipoLancamento.RECEITA;
        }
        return TipoLancamento.DESPESA;
    }

    private StatusPagamento detectarStatusPagamento(String norm) {
        if (norm.contains("pendente") || norm.contains("a pagar") || norm.contains("a receber")
                || norm.contains("fiado") || norm.contains("parcela futura")) {
            return StatusPagamento.PENDENTE;
        }
        if (norm.contains("pago") || norm.contains("paguei") || norm.contains("recebi")
                || norm.contains("quitado") || norm.contains("comprei") || norm.contains("pix")) {
            return StatusPagamento.PAGO;
        }
        return StatusPagamento.PENDENTE;
    }

    private StatusObra detectarStatusObra(String norm, Integer progresso, Obra obra) {
        if (norm.contains("concluir") || norm.contains("concluida") || norm.contains("finalizada")
                || (progresso != null && progresso >= 100)) {
            return StatusObra.CONCLUIDA;
        }
        if (norm.contains("paralisar") || norm.contains("paralisada") || norm.contains("pausar")) {
            return StatusObra.PARALISADA;
        }
        if (norm.contains("planejamento")) {
            return StatusObra.PLANEJAMENTO;
        }
        if (norm.contains("cancelar") || norm.contains("cancelada")) {
            return StatusObra.CANCELADA;
        }
        return obra != null && obra.getStatus() == StatusObra.EM_ANDAMENTO
                ? StatusObra.EM_ANDAMENTO
                : StatusObra.EM_ANDAMENTO;
    }

    private Integer extrairPercentual(String norm) {
        Matcher m = PERCENT_PATTERN.matcher(norm);
        if (m.find()) {
            int val = Integer.parseInt(m.group(1));
            return Math.max(0, Math.min(100, val));
        }
        if (norm.contains("concluir") || norm.contains("concluida")) {
            return 100;
        }
        return null;
    }

    private BigDecimal extrairValor(String norm) {
        // Remove datas antes de buscar números
        String semDatas = DATA_BR_PATTERN.matcher(norm).replaceAll(" ");
        Matcher m = VALOR_NUM_PATTERN.matcher(semDatas);
        BigDecimal melhor = null;

        while (m.find()) {
            String rawNum = m.group(1);
            boolean temMil = m.group(2) != null;
            BigDecimal parsed = parsePtBrNumber(rawNum);
            if (parsed == null) {
                continue;
            }
            if (temMil) {
                parsed = parsed.multiply(BigDecimal.valueOf(1000));
            }
            if (melhor == null || parsed.compareTo(melhor) > 0) {
                melhor = parsed;
            }
        }
        return melhor != null ? melhor.setScale(2, RoundingMode.HALF_UP) : null;
    }

    private LocalDate extrairData(String norm) {
        if (norm.contains("ontem")) {
            return LocalDate.now().minusDays(1);
        }
        if (norm.contains("amanha")) {
            return LocalDate.now().plusDays(1);
        }
        Matcher m = DATA_BR_PATTERN.matcher(norm);
        if (m.find()) {
            try {
                return LocalDate.parse(m.group(1), DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            } catch (Exception ignored) {
                // fallback hoje
            }
        }
        return LocalDate.now();
    }

    private String extrairDescricao(String raw) {
        String cleaned = raw.trim();
        return cleaned.length() > 200 ? cleaned.substring(0, 200) : cleaned;
    }

    private BigDecimal parsePtBrNumber(String raw) {
        try {
            String s = raw.trim();
            if (s.contains(",")) {
                s = s.replace(".", "").replace(",", ".");
            } else if (s.matches("\\d{1,3}(\\.\\d{3})+")) {
                s = s.replace(".", "");
            }
            return new BigDecimal(s);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String normalize(String text) {
        if (text == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(text, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
}
