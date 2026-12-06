package br.com.gestaoobras.api.support;

import br.com.gestaoobras.api.domain.entity.Usuario;
import br.com.gestaoobras.api.domain.enums.PerfilUsuario;
import br.com.gestaoobras.api.repository.UsuarioRepository;
import br.com.gestaoobras.api.security.UsuarioAuthenticationToken;
import br.com.gestaoobras.api.security.UsuarioAutenticado;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithSecurityContextFactory;

public class ComUsuarioSecurityContextFactory implements WithSecurityContextFactory<ComUsuario> {

    @Autowired
    private ObjectProvider<UsuarioRepository> repositoryProvider;

    @Override
    public SecurityContext createSecurityContext(ComUsuario anotacao) {
        PerfilUsuario perfil = anotacao.perfil();
        String email = !anotacao.email().isBlank()
                ? anotacao.email()
                : perfil.name().toLowerCase() + "-teste@gestaoobras.local";

        UsuarioRepository repository = repositoryProvider.getIfAvailable();
        UsuarioAutenticado principal;
        if (repository == null) {
            principal = new UsuarioAutenticado(1L, "Teste", email, perfil);
        } else {
            Usuario usuario = repository.findByEmailIgnoreCase(email).orElseGet(() -> repository.save(Usuario.builder()
                    .nome("Teste " + perfil.name())
                    .email(email)
                    .senhaHash("$2a$04$naoUsadoNosTestesPorqueOContextoEMontadoDiretamente1234")
                    .perfil(perfil)
                    .ativo(true)
                    .build()));
            principal = UsuarioAutenticado.de(usuario);
        }

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsuarioAuthenticationToken(principal, null));
        return context;
    }
}
