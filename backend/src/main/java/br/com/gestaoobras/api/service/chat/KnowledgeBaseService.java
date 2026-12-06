package br.com.gestaoobras.api.service.chat;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Base de conhecimento do assistente (RAG lexical).
 *
 * <p>Lê os Markdown de {@code classpath:knowledge/}, divide por seção ({@code ##}) e ranqueia com BM25.
 * Para a documentação de um produto (dezenas de seções, vocabulário controlado) o BM25 tem precisão
 * suficiente, custo zero e nenhuma dependência de embeddings. Para crescer, troque a implementação
 * de {@link #buscar} por um índice vetorial mantendo o contrato.
 */
@Slf4j
@Service
public class KnowledgeBaseService {

    private static final double K1 = 1.4;
    private static final double B = 0.75;
    private static final double SCORE_MINIMO = 1.0;

    private static final Set<String> STOPWORDS = Set.of(
            "a", "o", "as", "os", "um", "uma", "uns", "umas", "de", "da", "do", "das", "dos", "em", "na", "no",
            "nas", "nos", "por", "para", "pra", "com", "sem", "e", "ou", "que", "se", "como", "qual", "quais",
            "eu", "voce", "meu", "minha", "meus", "minhas", "seu", "sua", "isso", "esse", "essa", "este", "esta",
            "ao", "aos", "sao", "ser", "ter", "tem", "posso", "pode", "consigo", "fazer", "faco",
            "onde", "quando", "mais", "muito", "ja", "nao", "sim", "mim", "me", "lo", "la", "the", "how", "to");

    private final List<Trecho> trechos = new ArrayList<>();
    private final Map<String, Integer> frequenciaDocumentos = new HashMap<>();
    private double tamanhoMedio;

    public record Trecho(String fonte, String titulo, String conteudo, List<String> tokens) {}

    public record Resultado(String fonte, String titulo, String conteudo, double score) {}

    public KnowledgeBaseService() {
        carregar();
    }

    public int totalTrechos() {
        return trechos.size();
    }

    public List<Resultado> buscar(String consulta, int limite) {
        List<String> termos = tokenizar(consulta);
        if (termos.isEmpty() || trechos.isEmpty()) {
            return List.of();
        }
        int n = trechos.size();
        List<Resultado> resultados = new ArrayList<>();
        for (Trecho t : trechos) {
            Map<String, Integer> tf = new HashMap<>();
            t.tokens().forEach(tok -> tf.merge(tok, 1, Integer::sum));
            double score = 0;
            for (String termo : Set.copyOf(termos)) {
                Integer f = tf.get(termo);
                if (f == null) {
                    continue;
                }
                int df = frequenciaDocumentos.getOrDefault(termo, 0);
                double idf = Math.log(1 + (n - df + 0.5) / (df + 0.5));
                score += idf * (f * (K1 + 1)) / (f + K1 * (1 - B + B * t.tokens().size() / tamanhoMedio));
            }
            if (score >= SCORE_MINIMO) {
                resultados.add(new Resultado(t.fonte(), t.titulo(), t.conteudo(), score));
            }
        }
        resultados.sort(Comparator.comparingDouble(Resultado::score).reversed());
        return resultados.subList(0, Math.min(limite, resultados.size()));
    }

    private void carregar() {
        try {
            Resource[] arquivos = new PathMatchingResourcePatternResolver().getResources("classpath*:knowledge/*.md");
            Arrays.sort(arquivos, Comparator.comparing(r -> String.valueOf(r.getFilename())));
            for (Resource arquivo : arquivos) {
                try (InputStream in = arquivo.getInputStream()) {
                    indexar(arquivo.getFilename(), new String(in.readAllBytes(), StandardCharsets.UTF_8));
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Não foi possível carregar a base de conhecimento do assistente.", ex);
        }
        tamanhoMedio = trechos.stream().mapToInt(t -> t.tokens().size()).average().orElse(1);
        trechos.forEach(t -> Set.copyOf(t.tokens()).forEach(tok -> frequenciaDocumentos.merge(tok, 1, Integer::sum)));
        log.info("Base de conhecimento do assistente: {} trechos indexados", trechos.size());
    }

    private void indexar(String fonte, String markdown) {
        String tituloDocumento = "";
        String tituloSecao = null;
        StringBuilder corpo = new StringBuilder();
        for (String linha : markdown.split("\\R")) {
            if (linha.startsWith("# ")) {
                tituloDocumento = linha.substring(2).trim();
            } else if (linha.startsWith("## ")) {
                adicionar(fonte, tituloDocumento, tituloSecao, corpo);
                tituloSecao = linha.substring(3).trim();
                corpo.setLength(0);
            } else {
                corpo.append(linha).append('\n');
            }
        }
        adicionar(fonte, tituloDocumento, tituloSecao, corpo);
    }

    private void adicionar(String fonte, String doc, String secao, StringBuilder corpo) {
        String conteudo = corpo.toString().trim();
        if (secao == null || conteudo.isEmpty()) {
            return;
        }
        String titulo = doc + " › " + secao;
        // O título entra duas vezes no índice: termos do título pesam mais que os do corpo.
        List<String> tokens = tokenizar(titulo + " " + titulo + " " + conteudo);
        trechos.add(new Trecho(fonte, titulo, conteudo, tokens));
    }

    static List<String> tokenizar(String texto) {
        if (texto == null) {
            return List.of();
        }
        String normalizado = Normalizer.normalize(texto.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        List<String> tokens = new ArrayList<>();
        for (String bruto : normalizado.split("[^a-z0-9]+")) {
            if (bruto.length() < 2 || STOPWORDS.contains(bruto)) {
                continue;
            }
            tokens.add(radical(bruto));
        }
        return tokens;
    }

    /** Stemming leve para português: aproxima plural/singular e flexões comuns. */
    private static String radical(String p) {
        if (p.length() <= 4) {
            return p;
        }
        for (String sufixo : new String[]{"coes", "cao", "mente", "amento", "imento", "ados", "idas", "idos", "adas",
                "ado", "ada", "ido", "ida", "ais", "eis", "res", "es", "s"}) {
            if (p.endsWith(sufixo) && p.length() - sufixo.length() >= 4) {
                return p.substring(0, p.length() - sufixo.length());
            }
        }
        return p;
    }
}
