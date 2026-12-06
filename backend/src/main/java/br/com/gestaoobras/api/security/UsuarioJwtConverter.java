package br.com.gestaoobras.api.security;

import br.com.gestaoobras.api.domain.entity.Usuario;
import br.com.gestaoobras.api.repository.UsuarioRepository;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

import java.time.Instant;

/**
 * Converte o JWT em usuário autenticado consultando o banco a cada requisição.
 * Assim, desativar um usuário, trocar o perfil ou a senha revoga os tokens já emitidos
 * imediatamente (o perfil vem do banco, nunca do token).
 *
 * <p>Instanciado pela {@link SecurityConfig} (e não como @Component) porque beans do tipo
 * {@code Converter} são registrados automaticamente no MVC e nos slices {@code @WebMvcTest}.
 */
public class UsuarioJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UsuarioRepository usuarioRepository;

    public UsuarioJwtConverter(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        if (!TokenService.ISSUER.equals(jwt.getClaimAsString("iss"))) {
            throw new InvalidBearerTokenException("Emissor do token inválido.");
        }
        Long id;
        try {
            id = Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException ex) {
            throw new InvalidBearerTokenException("Token inválido.");
        }
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new InvalidBearerTokenException("Usuário do token não existe mais."));
        if (!usuario.isAtivo()) {
            throw new DisabledException("Usuário desativado.");
        }
        Instant emitidoEm = jwt.getIssuedAt();
        if (emitidoEm == null || emitidoEm.isBefore(usuario.getCredenciaisAlteradasEm().toInstant())) {
            throw new InvalidBearerTokenException("Sessão expirada. Entre novamente.");
        }
        return new UsuarioAuthenticationToken(UsuarioAutenticado.de(usuario), jwt);
    }
}
