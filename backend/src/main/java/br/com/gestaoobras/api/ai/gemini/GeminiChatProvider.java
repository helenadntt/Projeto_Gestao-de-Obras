package br.com.gestaoobras.api.ai.gemini;

import br.com.gestaoobras.api.ai.AiChamadaFerramenta;
import br.com.gestaoobras.api.ai.AiChatProvider;
import br.com.gestaoobras.api.ai.AiConversa;
import br.com.gestaoobras.api.ai.AiFerramenta;
import br.com.gestaoobras.api.ai.AiMensagem;
import br.com.gestaoobras.api.ai.AiResposta;
import br.com.gestaoobras.api.ai.AiResultadoFerramenta;
import br.com.gestaoobras.api.ai.AiIndisponivelException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Implementação Gemini com function calling nativo (generateContent + functionDeclarations). */
@Component
@RequiredArgsConstructor
public class GeminiChatProvider implements AiChatProvider {

    private final GeminiClient client;
    private final ObjectMapper objectMapper;

    @Override
    public boolean isDisponivel() {
        return client.isConfigurado();
    }

    @Override
    public String identificacao() {
        return "gemini:" + client.modelo();
    }

    @Override
    public AiConversa iniciar(String instrucoesSistema, List<AiMensagem> historico, List<AiFerramenta> ferramentas) {
        return new Conversa(instrucoesSistema, historico, ferramentas);
    }

    private final class Conversa implements AiConversa {

        private final ObjectNode corpo;
        private final ArrayNode contents;

        Conversa(String instrucoes, List<AiMensagem> historico, List<AiFerramenta> ferramentas) {
            corpo = objectMapper.createObjectNode();
            corpo.putObject("systemInstruction").putArray("parts").addObject().put("text", instrucoes);
            contents = corpo.putArray("contents");
            for (AiMensagem m : historico) {
                ObjectNode c = contents.addObject();
                c.put("role", m.papel() == AiMensagem.Papel.USUARIO ? "user" : "model");
                c.putArray("parts").addObject().put("text", m.texto());
            }
            if (!ferramentas.isEmpty()) {
                ArrayNode decls = corpo.putArray("tools").addObject().putArray("functionDeclarations");
                for (AiFerramenta f : ferramentas) {
                    ObjectNode d = decls.addObject();
                    d.put("name", f.nome());
                    d.put("description", f.descricao());
                    Object props = f.parametros().get("properties");
                    // A API rejeita "parameters" de tipo objeto sem propriedades: omitimos nesse caso.
                    if (props instanceof Map<?, ?> m && !m.isEmpty()) {
                        d.set("parameters", objectMapper.valueToTree(f.parametros()));
                    }
                }
            }
            ObjectNode config = corpo.putObject("generationConfig");
            config.put("temperature", 0.2);
            config.put("maxOutputTokens", 2048);
        }

        @Override
        public AiResposta gerar() {
            JsonNode resposta = client.generateContent(corpo);
            JsonNode candidato = resposta.path("candidates").path(0);
            JsonNode content = candidato.path("content");
            if (content.isMissingNode() || !content.has("parts")) {
                String motivo = candidato.path("finishReason").asText(resposta.path("promptFeedback").path("blockReason").asText("desconhecido"));
                throw new AiIndisponivelException("O modelo não retornou conteúdo (motivo: " + motivo + ").");
            }
            // Devolve o turno do modelo exatamente como recebido (preserva thoughtSignature dos modelos 2.5).
            ObjectNode turno = content.deepCopy();
            turno.put("role", "model");
            contents.add(turno);

            StringBuilder texto = new StringBuilder();
            List<AiChamadaFerramenta> chamadas = new ArrayList<>();
            for (JsonNode part : content.path("parts")) {
                if (part.has("functionCall")) {
                    JsonNode call = part.get("functionCall");
                    JsonNode args = call.path("args");
                    chamadas.add(new AiChamadaFerramenta(
                            call.path("name").asText(),
                            args.isObject() ? (ObjectNode) args.deepCopy() : objectMapper.createObjectNode()));
                } else if (part.has("text") && !part.path("thought").asBoolean(false)) {
                    texto.append(part.get("text").asText());
                }
            }
            return new AiResposta(texto.toString().trim(), chamadas);
        }

        @Override
        public void responderFerramentas(List<AiResultadoFerramenta> resultados) {
            ObjectNode turno = contents.addObject();
            turno.put("role", "user");
            ArrayNode parts = turno.putArray("parts");
            for (AiResultadoFerramenta r : resultados) {
                ObjectNode fr = parts.addObject().putObject("functionResponse");
                fr.put("name", r.nome());
                fr.set("response", objectMapper.valueToTree(Map.of("conteudo", r.resultado())));
            }
        }
    }
}
