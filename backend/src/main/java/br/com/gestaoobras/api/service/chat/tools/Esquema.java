package br.com.gestaoobras.api.service.chat.tools;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Construtor enxuto de JSON Schema para declarar parâmetros de ferramentas. */
public final class Esquema {

    private final Map<String, Object> propriedades = new LinkedHashMap<>();
    private final java.util.List<String> obrigatorios = new java.util.ArrayList<>();

    public static Esquema objeto() {
        return new Esquema();
    }

    public Esquema texto(String nome, String descricao, boolean obrigatorio) {
        return prop(nome, Map.of("type", "string", "description", descricao), obrigatorio);
    }

    public Esquema inteiro(String nome, String descricao, boolean obrigatorio) {
        return prop(nome, Map.of("type", "integer", "description", descricao), obrigatorio);
    }

    public Esquema numero(String nome, String descricao, boolean obrigatorio) {
        return prop(nome, Map.of("type", "number", "description", descricao), obrigatorio);
    }

    public Esquema enumeracao(String nome, String descricao, boolean obrigatorio, Enum<?>... valores) {
        List<String> nomes = Arrays.stream(valores).map(Enum::name).toList();
        return prop(nome, Map.of("type", "string", "description", descricao, "enum", nomes), obrigatorio);
    }

    public Esquema enumeracao(String nome, String descricao, boolean obrigatorio, List<String> valores) {
        return prop(nome, Map.of("type", "string", "description", descricao, "enum", valores), obrigatorio);
    }

    private Esquema prop(String nome, Map<String, Object> def, boolean obrigatorio) {
        propriedades.put(nome, def);
        if (obrigatorio) {
            obrigatorios.add(nome);
        }
        return this;
    }

    public Map<String, Object> build() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", propriedades);
        if (!obrigatorios.isEmpty()) {
            schema.put("required", obrigatorios);
        }
        return schema;
    }
}
