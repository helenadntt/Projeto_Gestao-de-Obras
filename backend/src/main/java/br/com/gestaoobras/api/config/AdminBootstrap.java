package br.com.gestaoobras.api.config;

import br.com.gestaoobras.api.domain.entity.Usuario;
import br.com.gestaoobras.api.domain.enums.PerfilUsuario;
import br.com.gestaoobras.api.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;

/**
 * Cria o primeiro ADMIN quando a tabela de usuários está vazia.
 * Usa ADMIN_EMAIL/ADMIN_PASSWORD; sem senha definida, gera uma aleatória e a exibe uma única vez no log.
 */
@Slf4j
@Component
@Order(0)
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.security.admin-email:admin@gestaoobras.local}")
    private String adminEmail;

    @Value("${app.security.admin-password:}")
    private String adminPassword;

    @Value("${app.security.admin-nome:Administrador}")
    private String adminNome;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (repository.count() > 0) {
            return;
        }
        boolean gerada = adminPassword == null || adminPassword.isBlank();
        String senha = gerada ? gerarSenha() : adminPassword;
        if (!gerada && senha.length() < 8) {
            throw new IllegalStateException("ADMIN_PASSWORD deve ter pelo menos 8 caracteres.");
        }
        String email = adminEmail.trim().toLowerCase(Locale.ROOT);
        repository.save(Usuario.builder()
                .nome(adminNome)
                .email(email)
                .senhaHash(passwordEncoder.encode(senha))
                .perfil(PerfilUsuario.ADMIN)
                .ativo(true)
                .build());
        if (gerada) {
            log.warn("""

                    ================================================================
                     Primeiro administrador criado: {}
                     Senha gerada (exibida apenas agora): {}
                     Troque-a após o primeiro login ou defina ADMIN_PASSWORD.
                    ================================================================""", email, senha);
        } else {
            log.info("Primeiro administrador criado a partir de ADMIN_EMAIL: {}", email);
        }
    }

    private static String gerarSenha() {
        byte[] bytes = new byte[18];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
