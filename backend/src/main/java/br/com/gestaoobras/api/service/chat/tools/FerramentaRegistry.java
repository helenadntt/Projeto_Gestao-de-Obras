package br.com.gestaoobras.api.service.chat.tools;

import br.com.gestaoobras.api.ai.AiFerramenta;
import br.com.gestaoobras.api.security.UsuarioAutenticado;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Catálogo das ferramentas permitidas, filtrado pelo perfil de quem conversa. */
@Component
public class FerramentaRegistry {

    private final Map<String, FerramentaChat> porNome;

    public FerramentaRegistry(List<FerramentaChat> ferramentas) {
        this.porNome = ferramentas.stream()
                .collect(Collectors.toUnmodifiableMap(FerramentaChat::nome, Function.identity()));
    }

    public List<AiFerramenta> declaracoesPara(UsuarioAutenticado usuario) {
        return porNome.values().stream()
                .filter(f -> f.permitidaPara(usuario))
                .sorted(Comparator.comparing(FerramentaChat::nome))
                .map(f -> new AiFerramenta(f.nome(), f.descricao(), f.parametros()))
                .toList();
    }

    /** Revalida a permissão na execução: o modelo pode "inventar" uma chamada a ferramenta não declarada. */
    public FerramentaChat obter(String nome, UsuarioAutenticado usuario) {
        FerramentaChat f = porNome.get(nome);
        if (f == null || !f.permitidaPara(usuario)) {
            throw new FerramentaInvalidaException("Ferramenta indisponível: " + nome + ".");
        }
        return f;
    }
}
