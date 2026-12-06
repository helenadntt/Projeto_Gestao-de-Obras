package br.com.gestaoobras.api.security;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

public class UsuarioAuthenticationToken extends AbstractAuthenticationToken {

    private final UsuarioAutenticado usuario;
    private final transient Jwt jwt;

    public UsuarioAuthenticationToken(UsuarioAutenticado usuario, Jwt jwt) {
        super(List.of(new SimpleGrantedAuthority("ROLE_" + usuario.perfil().name())));
        this.usuario = usuario;
        this.jwt = jwt;
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return jwt;
    }

    @Override
    public UsuarioAutenticado getPrincipal() {
        return usuario;
    }

    @Override
    public String getName() {
        return usuario.email();
    }
}
