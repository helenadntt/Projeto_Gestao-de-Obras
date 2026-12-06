package br.com.gestaoobras.api.security;

import br.com.gestaoobras.api.domain.entity.Usuario;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/** Emissão e validação de JWT HS256. O segredo vem de JWT_SECRET (mínimo 32 bytes). */
@Component
public class TokenService {

    static final String ISSUER = "gestao-obras-api";

    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final Duration validade;
    private final Clock clock;

    public TokenService(
            @Value("${app.security.jwt-secret:}") String segredo,
            @Value("${app.security.jwt-validade:PT8H}") Duration validade,
            Clock clock) {
        if (segredo == null || segredo.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "JWT_SECRET ausente ou curto demais: defina um segredo aleatório com pelo menos 32 caracteres "
                            + "(ex.: openssl rand -base64 48).");
        }
        SecretKey key = new SecretKeySpec(segredo.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        NimbusJwtDecoder nimbusDecoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        this.decoder = nimbusDecoder;
        this.validade = validade;
        this.clock = clock;
    }

    public TokenEmitido emitir(Usuario usuario) {
        Instant agora = clock.instant();
        Instant expira = agora.plus(validade);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(usuario.getId()))
                .issuedAt(agora)
                .expiresAt(expira)
                .claim("perfil", usuario.getPerfil().name())
                .build();
        String token = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new TokenEmitido(token, expira);
    }

    public JwtDecoder decoder() {
        return decoder;
    }

    public record TokenEmitido(String token, Instant expiraEm) {}
}
