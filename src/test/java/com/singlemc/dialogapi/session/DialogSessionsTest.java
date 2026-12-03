package com.singlemc.dialogapi.session;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DialogSessionsTest {

    @AfterEach
    void clean() {
        DialogSessions.clear();
    }

    @Test
    void firstClaimWinsOnlyOnce() {
        DialogSession session = DialogSessions.open(UUID.randomUUID());
        assertTrue(session.isLive());
        assertTrue(session.claim());
        assertFalse(session.claim());
        assertTrue(session.answered());
        assertFalse(session.isLive());
    }

    @Test
    void openingAnotherKillsThePrevious() {
        UUID player = UUID.randomUUID();
        DialogSession first = DialogSessions.open(player);
        DialogSession second = DialogSessions.open(player);
        assertTrue(second.id() > first.id());
        assertSame(second, DialogSessions.live(player));
        assertFalse(first.claim());
        assertFalse(first.answered());
        assertTrue(second.claim());
    }

    @Test
    void playersDoNotTouchEachOther() {
        DialogSession a = DialogSessions.open(UUID.randomUUID());
        DialogSession b = DialogSessions.open(UUID.randomUUID());
        assertTrue(a.claim());
        assertTrue(b.isLive());
        assertEquals(1, DialogSessions.size());
    }

    @Test
    void forgetKillsTheSession() {
        UUID player = UUID.randomUUID();
        DialogSession session = DialogSessions.open(player);
        DialogSessions.forget(player);
        assertNull(DialogSessions.live(player));
        assertFalse(session.claim());
    }

    @Test
    void concurrentClicksGiveOneWinner() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            for (int round = 0; round < 200; round++) {
                DialogSession session = DialogSessions.open(UUID.randomUUID());
                CountDownLatch start = new CountDownLatch(1);
                AtomicInteger wins = new AtomicInteger();
                Future<?>[] tasks = new Future<?>[8];
                for (int i = 0; i < tasks.length; i++) {
                    tasks[i] = pool.submit(() -> {
                        start.await();
                        if (session.claim()) wins.incrementAndGet();
                        return null;
                    });
                }
                start.countDown();
                for (Future<?> task : tasks) task.get(5, TimeUnit.SECONDS);
                assertEquals(1, wins.get());
            }
        } finally {
            pool.shutdownNow();
        }
    }
}
