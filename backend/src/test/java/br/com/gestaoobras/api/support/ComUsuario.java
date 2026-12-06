package br.com.gestaoobras.api.support;

import br.com.gestaoobras.api.domain.enums.PerfilUsuario;
import org.springframework.security.test.context.support.WithSecurityContext;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Executa o teste autenticado como um usuário real (criado no banco de testes se necessário). */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
@Inherited
@WithSecurityContext(factory = ComUsuarioSecurityContextFactory.class)
public @interface ComUsuario {

    PerfilUsuario perfil() default PerfilUsuario.ADMIN;

    String email() default "";
}
