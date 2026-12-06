package br.com.gestaoobras.api.service.chat.tools;

import br.com.gestaoobras.api.security.UsuarioAutenticado;
import br.com.gestaoobras.api.service.chat.KnowledgeBaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
class BuscarAjudaTool implements FerramentaConsulta {

    private final KnowledgeBaseService knowledgeBase;

    @Override
    public String nome() {
        return "buscar_ajuda";
    }

    @Override
    public String descricao() {
        return "Pesquisa a documentação oficial da plataforma (funcionalidades, passo a passo, regras de negócio, "
                + "perfis, problemas comuns). Use para qualquer dúvida sobre como o sistema funciona.";
    }

    @Override
    public Map<String, Object> parametros() {
        return Esquema.objeto().texto("consulta", "Pergunta ou palavras-chave em português", true).build();
    }

    @Override
    public ResultadoConsulta executar(Argumentos args, UsuarioAutenticado usuario) {
        var resultados = knowledgeBase.buscar(args.textoObrigatorio("consulta", 300), 4);
        if (resultados.isEmpty()) {
            return ResultadoConsulta.de(Map.of("encontrado", false,
                    "orientacao", "Nada na documentação cobre isso. Diga ao usuário que não encontrou e sugira falar com o administrador."));
        }
        List<Map<String, String>> trechos = resultados.stream()
                .map(r -> Map.of("titulo", r.titulo(), "conteudo", r.conteudo()))
                .toList();
        return new ResultadoConsulta(Map.of("encontrado", true, "trechos", trechos), null,
                resultados.stream().map(KnowledgeBaseService.Resultado::titulo).toList());
    }
}
