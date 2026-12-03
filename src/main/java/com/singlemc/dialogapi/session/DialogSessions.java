package com.singlemc.dialogapi.session;

import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Uma abertura viva por jogador, para todos os plugins: o cliente mostra um dialog so, entao abrir
 * outro invalida o anterior ("abrir duas vezes e confirmar as duas" deixa de existir).
 *
 * Abertura trocada nao chama nenhum botao de quem a abriu: nunca ponha devolucao ou trava num
 * botao de fechar contando que ele sempre roda.
 *
 * Segura para qualquer thread. A {@code DialogAPI} limpa no quit.
 */
public final class DialogSessions {

    private static final AtomicLong COUNTER = new AtomicLong();
    private static final ConcurrentHashMap<UUID, DialogSession> LIVE = new ConcurrentHashMap<>();

    private DialogSessions() {
    }

    /** Abre uma sessao nova para {@code uuid}; a anterior (se havia) deixa de valer. */
    public static DialogSession open(UUID uuid) {
        DialogSession session = new DialogSession(uuid, COUNTER.incrementAndGet());
        LIVE.put(uuid, session);
        return session;
    }

    /** A abertura viva de {@code uuid}, ou null. */
    public static @Nullable DialogSession live(UUID uuid) {
        return LIVE.get(uuid);
    }

    static boolean claim(DialogSession session) {
        return LIVE.remove(session.uuid(), session);
    }

    static boolean isLive(DialogSession session) {
        return LIVE.get(session.uuid()) == session;
    }

    /** O jogador saiu: a abertura dele morre (clique atrasado de pacote nao faz nada). */
    public static void forget(UUID uuid) {
        LIVE.remove(uuid);
    }

    /** Sessoes vivas (teste e diagnostico). */
    public static int size() {
        return LIVE.size();
    }

    /** Tira tudo (testes e desligamento). */
    public static void clear() {
        LIVE.clear();
    }
}
