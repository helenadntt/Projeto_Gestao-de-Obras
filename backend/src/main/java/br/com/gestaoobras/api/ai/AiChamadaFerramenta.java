package br.com.gestaoobras.api.ai;

import com.fasterxml.jackson.databind.node.ObjectNode;

public record AiChamadaFerramenta(String nome, ObjectNode argumentos) {}
