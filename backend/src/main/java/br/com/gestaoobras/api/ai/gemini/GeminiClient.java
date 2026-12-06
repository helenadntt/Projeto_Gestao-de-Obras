package br.com.gestaoobras.api.ai.gemini;

import br.com.gestaoobras.api.ai.AiIndisponivelException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Cliente HTTP único para a API Gemini (generateContent), compartilhado pelo OCR de notas e pelo assistente.
 * A chave vai no header {@code x-goog-api-key} (nunca na URL, que acaba em logs de proxy).
 * Repete com backoff exponencial apenas em erros transitórios (429, 500, 502, 503, 504 e falhas de rede).
 */
@Slf4j
@Component
public class GeminiClient {

    private static final String AI_STUDIO_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final String VERTEX_EXPRESS_BASE_URL = "https://aiplatform.googleapis.com/v1/publishers/google/models/";
    private static final int MAX_TENTATIVAS = 3;

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String apiKey;
    private final String modelo;
    private final Duration timeout;

    public GeminiClient(
            ObjectMapper objectMapper,
            @Value("${app.ai.gemini-api-key:}") String apiKey,
            @Value("${app.ai.gemini-model:gemini-2.5-flash}") String modelo,
            @Value("${app.ai.timeout:PT45S}") Duration timeout) {
        this.objectMapper = objectMapper;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.modelo = modelo;
        this.timeout = timeout;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public boolean isConfigurado() {
        return !apiKey.isEmpty();
    }

    public String modelo() {
        return modelo;
    }

    /** Envia o corpo (já no formato da API) e devolve o JSON de resposta. */
    public JsonNode generateContent(Object corpo) {
        if (!isConfigurado()) {
            throw new AiIndisponivelException("GEMINI_API_KEY não configurada.");
        }
        String json;
        try {
            json = objectMapper.writeValueAsString(corpo);
        } catch (IOException ex) {
            throw new IllegalArgumentException("Corpo inválido para a API Gemini.", ex);
        }
        String baseUrl = apiKey.startsWith("AQ.") ? VERTEX_EXPRESS_BASE_URL : AI_STUDIO_BASE_URL;
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + modelo + ":generateContent"))
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        RuntimeException ultimoErro = null;
        for (int tentativa = 1; tentativa <= MAX_TENTATIVAS; tentativa++) {
            try {
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                int status = response.statusCode();
                if (status == 200) {
                    return objectMapper.readTree(response.body());
                }
                if (!isTransitorio(status)) {
                    log.warn("Gemini respondeu {} (não transitório)", status);
                    throw new AiIndisponivelException("O provedor de IA recusou a requisição (HTTP " + status + ").");
                }
                log.warn("Gemini respondeu {} na tentativa {}/{}", status, tentativa, MAX_TENTATIVAS);
                ultimoErro = new AiIndisponivelException("O provedor de IA está sobrecarregado (HTTP " + status + ").");
            } catch (IOException ex) {
                log.warn("Falha de rede com Gemini na tentativa {}/{}: {}", tentativa, MAX_TENTATIVAS, ex.getMessage());
                ultimoErro = new AiIndisponivelException("Não foi possível contatar o provedor de IA.", ex);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new AiIndisponivelException("Requisição ao provedor de IA interrompida.", ex);
            }
            if (tentativa < MAX_TENTATIVAS) {
                aguardar(tentativa);
            }
        }
        throw ultimoErro;
    }

    private static boolean isTransitorio(int status) {
        return status == 429 || status == 500 || status == 502 || status == 503 || status == 504;
    }

    private static void aguardar(int tentativa) {
        try {
            Thread.sleep(500L * (1L << (tentativa - 1)));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
