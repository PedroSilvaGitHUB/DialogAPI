package com.singlemc.dialogapi;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * A entrada da DialogAPI. Como a InventoryAPI: UM plugin liga ({@link #enable}) e embute a lib;
 * os outros usam {@code compileOnly} e so abrem telas ({@link DialogScreen#open}).
 *
 * <pre>{@code
 * DialogAPI.enable(this);
 * DialogAPI.onReplaced(player -> player.sendMessage(...)); // opcional
 * DialogAPI.onTooFast(player -> player.sendMessage(...));  // opcional
 * }</pre>
 *
 * A lib nao tem textos proprios: os avisos sao de quem liga.
 */
public final class DialogAPI {

    private static final Consumer<Player> NOTHING = player -> { };

    private static volatile @Nullable Plugin owner;
    private static volatile Consumer<Player> onReplaced = NOTHING;
    private static volatile Consumer<Player> onTooFast = NOTHING;
    private static volatile Duration lifetime = Duration.ofMinutes(5);

    private DialogAPI() {
    }

    /**
     * Liga a lib (limpeza no quit). Chame no {@code onEnable}. Chamar de novo com o dono ainda
     * ligado nao faz nada; depois de um reload liga de novo.
     */
    public static synchronized void enable(Plugin plugin) {
        Objects.requireNonNull(plugin, "plugin");
        Plugin current = owner;
        if (current != null && current.isEnabled()) return;
        owner = plugin;
        Bukkit.getPluginManager().registerEvents(new SessionListener(), plugin);
    }

    /** A lib foi ligada e o dono ainda esta ligado? */
    public static boolean isEnabled() {
        Plugin current = owner;
        return current != null && current.isEnabled();
    }

    /** Aviso quando o jogador responde uma tela que ja foi trocada por outra (na main). */
    public static void onReplaced(@Nullable Consumer<Player> hook) {
        onReplaced = hook == null ? NOTHING : hook;
    }

    /** Aviso quando o limite de um botao barra o clique (na main). */
    public static void onTooFast(@Nullable Consumer<Player> hook) {
        onTooFast = hook == null ? NOTHING : hook;
    }

    /** Quanto tempo os botoes de uma tela valem, se a tela nao disser (padrao: 5 minutos). */
    public static void defaultLifetime(Duration value) {
        if (value == null || value.isNegative() || value.isZero()) throw new IllegalArgumentException("lifetime must be positive");
        lifetime = value;
    }

    static Duration defaultLifetime() {
        return lifetime;
    }

    static void notifyReplaced(Player player) {
        call(onReplaced, player, "onReplaced");
    }

    static void notifyTooFast(Player player) {
        call(onTooFast, player, "onTooFast");
    }

    private static void call(Consumer<Player> hook, Player player, String name) {
        try {
            hook.accept(player);
        } catch (RuntimeException error) {
            Plugin current = owner;
            if (current != null) current.getLogger().log(Level.WARNING, "DialogAPI hook " + name + " failed for " + player.getName(), error);
        }
    }
}
