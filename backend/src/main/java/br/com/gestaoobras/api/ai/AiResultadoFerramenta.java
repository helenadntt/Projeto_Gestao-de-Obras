package br.com.gestaoobras.api.ai;

import java.util.Map;

public record AiResultadoFerramenta(String nome, Map<String, Object> resultado) {}
