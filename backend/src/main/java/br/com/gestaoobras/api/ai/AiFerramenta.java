package br.com.gestaoobras.api.ai;

import java.util.Map;

/**
 * Declaração de ferramenta exposta ao modelo.
 *
 * @param parametros JSON Schema (subconjunto OpenAPI: type, properties, required, enum, description)
 */
public record AiFerramenta(String nome, String descricao, Map<String, Object> parametros) {}
