package com.singlemc.dialogapi.input;

import io.papermc.paper.registry.data.dialog.input.DialogInput;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Nullable;

/** Caixa de liga/desliga. Sem resposta, vale o inicial. */
public final class ToggleInput implements InputSpec {

    private final String key;
    private final Component label;
    private final boolean initial;

    public ToggleInput(String key, Component label, boolean initial) {
        this.key = InputSpec.requireKey(key);
        this.label = label;
        this.initial = initial;
    }

    @Override
    public String key() {
        return key;
    }

    @Override
    public DialogInput toPaper() {
        return DialogInput.bool(key, label).initial(initial).build();
    }

    public boolean read(@Nullable Boolean raw) {
        return raw == null ? initial : raw;
    }
}
