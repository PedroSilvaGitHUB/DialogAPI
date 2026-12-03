package com.singlemc.dialogapi.input;

import io.papermc.paper.registry.data.dialog.input.DialogInput;

import java.util.regex.Pattern;

/**
 * Uma caixa do dialog (texto, liga/desliga, escolha, numero). Cada uma sabe montar a caixa do
 * Paper e CONFERIR o que o cliente mandou: o cliente pode mandar qualquer coisa por pacote.
 */
public sealed interface InputSpec permits TextInput, ToggleInput, ChoiceInput, NumberInput {

    /** O id da caixa na resposta. Letras, numeros e `_`. */
    String key();

    /** A caixa do Paper. So com o servidor ligado. */
    DialogInput toPaper();

    /** Ids aceitos pelo cliente nas caixas. */
    Pattern KEY = Pattern.compile("[A-Za-z0-9_]+");

    static String requireKey(String key) {
        if (key == null || !KEY.matcher(key).matches()) {
            throw new IllegalArgumentException("Invalid dialog input key '" + key + "' (letters, digits and _ only)");
        }
        return key;
    }
}
