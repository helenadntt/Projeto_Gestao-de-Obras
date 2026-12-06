package br.com.gestaoobras.api.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.MapPropertySource;
import org.springframework.mock.env.MockEnvironment;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DatabaseUrlEnvironmentPostProcessorTest {

    private final DatabaseUrlEnvironmentPostProcessor processor = new DatabaseUrlEnvironmentPostProcessor();

    @Test
    void deveConverterDatabaseUrlPooledEDirectParaJdbcEFlyway() {
        MockEnvironment env = new MockEnvironment();
        env.getPropertySources().addLast(new MapPropertySource("test", Map.of(
                "DATABASE_URL", "postgresql://neondb_owner:segredo%40123@ep-demo-pooler.us-east-2.aws.neon.tech/neondb?channel_binding=require&sslmode=require",
                "DATABASE_URL_UNPOOLED", "postgresql://neondb_owner:segredo%40123@ep-demo.us-east-2.aws.neon.tech/neondb?channel_binding=require&sslmode=require"
        )));

        processor.postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("DB_URL"))
                .isEqualTo("jdbc:postgresql://ep-demo-pooler.us-east-2.aws.neon.tech/neondb?sslmode=require&prepareThreshold=0");
        assertThat(env.getProperty("DB_USERNAME")).isEqualTo("neondb_owner");
        assertThat(env.getProperty("DB_PASSWORD")).isEqualTo("segredo@123");

        assertThat(env.getProperty("spring.flyway.url"))
                .isEqualTo("jdbc:postgresql://ep-demo.us-east-2.aws.neon.tech/neondb?sslmode=require");
        assertThat(env.getProperty("spring.flyway.user")).isEqualTo("neondb_owner");
        assertThat(env.getProperty("spring.flyway.password")).isEqualTo("segredo@123");
    }

    @Test
    void deveManterDbUrlJdbcExplicitamenteConfigurada() {
        MockEnvironment env = new MockEnvironment();
        env.setProperty("DB_URL", "jdbc:postgresql://localhost:5432/gestao_obras");
        env.setProperty("DB_USERNAME", "postgres");
        env.setProperty("DB_PASSWORD", "postgres");
        env.setProperty("DATABASE_URL", "postgresql://other:pass@ep-demo-pooler.neon.tech/neondb?sslmode=require");

        processor.postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("DB_URL")).isEqualTo("jdbc:postgresql://localhost:5432/gestao_obras");
        assertThat(env.getProperty("DB_USERNAME")).isEqualTo("postgres");
        assertThat(env.getProperty("DB_PASSWORD")).isEqualTo("postgres");
    }

    @Test
    void deveAceitarDbUrlNoFormatoPostgresqlDiretamente() {
        MockEnvironment env = new MockEnvironment();
        env.setProperty("DB_URL", "postgresql://user1:pass1@ep-demo.us-east-2.aws.neon.tech/neondb?sslmode=require");

        processor.postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("DB_URL"))
                .isEqualTo("jdbc:postgresql://ep-demo.us-east-2.aws.neon.tech/neondb?sslmode=require");
        assertThat(env.getProperty("DB_USERNAME")).isEqualTo("user1");
        assertThat(env.getProperty("DB_PASSWORD")).isEqualTo("pass1");
    }
}
