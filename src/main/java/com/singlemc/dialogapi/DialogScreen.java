package com.singlemc.dialogapi;

import com.singlemc.dialogapi.input.InputSpec;
import com.singlemc.dialogapi.session.DialogSession;
import com.singlemc.dialogapi.session.DialogSessions;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.body.ItemDialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.identity.Identity;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Uma tela de dialog, montada como um menu da InventoryAPI: titulo, corpo (texto e itens), caixas
 * e botoes; depois {@link #open}. Cada {@code open} e uma abertura nova (sessao): os botoes dela so
 * valem uma vez, so na main, so com o jogador online e o plugin ligado.
 *
 * <pre>{@code
 * DialogScreen.grid(title)
 *     .text(body)
 *     .button(DialogButton.of(label, click -> ...))
 *     .exit(DialogButton.close(back).build())
 *     .open(plugin, player);
 * }</pre>
 *
 * Os tipos:
 * <ul>
 *   <li>{@link #grid}: botoes em colunas e um de sair (opcional). Sem botoes vira um aviso.</li>
 *   <li>{@link #confirm}: dois botoes, {@link #yes} e {@link #no} (obrigatorios).</li>
 *   <li>{@link #notice}: um botao so, {@link #ok} (sem ele, um OK do cliente que so fecha).</li>
 * </ul>
 */
public final class DialogScreen {

    private enum Type { GRID, CONFIRM, NOTICE }

    private final Type type;
    private final Component title;
    private final List<Supplier<DialogBody>> body = new ArrayList<>();
    private final List<InputSpec> inputs = new ArrayList<>();
    private final List<DialogButton> buttons = new ArrayList<>();
    private @Nullable DialogButton exit;
    private @Nullable DialogButton yes;
    private @Nullable DialogButton no;
    private @Nullable DialogButton ok;
    private @Nullable Component externalTitle;
    private int columns = 2;
    private boolean canCloseWithEscape = true;
    private boolean pause;
    private DialogBase.DialogAfterAction afterAction = DialogBase.DialogAfterAction.CLOSE;
    private @Nullable Duration lifetime;

    private DialogScreen(Type type, Component title) {
        this.type = type;
        this.title = Objects.requireNonNull(title, "title");
    }

    /** Botoes em colunas (o "menu" do dialog). */
    public static DialogScreen grid(Component title) {
        return new DialogScreen(Type.GRID, title);
    }

    /** Sim ou nao. */
    public static DialogScreen confirm(Component title) {
        return new DialogScreen(Type.CONFIRM, title);
    }

    /** Aviso com um botao. */
    public static DialogScreen notice(Component title) {
        return new DialogScreen(Type.NOTICE, title);
    }

    // ---- corpo ----

    /** Um paragrafo (largura padrao do cliente: 200). */
    public DialogScreen text(Component text) {
        Objects.requireNonNull(text, "text");
        body.add(() -> DialogBody.plainMessage(text));
        return this;
    }

    /** Um paragrafo com largura (1 a 1024). */
    public DialogScreen text(Component text, int width) {
        Objects.requireNonNull(text, "text");
        int clamped = Math.clamp(width, 1, 1024);
        body.add(() -> DialogBody.plainMessage(text, clamped));
        return this;
    }

    /** Um item (com tooltip e quantidade). */
    public DialogScreen item(ItemStack item) {
        return item(item, null, true, true);
    }

    /** Um item com um texto ao lado. */
    public DialogScreen item(ItemStack item, @Nullable Component description) {
        return item(item, description, true, true);
    }

    /**
     * Um item.
     *
     * @param tooltip     mostra a lore ao passar o mouse
     * @param decorations mostra quantidade e barra de durabilidade
     */
    public DialogScreen item(ItemStack item, @Nullable Component description, boolean tooltip, boolean decorations) {
        ItemStack copy = Objects.requireNonNull(item, "item").clone();
        body.add(() -> {
            ItemDialogBody.Builder builder = DialogBody.item(copy).showTooltip(tooltip).showDecorations(decorations);
            if (description != null) builder.description(DialogBody.plainMessage(description));
            return builder.build();
        });
        return this;
    }

    /** Um pedaco de corpo do Paper pronto (o que a lib nao cobre). */
    public DialogScreen body(DialogBody part) {
        Objects.requireNonNull(part, "part");
        body.add(() -> part);
        return this;
    }

    /** Uma caixa (texto, liga/desliga, escolha, numero). Ids repetidos nao valem. */
    public DialogScreen input(InputSpec input) {
        Objects.requireNonNull(input, "input");
        for (InputSpec other : inputs) {
            if (other.key().equals(input.key())) throw new IllegalArgumentException("Duplicate dialog input key '" + input.key() + "'");
        }
        inputs.add(input);
        return this;
    }

    // ---- botoes ----

    /** Um botao da grade ({@link #grid}). */
    public DialogScreen button(DialogButton button) {
        requireType(Type.GRID, "button");
        buttons.add(Objects.requireNonNull(button, "button"));
        return this;
    }

    /** O botao de sair da grade, embaixo (tambem o do ESC). */
    public DialogScreen exit(@Nullable DialogButton button) {
        requireType(Type.GRID, "exit");
        exit = button;
        return this;
    }

    /** O sim de {@link #confirm}. */
    public DialogScreen yes(DialogButton button) {
        requireType(Type.CONFIRM, "yes");
        yes = Objects.requireNonNull(button, "button");
        return this;
    }

    /** O nao de {@link #confirm} (tambem o do ESC). */
    public DialogScreen no(DialogButton button) {
        requireType(Type.CONFIRM, "no");
        no = Objects.requireNonNull(button, "button");
        return this;
    }

    /** O botao de {@link #notice}. */
    public DialogScreen ok(@Nullable DialogButton button) {
        requireType(Type.NOTICE, "ok");
        ok = button;
        return this;
    }

    // ---- ajustes ----

    /** Colunas da grade (padrao 2). */
    public DialogScreen columns(int columns) {
        this.columns = Math.max(1, columns);
        return this;
    }

    /** ESC fecha (padrao sim). */
    public DialogScreen canCloseWithEscape(boolean value) {
        canCloseWithEscape = value;
        return this;
    }

    /** Pausa o jogo no singleplayer (padrao nao; no servidor nao muda nada). */
    public DialogScreen pause(boolean value) {
        pause = value;
        return this;
    }

    /**
     * O que o cliente faz depois de um clique (padrao CLOSE). Para telas que abrem outra no clique
     * (paginas, voltar), {@code WAIT_FOR_RESPONSE} evita o piscar.
     */
    public DialogScreen afterAction(DialogBase.DialogAfterAction value) {
        afterAction = Objects.requireNonNull(value, "afterAction");
        return this;
    }

    /** Quanto tempo os botoes desta tela valem (padrao: {@link DialogAPI#defaultLifetime}). */
    public DialogScreen lifetime(Duration value) {
        if (value == null || value.isNegative() || value.isZero()) throw new IllegalArgumentException("lifetime must be positive");
        lifetime = value;
        return this;
    }

    /** O nome desta tela no botao que a abre pelo menu de pausa/lista do cliente. */
    public DialogScreen externalTitle(@Nullable Component value) {
        externalTitle = value;
        return this;
    }

    // ---- abrir ----

    /**
     * Abre para {@code player}. Na main, com a lib ligada e o jogador online. A tela que ele tinha
     * aberta (de qualquer plugin) deixa de valer.
     *
     * @return a abertura (para saber depois se ainda e a viva)
     */
    public DialogSession open(Plugin plugin, Player player) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(player, "player");
        if (!Bukkit.isPrimaryThread()) throw new IllegalStateException("DialogScreen.open must run on the main thread");
        if (!DialogAPI.isEnabled()) throw new IllegalStateException("DialogAPI.enable(plugin) was not called");
        if (!player.isOnline()) throw new IllegalStateException("Player " + player.getName() + " is offline");
        validate();
        DialogSession session = DialogSessions.open(player.getUniqueId());
        try {
            Duration life = lifetime != null ? lifetime : DialogAPI.defaultLifetime();
            Clicks clicks = new Clicks(plugin, player.getUniqueId(), session, List.copyOf(inputs), life);
            DialogBase base = base();
            DialogType dialogType = type(clicks);
            Dialog dialog = Dialog.create(builder -> builder.empty().base(base).type(dialogType));
            player.showDialog(dialog);
        } catch (RuntimeException error) {
            session.claim(); // a abertura que nao abriu nao fica viva
            throw error;
        }
        return session;
    }

    private void validate() {
        if (type == Type.CONFIRM && (yes == null || no == null)) {
            throw new IllegalStateException("A confirm dialog needs yes(...) and no(...)");
        }
    }

    private void requireType(Type expected, String method) {
        if (type != expected) throw new IllegalStateException(method + "(...) is for " + expected.name().toLowerCase() + " dialogs");
    }

    private DialogBase base() {
        List<DialogBody> parts = new ArrayList<>(body.size());
        for (Supplier<DialogBody> part : body) parts.add(part.get());
        List<DialogInput> boxes = new ArrayList<>(inputs.size());
        for (InputSpec input : inputs) boxes.add(input.toPaper());
        DialogBase.Builder builder = DialogBase.builder(title)
            .canCloseWithEscape(canCloseWithEscape)
            .pause(pause)
            .afterAction(afterAction)
            .body(parts)
            .inputs(boxes);
        if (externalTitle != null) builder.externalTitle(externalTitle);
        return builder.build();
    }

    private DialogType type(Clicks clicks) {
        return switch (type) {
            case GRID -> {
                if (buttons.isEmpty()) {
                    yield exit == null ? DialogType.notice() : DialogType.notice(clicks.button(exit));
                }
                List<ActionButton> paper = new ArrayList<>(buttons.size());
                for (DialogButton button : buttons) paper.add(clicks.button(button));
                yield DialogType.multiAction(paper)
                    .columns(columns)
                    .exitAction(exit == null ? null : clicks.button(exit))
                    .build();
            }
            case CONFIRM -> DialogType.confirmation(clicks.button(Objects.requireNonNull(yes)), clicks.button(Objects.requireNonNull(no)));
            case NOTICE -> ok == null ? DialogType.notice() : DialogType.notice(clicks.button(ok));
        };
    }

    /** Liga cada botao do Paper ao caminho do clique desta abertura. */
    private record Clicks(Plugin plugin, UUID player, DialogSession session, List<InputSpec> inputs, Duration lifetime) {

        ActionButton button(DialogButton button) {
            ClickCallback.Options options = ClickCallback.Options.builder().uses(1).lifetime(lifetime).build();
            DialogAction action = DialogAction.customClick((response, audience) -> click(button, response, audience), options);
            ActionButton.Builder builder = ActionButton.builder(button.label).action(action);
            if (button.tooltip != null) builder.tooltip(button.tooltip);
            if (button.width != null) builder.width(button.width);
            return builder.build();
        }

        private void click(DialogButton button, @Nullable DialogResponseView response, Audience audience) {
            UUID who = audience.get(Identity.UUID).orElse(null);
            if (who != null && !who.equals(player)) return; // so o dono da abertura
            DialogAnswer answer;
            if (button.kind == DialogButton.Kind.CLOSE) answer = DialogAnswer.EMPTY;
            else if (response == null) answer = DialogAnswer.read(inputs, key -> null, key -> null, key -> null);
            else answer = DialogAnswer.read(inputs, response::getText, response::getBoolean, response::getFloat);
            ClickFlow.dispatch(plugin, player, session, button, answer);
        }
    }
}
