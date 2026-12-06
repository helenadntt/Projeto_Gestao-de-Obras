package br.com.gestaoobras.api.service.chat.tools;

import br.com.gestaoobras.api.domain.enums.StatusObra;
import br.com.gestaoobras.api.dto.obra.ObraResponseDTO;
import br.com.gestaoobras.api.security.UsuarioAutenticado;
import br.com.gestaoobras.api.service.ObraService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
class ListarObrasTool implements FerramentaConsulta {

    private static final int LIMITE = 20;

    private final ObraService obraService;

    @Override
    public String nome() {
        return "listar_obras";
    }

    @Override
    public String descricao() {
        return "Lista obras (id, nome, cliente, status, progresso, prazo, orçamento), com filtro opcional por status "
                + "e por trecho do nome/cliente. Use para descobrir o obraId antes de outras ferramentas.";
    }

    @Override
    public Map<String, Object> parametros() {
        return Esquema.objeto()
                .enumeracao("status", "Filtrar por status", false, StatusObra.values())
                .texto("busca", "Trecho do nome da obra ou do cliente", false)
                .build();
    }

    @Override
    public ResultadoConsulta executar(Argumentos args, UsuarioAutenticado usuario) {
        Page<ObraResponseDTO> pagina = obraService.listar(
                args.enumeracao("status", StatusObra.class),
                args.texto("busca", 150),
                PageRequest.of(0, LIMITE, Sort.by("nome")));
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("total", pagina.getTotalElements());
        dados.put("exibindo", pagina.getNumberOfElements());
        dados.put("obras", pagina.getContent().stream().map(o -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", o.id());
            m.put("nome", o.nome());
            m.put("cliente", o.cliente());
            m.put("status", o.status());
            m.put("progressoPercentual", o.progressoPercentual());
            m.put("previsaoFim", Formatos.data(o.previsaoFim()));
            m.put("atrasada", o.atrasada());
            m.put("orcamentoPrevisto", Formatos.moeda(o.orcamentoPrevisto()));
            return m;
        }).toList());
        return ResultadoConsulta.de(dados);
    }
}
