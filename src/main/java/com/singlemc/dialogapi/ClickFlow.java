package com.singlemc.dialogapi;

import com.singlemc.dialogapi.session.DialogSession;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.logging.Level;

/**
 * O caminho do clique: chega de qualquer thread, vai para UMA tarefa na main e so roda o botao com
 * o plugin ligado, o jogador online, a abertura tomada (so o primeiro clique) e o limite livre.
 */
final class ClickFlow {

    enum Outcome {
        /** Roda o botao. */
        RUN,
        /** Clique repetido da mesma abertura, ou fechar de uma abertura trocada: calado. */
        IGNORED,
        /** A abertura foi trocada por outra antes desta resposta: avisa. */
        REPLACED,
        /** O limite do botao barrou: avisa. */
        TOO_FAST,
    }

    private ClickFlow() {
    }

    /** A decisao, sem servidor (testes). Toma a abertura quando pode. */
    static Outcome decide(DialogSession session, DialogButton.Kind kind, @Nullable ClickGuard guard, UUID player) {
        if (session.claim()) {
            if (kind == DialogButton.Kind.ACTION && guard != null && !guard.tryPass(player)) return Outcome.TOO_FAST;
            return Outcome.RUN;
        }
        if (kind == DialogButton.Kind.ACTION && !session.answered()) return Outcome.REPLACED;
        return Outcome.IGNORED;
    }

    /** O clique do Paper (qualquer thread): a resposta ja lida vai para a main. */
    static void dispatch(Plugin plugin, UUID player, DialogSession session, DialogButton button, DialogAnswer answer) {
        if (!plugin.isEnabled()) return;
        try {
            Bukkit.getScheduler().runTask(plugin, () -> run(plugin, player, session, button, answer));
        } catch (IllegalPluginAccessException disabling) {
            // O plugin desligou entre a conferencia e o agendamento: o clique e descartado de proposito.
            plugin.getLogger().fine("Dialog click dropped: plugin disabling");
        }
    }

    private static void run(Plugin plugin, UUID uuid, DialogSession session, DialogButton button, DialogAnswer answer) {
        Player player = Bukkit.getPlayer(uuid);
        if (player == null || !player.isOnline()) return;
        switch (decide(session, button.kind, button.guard, uuid)) {
            case RUN -> {
                try {
                    button.handler.accept(new DialogClick(player, answer, session));
                } catch (RuntimeException error) {
                    plugin.getLogger().log(Level.SEVERE, "A dialog button of " + plugin.getName() + " failed for " + player.getName(), error);
                }
            }
            case REPLACED -> DialogAPI.notifyReplaced(player);
            case TOO_FAST -> DialogAPI.notifyTooFast(player);
            case IGNORED -> {
            }
        }
    }
}
