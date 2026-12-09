package com.singlemc.dialogapi;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Troca, num texto, as marcas de {@link DialogScreen#link} pelo clique de verdade. */
final class LinkBinder {

    private LinkBinder() {
    }

    /** Marca sem botao (de outra tela) perde o clique: nunca vai ao cliente uma marca crua. */
    static Component bind(Component text, Map<Key, DialogButton> links, Function<DialogButton, ClickEvent> click) {
        Component out = text;
        ClickEvent event = text.clickEvent();
        if (event != null && event.payload() instanceof ClickEvent.Payload.Custom custom
            && custom.key().namespace().equals(DialogScreen.LINK_NAMESPACE) && custom.key().value().startsWith("link/")) {
            DialogButton button = links.get(custom.key());
            out = out.clickEvent(button == null ? null : click.apply(button));
        }
        List<Component> children = text.children();
        if (children.isEmpty()) return out;
        List<Component> bound = new ArrayList<>(children.size());
        boolean changed = false;
        for (Component child : children) {
            Component next = bind(child, links, click);
            changed |= next != child;
            bound.add(next);
        }
        return changed ? out.children(bound) : out;
    }
}
