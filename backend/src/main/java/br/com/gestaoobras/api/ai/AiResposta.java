package br.com.gestaoobras.api.ai;

import java.util.List;

public record AiResposta(String texto, List<AiChamadaFerramenta> chamadas) {

    public boolean temChamadas() {
        return chamadas != null && !chamadas.isEmpty();
    }
}
