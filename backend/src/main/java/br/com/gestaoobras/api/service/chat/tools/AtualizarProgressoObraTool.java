package br.com.gestaoobras.api.service.chat.tools;

import br.com.gestaoobras.api.domain.enums.StatusObra;
import br.com.gestaoobras.api.dto.obra.ObraResponseDTO;
import br.com.gestaoobras.api.dto.obra.ObraStatusUpdateDTO;
import br.com.gestaoobras.api.security.UsuarioAutenticado;
import br.com.gestaoobras.api.service.ObraService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
class AtualizarProgressoObraTool implements FerramentaAcao {

    private final ObraResolver obraResolver;
    private final ObraService obraService;
    private final ValidacaoDto validacao;
    private final ObjectMapper objectMapper;

    @Override
    public String nome() {
        return "atualizar_progresso_obra";
    }

    @Override
    public String descricao() {
        return "PREPARA a atualização do progresso físico (0 a 100%) e, opcionalmente, do status de uma obra, "
                + "para o usuário confirmar. CONCLUIDA define progresso 100% automaticamente.";
    }

    @Override
    public Map<String, Object> parametros() {
        return Esquema.objeto()
                .inteiro("obraId", "Id da obra (preferencial)", false)
                .texto("nomeObra", "Nome da obra, se o id não for conhecido", false)
                .inteiro("progressoPercentual", "Novo progresso físico de 0 a 100", false)
                .enumeracao("status", "Novo status (opcional; padrão: mantém o atual)", false, StatusObra.values())
                .build();
    }

    @Override
    public AcaoPreparada preparar(Argumentos args, UsuarioAutenticado usuario) {
        ObraResponseDTO obra = obraResolver.resolver(args);
        Integer progresso = args.inteiro("progressoPercentual", 0, 100);
        StatusObra status = args.enumeracao("status", StatusObra.class);
        if (progresso == null && status == null) {
            throw new FerramentaInvalidaException("Informe o novo progresso e/ou o novo status.");
        }
        StatusObra statusFinal = status != null ? status : obra.status();
        ObraStatusUpdateDTO dto = validacao.validar(new ObraStatusUpdateDTO(statusFinal, progresso, null));
        String progressoTexto = statusFinal == StatusObra.CONCLUIDA ? "100% (conclusão)"
                : progresso != null ? obra.progressoPercentual() + "% → " + progresso + "%"
                : obra.progressoPercentual() + "% (sem alteração)";
        String resumo = String.join("\n",
                "Obra: " + obra.nome(),
                "Progresso físico: " + progressoTexto,
                "Status: " + (statusFinal == obra.status() ? statusFinal + " (sem alteração)" : obra.status() + " → " + statusFinal));
        return new AcaoPreparada("Atualizar obra", resumo,
                objectMapper.valueToTree(Map.of("obraId", obra.id(), "atualizacao", dto)));
    }

    @Override
    public String executar(JsonNode argumentos, UsuarioAutenticado usuario) {
        Long obraId = argumentos.path("obraId").asLong();
        ObraStatusUpdateDTO dto = validacao.validar(
                objectMapper.convertValue(argumentos.path("atualizacao"), ObraStatusUpdateDTO.class));
        ObraResponseDTO o = obraService.atualizarStatus(obraId, dto);
        return "Obra " + o.nome() + " atualizada: " + o.progressoPercentual() + "% concluída, status " + o.status() + ".";
    }
}
