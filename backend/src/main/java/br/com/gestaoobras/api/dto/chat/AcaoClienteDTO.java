package br.com.gestaoobras.api.dto.chat;

/** Ação executada pela interface (não pelo backend), como navegar para uma rota interna. */
public record AcaoClienteDTO(String tipo, String rota, String rotulo) {}
