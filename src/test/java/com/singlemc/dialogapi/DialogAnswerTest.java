package com.singlemc.dialogapi;

import com.singlemc.dialogapi.input.ChoiceInput;
import com.singlemc.dialogapi.input.InputSpec;
import com.singlemc.dialogapi.input.NumberInput;
import com.singlemc.dialogapi.input.TextInput;
import com.singlemc.dialogapi.input.ToggleInput;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DialogAnswerTest {

    private static final Component LABEL = Component.text("x");

    private static Map<String, Component> options() {
        Map<String, Component> options = new LinkedHashMap<>();
        options.put("ban", LABEL);
        options.put("mute", LABEL);
        return options;
    }

    @Test
    void readsAndChecksEveryBox() {
        List<InputSpec> inputs = List.of(
            new TextInput("reason", LABEL, 5),
            new ToggleInput("silent", LABEL, false),
            new ChoiceInput("type", LABEL, options(), "mute"),
            new NumberInput("hours", LABEL, 1, 24, 1f, 1));
        Map<String, String> texts = Map.of("reason", "abc\ndefgh", "type", "kill");
        DialogAnswer answer = DialogAnswer.read(inputs, texts::get, key -> true, key -> 99f);
        assertEquals("abc d", answer.text("reason"));
        assertTrue(answer.toggle("silent"));
        assertEquals("mute", answer.choice("type"));
        assertEquals(24f, answer.number("hours"));
    }

    @Test
    void missingValuesFallBackToInitial() {
        List<InputSpec> inputs = List.of(
            new TextInput("reason", LABEL, 32, "spam", 1, null, null, true),
            new ToggleInput("silent", LABEL, true),
            new ChoiceInput("type", LABEL, options(), null),
            new NumberInput("hours", LABEL, 1, 24, null, 6));
        DialogAnswer answer = DialogAnswer.read(inputs, key -> null, key -> null, key -> Float.NaN);
        assertEquals("spam", answer.text("reason"));
        assertTrue(answer.toggle("silent"));
        assertEquals("ban", answer.choice("type"));
        assertEquals(6f, answer.number("hours"));
    }

    @Test
    void unknownKeysGiveEmptyValues() {
        assertSame(DialogAnswer.EMPTY, DialogAnswer.read(List.of(), key -> "a", key -> true, key -> 1f));
        assertEquals("", DialogAnswer.EMPTY.text("nope"));
        assertFalse(DialogAnswer.EMPTY.toggle("nope"));
        assertNull(DialogAnswer.EMPTY.choice("nope"));
        assertNull(DialogAnswer.EMPTY.number("nope"));
    }

    @Test
    void multilineKeepsOnlyTheAllowedLines() {
        TextInput input = new TextInput("note", LABEL, 100, "", 2, null, null, true);
        assertEquals("a\nb", input.read("a\r\nb\nc"));
    }

    @Test
    void badDefinitionsFailEarly() {
        assertThrows(IllegalArgumentException.class, () -> new TextInput("bad key", LABEL, 5));
        assertThrows(IllegalArgumentException.class, () -> new NumberInput("n", LABEL, 5, 5, null, 5));
        assertThrows(IllegalArgumentException.class, () -> new NumberInput("n", LABEL, 1, 5, 0f, 1));
        assertThrows(IllegalArgumentException.class, () -> new ChoiceInput("c", LABEL, Map.of(), null));
    }
}
