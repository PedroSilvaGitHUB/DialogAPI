package com.singlemc.dialogapi;

import com.singlemc.dialogapi.input.ChoiceInput;
import com.singlemc.dialogapi.input.InputSpec;
import com.singlemc.dialogapi.input.NumberInput;
import com.singlemc.dialogapi.input.TextInput;
import com.singlemc.dialogapi.input.ToggleInput;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * O que o jogador respondeu nas caixas, ja conferido por cada {@link InputSpec}: texto cortado,
 * escolha so entre as opcoes, numero dentro do intervalo. Id que nao e de nenhuma caixa da tela
 * devolve o vazio do tipo.
 */
public final class DialogAnswer {

    /** A resposta de um botao sem caixas, ou de fechar. */
    public static final DialogAnswer EMPTY = new DialogAnswer(Map.of(), Map.of(), Map.of(), Map.of());

    private final Map<String, String> texts;
    private final Map<String, Boolean> toggles;
    private final Map<String, String> choices;
    private final Map<String, Float> numbers;

    private DialogAnswer(Map<String, String> texts, Map<String, Boolean> toggles, Map<String, String> choices, Map<String, Float> numbers) {
        this.texts = texts;
        this.toggles = toggles;
        this.choices = choices;
        this.numbers = numbers;
    }

    /** O texto da caixa {@code key} ("" se nao ha). */
    public String text(String key) {
        return texts.getOrDefault(key, "");
    }

    /** O liga/desliga {@code key} (false se nao ha). */
    public boolean toggle(String key) {
        return toggles.getOrDefault(key, false);
    }

    /** O id escolhido em {@code key} (null se nao ha). */
    public @Nullable String choice(String key) {
        return choices.get(key);
    }

    /** O numero de {@code key} (null se nao ha). */
    public @Nullable Float number(String key) {
        return numbers.get(key);
    }

    /**
     * Le e confere as respostas das {@code inputs}. As funcoes sao as do {@code DialogResponseView}
     * do Paper (ou de um teste): devolvem null quando o cliente nao mandou.
     */
    public static DialogAnswer read(List<InputSpec> inputs, Function<String, String> text,
                                    Function<String, Boolean> bool, Function<String, Float> number) {
        if (inputs.isEmpty()) return EMPTY;
        Map<String, String> texts = new HashMap<>();
        Map<String, Boolean> toggles = new HashMap<>();
        Map<String, String> choices = new HashMap<>();
        Map<String, Float> numbers = new HashMap<>();
        for (InputSpec input : inputs) {
            switch (input) {
                case TextInput t -> texts.put(t.key(), t.read(text.apply(t.key())));
                case ToggleInput t -> toggles.put(t.key(), t.read(bool.apply(t.key())));
                case ChoiceInput c -> choices.put(c.key(), c.read(text.apply(c.key())));
                case NumberInput n -> numbers.put(n.key(), n.read(number.apply(n.key())));
            }
        }
        return new DialogAnswer(Map.copyOf(texts), Map.copyOf(toggles), Map.copyOf(choices), Map.copyOf(numbers));
    }
}
