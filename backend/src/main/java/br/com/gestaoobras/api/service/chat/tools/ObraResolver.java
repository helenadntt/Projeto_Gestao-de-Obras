package br.com.gestaoobras.api.service.chat.tools;

import br.com.gestaoobras.api.dto.obra.ObraResponseDTO;
import br.com.gestaoobras.api.service.ObraService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/** Resolve a obra por id ou por nome, pedindo esclarecimento quando o nome é ambíguo. */
@Component
@RequiredArgsConstructor
class ObraResolver {

    private final ObraService obraService;

    ObraResponseDTO resolver(Argumentos args) {
        Long id = args.id("obraId");
        if (id != null) {
            return obraService.buscarDetalhesPorId(id).obra();
        }
        String nome = args.texto("nomeObra", 150);
        if (nome == null) {
            throw new FerramentaInvalidaException("Informe obraId ou nomeObra.");
        }
        List<ObraResponseDTO> candidatas = obraService.listar(null, nome, PageRequest.of(0, 6)).getContent();
        if (candidatas.isEmpty()) {
            throw new FerramentaInvalidaException("Nenhuma obra encontrada com o nome '" + nome + "'. Use listar_obras.");
        }
        if (candidatas.size() > 1) {
            ObraResponseDTO exata = candidatas.stream().filter(o -> o.nome().equalsIgnoreCase(nome)).findFirst().orElse(null);
            if (exata != null) {
                return exata;
            }
            String opcoes = candidatas.stream().map(o -> o.nome() + " (id " + o.id() + ")").collect(Collectors.joining("; "));
            throw new FerramentaInvalidaException("Mais de uma obra corresponde a '" + nome + "': " + opcoes
                    + ". Pergunte ao usuário qual delas.");
        }
        return candidatas.getFirst();
    }
}
