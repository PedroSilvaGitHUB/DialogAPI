package com.singlemc.dialogapi;

import com.singlemc.dialogapi.session.DialogSession;
import com.singlemc.dialogapi.session.DialogSessions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static com.singlemc.dialogapi.ClickFlow.Outcome.IGNORED;
import static com.singlemc.dialogapi.ClickFlow.Outcome.REPLACED;
import static com.singlemc.dialogapi.ClickFlow.Outcome.RUN;
import static com.singlemc.dialogapi.ClickFlow.Outcome.TOO_FAST;
import static com.singlemc.dialogapi.DialogButton.Kind.ACTION;
import static com.singlemc.dialogapi.DialogButton.Kind.CLOSE;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ClickFlowTest {

    private final UUID player = UUID.randomUUID();

    @AfterEach
    void clean() {
        DialogSessions.clear();
    }

    @Test
    void firstClickRunsAndTheRestAreIgnored() {
        DialogSession session = DialogSessions.open(player);
        assertEquals(RUN, ClickFlow.decide(session, ACTION, null, player));
        assertEquals(IGNORED, ClickFlow.decide(session, ACTION, null, player));
        assertEquals(IGNORED, ClickFlow.decide(session, CLOSE, null, player));
    }

    @Test
    void answeringAReplacedScreenWarnsButClosingIsQuiet() {
        DialogSession old = DialogSessions.open(player);
        DialogSessions.open(player);
        assertEquals(REPLACED, ClickFlow.decide(old, ACTION, null, player));
        assertEquals(IGNORED, ClickFlow.decide(old, CLOSE, null, player));
    }

    @Test
    void guardBlocksTheSecondScreenTooFast() {
        AtomicLong clock = new AtomicLong();
        ClickGuard guard = ClickGuard.cooldown(Duration.ofMillis(500), clock::get);
        assertEquals(RUN, ClickFlow.decide(DialogSessions.open(player), ACTION, guard, player));
        assertEquals(TOO_FAST, ClickFlow.decide(DialogSessions.open(player), ACTION, guard, player));
        clock.addAndGet(Duration.ofMillis(500).toNanos());
        assertEquals(RUN, ClickFlow.decide(DialogSessions.open(player), ACTION, guard, player));
    }

    @Test
    void closeIgnoresTheGuard() {
        ClickGuard never = uuid -> false;
        assertEquals(RUN, ClickFlow.decide(DialogSessions.open(player), CLOSE, never, player));
    }
}
