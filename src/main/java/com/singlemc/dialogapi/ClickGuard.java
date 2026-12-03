package com.singlemc.dialogapi;

import java.time.Duration;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * Limite de repeticao de um botao, por jogador: clicar 10 vezes por segundo (pelo menu ou por
 * pacote) da UMA acao; as outras sao descartadas e chamam o aviso {@link DialogAPI#onTooFast}.
 *
 * Crie o limite UMA vez (um campo) e reuse em todas as aberturas: um limite novo a cada abertura
 * nao lembra de nada.
 */
@FunctionalInterface
public interface ClickGuard {

    /** Livre para {@code player}? Se sim, ja conta esta vez. Qualquer thread. */
    boolean tryPass(UUID player);

    /** Um clique a cada {@code cooldown} por jogador. */
    static ClickGuard cooldown(Duration cooldown) {
        return cooldown(cooldown, System::nanoTime);
    }

    /** Como {@link #cooldown(Duration)}, com o relogio (em nanossegundos) dado (testes). */
    static ClickGuard cooldown(Duration cooldown, LongSupplier nanoClock) {
        return new CooldownGuard(cooldown.toNanos(), nanoClock);
    }
}
