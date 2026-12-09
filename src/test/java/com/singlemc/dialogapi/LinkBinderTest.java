package com.singlemc.dialogapi;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class LinkBinderTest {

    private static final DialogButton BUTTON = DialogButton.of(Component.text("a"), click -> { });
    private static final Key MINE = Key.key(DialogScreen.LINK_NAMESPACE, "link/1/0");
    private static final ClickEvent REAL = ClickEvent.runCommand("/real");

    @Test
    void marksDeepInTheTreeAreReplaced() {
        Component text = Component.text("x").append(Component.text("y").append(Component.text("z").clickEvent(ClickEvent.custom(MINE))));
        Component bound = LinkBinder.bind(text, Map.of(MINE, BUTTON), button -> REAL);
        assertEquals(REAL, bound.children().get(0).children().get(0).clickEvent());
    }

    @Test
    void foreignMarksLoseTheClick() {
        Component text = Component.text("z").clickEvent(ClickEvent.custom(Key.key(DialogScreen.LINK_NAMESPACE, "link/2/0")));
        assertNull(LinkBinder.bind(text, Map.of(MINE, BUTTON), button -> REAL).clickEvent());
    }

    @Test
    void otherEventsAndPlainTextStay() {
        Component text = Component.text("a").append(Component.text("b").clickEvent(ClickEvent.runCommand("/x")));
        assertSame(text, LinkBinder.bind(text, Map.of(MINE, BUTTON), button -> REAL));
    }
}
