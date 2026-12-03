package com.singlemc.dialogapi;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Um botao do dialog.
 * <ul>
 *   <li>{@link #action}: responde a tela. Le as caixas, passa pelo limite (se tiver) e, se a tela
 *   foi trocada por outra antes do clique, chama o aviso {@link DialogAPI#onReplaced}.</li>
 *   <li>{@link #close}: fecha/volta. Nao le as caixas nem gasta o limite, e fica calado se a tela
 *   ja tinha sido trocada.</li>
 * </ul>
 * Para "navegar" (pagina, voltar, refazer a tela com o estado novo), abra a proxima tela dentro do
 * clique.
 */
public final class DialogButton {

    enum Kind { ACTION, CLOSE }

    private static final Consumer<DialogClick> NOTHING = click -> { };

    final Component label;
    final @Nullable Component tooltip;
    final @Nullable Integer width;
    final Kind kind;
    final Consumer<DialogClick> handler;
    final @Nullable ClickGuard guard;

    private DialogButton(Builder builder) {
        this.label = builder.label;
        this.tooltip = builder.tooltip;
        this.width = builder.width;
        this.kind = builder.kind;
        this.handler = builder.handler;
        this.guard = builder.guard;
    }

    /** Botao que responde a tela. */
    public static Builder action(Component label) {
        return new Builder(label, Kind.ACTION);
    }

    /** Botao de fechar/voltar. */
    public static Builder close(Component label) {
        return new Builder(label, Kind.CLOSE);
    }

    /** Atalho: botao que responde, com o que fazer. */
    public static DialogButton of(Component label, Consumer<DialogClick> onClick) {
        return action(label).onClick(onClick).build();
    }

    public static final class Builder {
        private final Component label;
        private final Kind kind;
        private @Nullable Component tooltip;
        private @Nullable Integer width;
        private Consumer<DialogClick> handler = NOTHING;
        private @Nullable ClickGuard guard;

        private Builder(Component label, Kind kind) {
            this.label = Objects.requireNonNull(label, "label");
            this.kind = kind;
        }

        /** Texto ao passar o mouse. */
        public Builder tooltip(@Nullable Component tooltip) {
            this.tooltip = tooltip;
            return this;
        }

        /** Largura em pixels (1 a 1024; padrao do cliente: 150). */
        public Builder width(int width) {
            this.width = Math.clamp(width, 1, 1024);
            return this;
        }

        /** Limite de repeticao (so vale em {@link #action}). */
        public Builder guard(@Nullable ClickGuard guard) {
            this.guard = guard;
            return this;
        }

        /** O que fazer no clique (na main). */
        public Builder onClick(Consumer<DialogClick> handler) {
            this.handler = Objects.requireNonNull(handler, "handler");
            return this;
        }

        public DialogButton build() {
            return new DialogButton(this);
        }
    }
}
