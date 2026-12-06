package br.com.gestaoobras.api.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Permite configurar o PostgreSQL usando {@code DATABASE_URL} / {@code DATABASE_URL_UNPOOLED}
 * (formato padrão do Neon, Render e Railway: {@code postgresql://user:pass@host/db?sslmode=require}),
 * além das variáveis JDBC explícitas ({@code DB_URL}, {@code DB_USERNAME}, {@code DB_PASSWORD}).
 *
 * <p>Boas práticas Neon:
 * <ul>
 *   <li>Se {@code DATABASE_URL} usar endpoint {@code -pooler} (PgBouncer), adiciona {@code prepareThreshold=0}
 *       para evitar conflitos de prepared statements em transaction pooling.</li>
 *   <li>Se {@code DATABASE_URL_UNPOOLED} estiver definida, direciona o Flyway para a conexão direta
 *       (não pooled) para rodar migrations com segurança.</li>
 * </ul>
 */
public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor {

    private static final String SOURCE_NAME = "neonDatabaseUrlPropertySource";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Map<String, Object> props = new LinkedHashMap<>();

        String dbUrl = trimToNull(environment.getProperty("DB_URL"));
        String databaseUrl = trimToNull(environment.getProperty("DATABASE_URL"));
        String databaseUrlUnpooled = trimToNull(environment.getProperty("DATABASE_URL_UNPOOLED"));

        boolean usandoLibpq = false;

        // 1. Suporta DB_URL colada no formato postgresql:// ou postgres:// diretamente
        if (dbUrl != null && isLibpqUrl(dbUrl)) {
            usandoLibpq = true;
            ParsedJdbc parsed = parseLibpqUrl(dbUrl);
            props.put("DB_URL", parsed.jdbcUrl());
            if (isBlank(environment.getProperty("DB_USERNAME")) && parsed.username() != null) {
                props.put("DB_USERNAME", parsed.username());
            }
            if (isBlank(environment.getProperty("DB_PASSWORD")) && parsed.password() != null) {
                props.put("DB_PASSWORD", parsed.password());
            }
        } else if (dbUrl == null && databaseUrl != null && isLibpqUrl(databaseUrl)) {
            // 2. Fallback automático para DATABASE_URL (Neon / Render / Railway)
            usandoLibpq = true;
            ParsedJdbc parsed = parseLibpqUrl(databaseUrl);
            props.put("DB_URL", parsed.jdbcUrl());
            if (isBlank(environment.getProperty("DB_USERNAME")) && parsed.username() != null) {
                props.put("DB_USERNAME", parsed.username());
            }
            if (isBlank(environment.getProperty("DB_PASSWORD")) && parsed.password() != null) {
                props.put("DB_PASSWORD", parsed.password());
            }
        }

        // 3. Migrations Flyway sempre preferem conexão direta (DATABASE_URL_UNPOOLED) quando disponível
        if (usandoLibpq
                && databaseUrlUnpooled != null
                && isLibpqUrl(databaseUrlUnpooled)
                && isBlank(environment.getProperty("spring.flyway.url"))) {
            ParsedJdbc direct = parseLibpqUrl(databaseUrlUnpooled);
            props.put("spring.flyway.url", direct.jdbcUrl());
            if (direct.username() != null) {
                props.put("spring.flyway.user", direct.username());
            }
            if (direct.password() != null) {
                props.put("spring.flyway.password", direct.password());
            }
        }

        if (!props.isEmpty()) {
            environment.getPropertySources().addFirst(new MapPropertySource(SOURCE_NAME, props));
        }
    }

    static boolean isLibpqUrl(String url) {
        String lower = url.toLowerCase();
        return lower.startsWith("postgresql://") || lower.startsWith("postgres://");
    }

    static ParsedJdbc parseLibpqUrl(String rawUrl) {
        String normalized = rawUrl.trim();
        if (normalized.startsWith("\"") && normalized.endsWith("\"") && normalized.length() >= 2) {
            normalized = normalized.substring(1, normalized.length() - 1);
        }
        URI uri = URI.create(normalized);
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("URL PostgreSQL inválida (host ausente).");
        }
        int port = uri.getPort();
        String path = uri.getRawPath();
        if (path == null || path.isBlank() || "/".equals(path)) {
            path = "/neondb";
        }

        String username = null;
        String password = null;
        String userInfo = uri.getRawUserInfo();
        if (userInfo != null && !userInfo.isBlank()) {
            int sep = userInfo.indexOf(':');
            if (sep >= 0) {
                username = decode(userInfo.substring(0, sep));
                password = decode(userInfo.substring(sep + 1));
            } else {
                username = decode(userInfo);
            }
        }

        StringBuilder queryBuilder = new StringBuilder();
        boolean hasPrepareThreshold = false;
        String rawQuery = uri.getRawQuery();
        if (rawQuery != null && !rawQuery.isBlank()) {
            for (String param : rawQuery.split("&")) {
                if (param.isBlank()) {
                    continue;
                }
                String key = param.contains("=") ? param.substring(0, param.indexOf('=')) : param;
                // PgJDBC não usa o parâmetro libpq "channel_binding" (usa "channelBinding"), ignoramos para evitar ruído
                if ("channel_binding".equalsIgnoreCase(key)) {
                    continue;
                }
                if ("prepareThreshold".equalsIgnoreCase(key)) {
                    hasPrepareThreshold = true;
                }
                if (!queryBuilder.isEmpty()) {
                    queryBuilder.append('&');
                }
                queryBuilder.append(param);
            }
        }

        // Neon PgBouncer (-pooler) em transaction mode precisa de prepareThreshold=0 no driver JDBC
        if (host.contains("-pooler") && !hasPrepareThreshold) {
            if (!queryBuilder.isEmpty()) {
                queryBuilder.append('&');
            }
            queryBuilder.append("prepareThreshold=0");
        }

        StringBuilder jdbc = new StringBuilder("jdbc:postgresql://").append(host);
        if (port > 0) {
            jdbc.append(':').append(port);
        }
        jdbc.append(path);
        if (!queryBuilder.isEmpty()) {
            jdbc.append('?').append(queryBuilder);
        }

        return new ParsedJdbc(jdbc.toString(), username, password);
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    record ParsedJdbc(String jdbcUrl, String username, String password) {
    }
}
