package com.singlemc.dialogapi.input;

import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Escolha de uma opcao (o botao que troca a cada clique). A resposta e sempre um dos ids das
 * opcoes: o que o cliente mandar fora delas vira o inicial.
 */
public final class ChoiceInput implements InputSpec {

    private final String key;
    private final Component label;
    private final LinkedHashMap<String, Component> options;
    private final String initial;
    private final @Nullable Integer width;
    private final boolean labelVisible;

    /** {@code options}: id -> texto, na ordem. {@code initial} null ou fora = a primeira. */
    public ChoiceInput(String key, Component label, Map<String, Component> options, @Nullable String initial) {
        this(key, label, options, initial, null, true);
    }

    public ChoiceInput(String key, Component label, Map<String, Component> options, @Nullable String initial,
                       @Nullable Integer width, boolean labelVisible) {
        if (options.isEmpty()) throw new IllegalArgumentException("Choice '" + key + "' has no options");
        this.key = InputSpec.requireKey(key);
        this.label = label;
        this.options = new LinkedHashMap<>(options);
        this.initial = initial != null && options.containsKey(initial) ? initial : options.keySet().iterator().next();
        this.width = width;
        this.labelVisible = labelVisible;
    }

    @Override
    public String key() {
        return key;
    }

    @Override
    public DialogInput toPaper() {
        List<SingleOptionDialogInput.OptionEntry> entries = new ArrayList<>(options.size());
        options.forEach((id, text) -> entries.add(SingleOptionDialogInput.OptionEntry.create(id, text, id.equals(initial))));
        SingleOptionDialogInput.Builder builder = DialogInput.singleOption(key, label, entries).labelVisible(labelVisible);
        if (width != null) builder.width(Math.clamp(width, 1, 1024));
        return builder.build();
    }

    public String read(@Nullable String raw) {
        return raw != null && options.containsKey(raw) ? raw : initial;
    }
}
