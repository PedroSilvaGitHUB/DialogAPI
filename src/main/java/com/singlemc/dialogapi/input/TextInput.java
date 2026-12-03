package com.singlemc.dialogapi.input;

import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Caixa de texto. A resposta volta cortada: no maximo {@code maxLength} letras e {@code lines}
 * linhas (uma linha = sem quebra nenhuma).
 */
public final class TextInput implements InputSpec {

    private final String key;
    private final Component label;
    private final int maxLength;
    private final String initial;
    private final int lines;
    private final @Nullable Integer width;
    private final @Nullable Integer height;
    private final boolean labelVisible;

    public TextInput(String key, Component label, int maxLength) {
        this(key, label, maxLength, "", 1, null, null, true);
    }

    public TextInput(String key, Component label, int maxLength, String initial, int lines,
                     @Nullable Integer width, @Nullable Integer height, boolean labelVisible) {
        this.key = InputSpec.requireKey(key);
        this.label = label;
        this.maxLength = Math.max(1, maxLength);
        this.lines = Math.max(1, lines);
        this.width = width;
        this.height = height;
        this.labelVisible = labelVisible;
        this.initial = clip(initial == null ? "" : initial);
    }

    @Override
    public String key() {
        return key;
    }

    public String initial() {
        return initial;
    }

    @Override
    public DialogInput toPaper() {
        TextDialogInput.Builder builder = DialogInput.text(key, label)
            .maxLength(maxLength)
            .initial(initial)
            .labelVisible(labelVisible);
        if (width != null) builder.width(Math.clamp(width, 1, 1024));
        if (lines > 1) builder.multiline(TextDialogInput.MultilineOptions.create(lines, height == null ? null : Math.clamp(height, 1, 512)));
        return builder.build();
    }

    /** O texto do cliente, conferido (null = o inicial). */
    public String read(@Nullable String raw) {
        return raw == null ? initial : clip(raw);
    }

    private String clip(String raw) {
        String text = raw.replace("\r\n", "\n").replace('\r', '\n');
        if (lines <= 1) {
            text = text.replace('\n', ' ');
        } else {
            text = Arrays.stream(text.split("\n", -1)).limit(lines).collect(Collectors.joining("\n"));
        }
        return text.length() > maxLength ? text.substring(0, maxLength) : text;
    }
}
