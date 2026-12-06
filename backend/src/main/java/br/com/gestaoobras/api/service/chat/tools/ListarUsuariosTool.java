package br.com.gestaoobras.api.service.chat.tools;

import br.com.gestaoobras.api.security.UsuarioAutenticado;
import br.com.gestaoobras.api.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

/** Exclusiva de ADMIN: nem é declarada ao modelo quando quem conversa é um usuário comum. */
@Component
@RequiredArgsConstructor
class ListarUsuariosTool implements FerramentaConsulta {

    private final UsuarioService usuarioService;

    @Override
    public String nome() {
        return "listar_usuarios";
    }

    @Override
    public String descricao() {
        return "Lista os usuários da empresa (nome, e-mail, perfil, ativo). Somente administradores.";
    }

    @Override
    public Map<String, Object> parametros() {
        return Esquema.objeto().build();
    }

    @Override
    public boolean somenteAdmin() {
        return true;
    }

    @Override
    public ResultadoConsulta executar(Argumentos args, UsuarioAutenticado usuario) {
        return ResultadoConsulta.de(Map.of("usuarios", usuarioService.listar().stream()
                .map(u -> Map.of("nome", u.nome(), "email", u.email(), "perfil", u.perfil(), "ativo", u.ativo()))
                .toList()));
    }
}
