package com.singlemc.dialogapi.input;

import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.NumberRangeDialogInput;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Barra de numero entre {@code min} e {@code max}. A resposta volta dentro do intervalo; sem
 * resposta (ou NaN), vale o inicial.
 */
public final class NumberInput implements InputSpec {

    private final String key;
    private final Component label;
    private final float min;
    private final float max;
    private final @Nullable Float step;
    private final float initial;
    private final @Nullable Integer width;
    private final @Nullable String labelFormat;

    public NumberInput(String key, Component label, float min, float max, @Nullable Float step, float initial) {
        this(key, label, min, max, step, initial, null, null);
    }

    /** {@code labelFormat}: a chave de traducao do rotulo (ex.: `options.generic_value`), ou null. */
    public NumberInput(String key, Component label, float min, float max, @Nullable Float step, float initial,
                       @Nullable Integer width, @Nullable String labelFormat) {
        if (!(min < max)) throw new IllegalArgumentException("Number '" + key + "': min must be below max");
        if (step != null && !(step > 0)) throw new IllegalArgumentException("Number '" + key + "': step must be above 0");
        this.key = InputSpec.requireKey(key);
        this.label = label;
        this.min = min;
        this.max = max;
        this.step = step;
        this.initial = Math.clamp(initial, min, max);
        this.width = width;
        this.labelFormat = labelFormat;
    }

    @Override
    public String key() {
        return key;
    }

    @Override
    public DialogInput toPaper() {
        NumberRangeDialogInput.Builder builder = DialogInput.numberRange(key, label, min, max).initial(initial).step(step);
        if (width != null) builder.width(Math.clamp(width, 1, 1024));
        if (labelFormat != null) builder.labelFormat(labelFormat);
        return builder.build();
    }

    public float read(@Nullable Float raw) {
        if (raw == null || raw.isNaN()) return initial;
        return Math.clamp(raw, min, max);
    }
}
