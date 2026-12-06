package br.com.gestaoobras.api.service;

import br.com.gestaoobras.api.domain.entity.Usuario;
import br.com.gestaoobras.api.dto.auth.AlterarSenhaDTO;
import br.com.gestaoobras.api.dto.auth.LoginRequestDTO;
import br.com.gestaoobras.api.dto.auth.LoginResponseDTO;
import br.com.gestaoobras.api.dto.auth.UsuarioResponseDTO;
import br.com.gestaoobras.api.exception.BusinessRuleException;
import br.com.gestaoobras.api.exception.ResourceNotFoundException;
import br.com.gestaoobras.api.repository.UsuarioRepository;
import br.com.gestaoobras.api.security.RateLimiter;
import br.com.gestaoobras.api.security.TokenService;
import br.com.gestaoobras.api.security.UsuarioAtual;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int TENTATIVAS_POR_EMAIL = 5;
    private static final int TENTATIVAS_POR_IP = 20;
    private static final Duration JANELA_LOGIN = Duration.ofMinutes(5);

    /** Hash usado quando o e-mail não existe, para o tempo de resposta não revelar contas válidas. */
    private volatile String hashFicticio;

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final RateLimiter rateLimiter;

    @Transactional
    public LoginResponseDTO login(LoginRequestDTO dto, String ip) {
        String email = dto.email().trim().toLowerCase(Locale.ROOT);
        String mensagemLimite = "Muitas tentativas de login. Aguarde alguns minutos e tente novamente.";
        rateLimiter.verificar("login-ip:" + ip, TENTATIVAS_POR_IP, JANELA_LOGIN, mensagemLimite);
        rateLimiter.verificar("login-email:" + email, TENTATIVAS_POR_EMAIL, JANELA_LOGIN, mensagemLimite);

        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(email).orElse(null);
        String hash = usuario != null ? usuario.getSenhaHash() : hashFicticio();
        boolean senhaOk = passwordEncoder.matches(dto.senha(), hash);
        if (usuario == null || !senhaOk || !usuario.isAtivo()) {
            log.info("Falha de login para {} a partir de {}", email, ip);
            throw new BadCredentialsException("E-mail ou senha inválidos.");
        }

        rateLimiter.reiniciar("login-email:" + email);
        usuario.setUltimoLoginEm(OffsetDateTime.now(ZoneOffset.UTC));
        TokenService.TokenEmitido token = tokenService.emitir(usuario);
        return new LoginResponseDTO(token.token(), token.expiraEm(), UsuarioResponseDTO.de(usuario));
    }

    @Transactional(readOnly = true)
    public UsuarioResponseDTO usuarioAtual() {
        return UsuarioResponseDTO.de(carregarAtual());
    }

    /** Troca a própria senha; invalida os demais tokens e devolve um novo para a sessão atual. */
    @Transactional
    public LoginResponseDTO alterarSenha(AlterarSenhaDTO dto) {
        Usuario usuario = carregarAtual();
        if (!passwordEncoder.matches(dto.senhaAtual(), usuario.getSenhaHash())) {
            throw new BusinessRuleException("A senha atual não confere.");
        }
        usuario.setSenhaHash(passwordEncoder.encode(dto.novaSenha()));
        usuario.invalidarSessoes();
        usuarioRepository.saveAndFlush(usuario);
        TokenService.TokenEmitido token = tokenService.emitir(usuario);
        return new LoginResponseDTO(token.token(), token.expiraEm(), UsuarioResponseDTO.de(usuario));
    }

    private String hashFicticio() {
        if (hashFicticio == null) {
            hashFicticio = passwordEncoder.encode(java.util.UUID.randomUUID().toString());
        }
        return hashFicticio;
    }

    private Usuario carregarAtual() {
        return usuarioRepository.findById(UsuarioAtual.obter().id())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));
    }
}
