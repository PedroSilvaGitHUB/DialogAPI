package com.singlemc.dialogapi;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClickGuardTest {

    @Test
    void onePassPerCooldownPerPlayer() {
        AtomicLong clock = new AtomicLong(1_000);
        ClickGuard guard = ClickGuard.cooldown(Duration.ofSeconds(1), clock::get);
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        assertTrue(guard.tryPass(a));
        assertFalse(guard.tryPass(a));
        assertTrue(guard.tryPass(b));
        clock.addAndGet(Duration.ofMillis(999).toNanos());
        assertFalse(guard.tryPass(a));
        clock.addAndGet(Duration.ofMillis(1).toNanos());
        assertTrue(guard.tryPass(a));
    }

    @Test
    void zeroCooldownAlwaysPasses() {
        ClickGuard guard = ClickGuard.cooldown(Duration.ZERO);
        UUID a = UUID.randomUUID();
        assertTrue(guard.tryPass(a));
        assertTrue(guard.tryPass(a));
    }

    @Test
    void expiredEntriesArePruned() {
        AtomicLong clock = new AtomicLong();
        CooldownGuard guard = (CooldownGuard) ClickGuard.cooldown(Duration.ofSeconds(1), clock::get);
        for (int i = 0; i <= CooldownGuard.PRUNE_ABOVE; i++) guard.tryPass(UUID.randomUUID());
        clock.addAndGet(Duration.ofSeconds(2).toNanos());
        guard.tryPass(UUID.randomUUID());
        assertEquals(1, guard.size());
    }
}
