package br.com.gestaoobras.api.security;

import br.com.gestaoobras.api.exception.TooManyRequestsException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limitador em memória por janela fixa. Suficiente para uma instância (cenário "uma empresa por deploy").
 * Com várias réplicas, troque por um backend compartilhado (Redis/Bucket4j) mantendo esta interface.
 */
@Component
public class RateLimiter {

    private static final int LIMPEZA_A_CADA = 1_000;

    private final Map<String, Janela> janelas = new ConcurrentHashMap<>();
    private final Clock clock;
    private int chamadas;

    public RateLimiter(Clock clock) {
        this.clock = clock;
    }

    /** Lança {@link TooManyRequestsException} quando {@code chave} excede {@code limite} na {@code janela}. */
    public void verificar(String chave, int limite, Duration janela, String mensagem) {
        long agora = clock.millis();
        long duracao = janela.toMillis();
        Janela atual = janelas.compute(chave, (k, j) ->
                (j == null || agora - j.inicio >= duracao) ? new Janela(agora, 1) : new Janela(j.inicio, j.contagem + 1));
        if (atual.contagem > limite) {
            long restante = Math.max(1, (atual.inicio + duracao - agora) / 1000);
            throw new TooManyRequestsException(mensagem, restante);
        }
        limparPeriodicamente(agora, duracao);
    }

    public void reiniciar(String chave) {
        janelas.remove(chave);
    }

    private synchronized void limparPeriodicamente(long agora, long duracao) {
        if (++chamadas % LIMPEZA_A_CADA == 0) {
            janelas.entrySet().removeIf(e -> agora - e.getValue().inicio >= Math.max(duracao, 3_600_000L));
        }
    }

    private record Janela(long inicio, int contagem) {}
}
