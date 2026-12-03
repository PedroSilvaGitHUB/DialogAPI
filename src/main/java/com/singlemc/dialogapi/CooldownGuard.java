package com.singlemc.dialogapi;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/** O {@link ClickGuard#cooldown}: quando cada jogador volta a poder clicar. */
final class CooldownGuard implements ClickGuard {

    /** Acima disto, quem ja pode clicar de novo sai do mapa (ele nao cresce sem fim). */
    static final int PRUNE_ABOVE = 1024;

    private final long nanos;
    private final LongSupplier clock;
    private final ConcurrentHashMap<UUID, Long> until = new ConcurrentHashMap<>();

    CooldownGuard(long nanos, LongSupplier clock) {
        this.nanos = nanos;
        this.clock = clock;
    }

    @Override
    public boolean tryPass(UUID player) {
        if (nanos <= 0) return true;
        long now = clock.getAsLong();
        boolean[] passed = {false};
        until.compute(player, (key, next) -> {
            if (next != null && now - next < 0) return next;
            passed[0] = true;
            return now + nanos;
        });
        if (until.size() > PRUNE_ABOVE) until.values().removeIf(next -> now - next >= 0);
        return passed[0];
    }

    int size() {
        return until.size();
    }
}
