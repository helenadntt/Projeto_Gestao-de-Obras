package br.com.gestaoobras.api.ai;

import br.com.gestaoobras.api.ai.gemini.GeminiChatProvider;
import br.com.gestaoobras.api.ai.gemini.GeminiClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GeminiChatProviderTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void mapeiaFunctionCallEDevolveTurnoDoModeloComFunctionResponse() throws Exception {
        GeminiClient client = mock(GeminiClient.class);
        when(client.generateContent(any())).thenReturn(
                mapper.readTree("""
                        {"candidates":[{"content":{"role":"model","parts":[
                          {"functionCall":{"name":"listar_obras","args":{"busca":"Solar"}},"thoughtSignature":"abc"}
                        ]}}]}"""),
                mapper.readTree("""
                        {"candidates":[{"content":{"role":"model","parts":[{"text":"Pronto."}]}}]}"""));

        GeminiChatProvider provider = new GeminiChatProvider(client, mapper);
        AiConversa conversa = provider.iniciar("regras",
                List.of(new AiMensagem(AiMensagem.Papel.USUARIO, "quais obras?")),
                List.of(new AiFerramenta("listar_obras", "lista", Map.of("type", "object",
                                "properties", Map.of("busca", Map.of("type", "string")))),
                        new AiFerramenta("resumo_geral", "resumo", Map.of("type", "object", "properties", Map.of()))));

        AiResposta primeira = conversa.gerar();
        assertThat(primeira.chamadas()).hasSize(1);
        assertThat(primeira.chamadas().getFirst().argumentos().get("busca").asText()).isEqualTo("Solar");

        conversa.responderFerramentas(List.of(new AiResultadoFerramenta("listar_obras", Map.of("total", 1))));
        assertThat(conversa.gerar().texto()).isEqualTo("Pronto.");

        ArgumentCaptor<Object> corpo = ArgumentCaptor.forClass(Object.class);
        verify(client, times(2)).generateContent(corpo.capture());
        JsonNode enviado = mapper.valueToTree(corpo.getAllValues().get(1));
        assertThat(enviado.at("/systemInstruction/parts/0/text").asText()).isEqualTo("regras");
        assertThat(enviado.at("/contents/1/parts/0/thoughtSignature").asText()).as("preserva assinatura").isEqualTo("abc");
        assertThat(enviado.at("/contents/2/parts/0/functionResponse/name").asText()).isEqualTo("listar_obras");
        assertThat(enviado.at("/tools/0/functionDeclarations/1/parameters").isMissingNode())
                .as("ferramenta sem parâmetros não envia schema vazio").isTrue();
    }
}
