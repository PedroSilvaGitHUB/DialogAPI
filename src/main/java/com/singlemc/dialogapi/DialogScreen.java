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
import net.kyori.adventure.key.Key;
import net.kyori.adventure.nbt.api.BinaryTagHolder;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;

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
 *
 * Texto do corpo tambem clica: {@link #link} da um {@link ClickEvent} para pendurar em qualquer
 * pedaco do texto; ele segue o mesmo caminho dos botoes (uma vez, na main, so o dono).
 */
public final class DialogScreen {

    /** O prefixo das marcas de {@link #link} (trocadas pelo clique de verdade no {@link #open}). */
    static final String LINK_NAMESPACE = "dialogapi";

    private static final AtomicLong SCREENS = new AtomicLong();

    private enum Type { GRID, CONFIRM, NOTICE }

    private final Type type;
    private final Component title;
    private final List<Function<Clicks, DialogBody>> body = new ArrayList<>();
    private final Map<Key, DialogButton> links = new HashMap<>();
    private final long screenId = SCREENS.incrementAndGet();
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
        body.add(clicks -> DialogBody.plainMessage(clicks.bind(text)));
        return this;
    }

    /** Um paragrafo com largura (1 a 1024). */
    public DialogScreen text(Component text, int width) {
        Objects.requireNonNull(text, "text");
        int clamped = Math.clamp(width, 1, 1024);
        body.add(clicks -> DialogBody.plainMessage(clicks.bind(text), clamped));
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
        return item(item, description, null, null, null, tooltip, decorations);
    }

    /**
     * Um item com medidas: {@code descriptionWidth} e a largura do texto ao lado (1 a 1024; padrao
     * do cliente 200), {@code width} e {@code height} a caixa do item (1 a 256; padrao 16, o item
     * fica no meio). null = o padrao.
     */
    public DialogScreen item(ItemStack item, @Nullable Component description, @Nullable Integer descriptionWidth,
                             @Nullable Integer width, @Nullable Integer height, boolean tooltip, boolean decorations) {
        ItemStack copy = Objects.requireNonNull(item, "item").clone();
        body.add(clicks -> {
            ItemDialogBody.Builder builder = DialogBody.item(copy).showTooltip(tooltip).showDecorations(decorations);
            if (width != null) builder.width(Math.clamp(width, 1, 256));
            if (height != null) builder.height(Math.clamp(height, 1, 256));
            if (description != null) {
                Component bound = clicks.bind(description);
                builder.description(descriptionWidth == null ? DialogBody.plainMessage(bound) : DialogBody.plainMessage(bound, Math.clamp(descriptionWidth, 1, 1024)));
            }
            return builder.build();
        });
        return this;
    }

    /** Um pedaco de corpo do Paper pronto (o que a lib nao cobre). */
    public DialogScreen body(DialogBody part) {
        Objects.requireNonNull(part, "part");
        body.add(clicks -> part);
        return this;
    }

    /**
     * Uma area clicavel no texto do corpo: pendure o evento devolvido num pedaco de
     * {@link #text} (ou na descricao de um {@link #item}). O clique roda {@code button} como um
     * botao desta tela (a abertura so aceita um clique, na main, so do dono). So vale nesta tela;
     * argumentos de texto traduzivel nao sao olhados.
     */
    public ClickEvent link(DialogButton button) {
        Objects.requireNonNull(button, "button");
        Key key = Key.key(LINK_NAMESPACE, "link/" + screenId + "/" + links.size());
        links.put(key, button);
        // So uma marca (o LinkBinder troca pelo clique de verdade antes de ir ao cliente). Com o
        // payload vazio para ligar tambem no Paper 26.1.2 (o custom(Key) e so do 26.3).
        return ClickEvent.custom(key, BinaryTagHolder.binaryTagHolder("{}"));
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
            Clicks clicks = new Clicks(plugin, player.getUniqueId(), session, List.copyOf(inputs), life, Map.copyOf(links));
            DialogBase base = base(clicks);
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

    private DialogBase base(Clicks clicks) {
        List<DialogBody> parts = new ArrayList<>(body.size());
        for (Function<Clicks, DialogBody> part : body) parts.add(part.apply(clicks));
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
    private record Clicks(Plugin plugin, UUID player, DialogSession session, List<InputSpec> inputs, Duration lifetime,
                          Map<Key, DialogButton> links) {

        ClickCallback.Options options() {
            return ClickCallback.Options.builder().uses(1).lifetime(lifetime).build();
        }

        ActionButton button(DialogButton button) {
            DialogAction action = DialogAction.customClick((response, audience) -> click(button, response, audience), options());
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

        /** Troca as marcas de {@link #link} do texto pelo clique desta abertura. */
        Component bind(Component text) {
            if (links.isEmpty()) return text;
            return LinkBinder.bind(text, links, button -> ClickEvent.callback(audience -> click(button, null, audience), options()));
        }
    }
}
