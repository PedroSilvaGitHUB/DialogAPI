package com.singlemc.dialogapi.session;

import java.util.UUID;

/**
 * Uma abertura de dialog para um jogador. Todos os botoes dessa abertura passam por ela: so o
 * PRIMEIRO clique conta. Abrir outro dialog (de qualquer plugin que use a DialogAPI) ou sair do
 * servidor mata esta abertura, e o clique atrasado dela nao faz nada.
 */
public final class DialogSession {

    private final UUID uuid;
    private final long id;
    private volatile boolean answered;

    DialogSession(UUID uuid, long id) {
        this.uuid = uuid;
        this.id = id;
    }

    /** O jogador dono desta abertura. */
    public UUID uuid() {
        return uuid;
    }

    /** O numero desta abertura (cresce a cada abertura, de qualquer jogador). */
    public long id() {
        return id;
    }

    /**
     * Toma a resposta desta abertura. {@code true} so uma vez, e so se ela ainda e a abertura viva
     * do jogador. Atomico: dois cliques ao mesmo tempo dao um {@code true} so.
     */
    public boolean claim() {
        boolean won = DialogSessions.claim(this);
        if (won) answered = true;
        return won;
    }

    /** Esta abertura ja foi respondida (o {@link #claim()} deu certo uma vez)? */
    public boolean answered() {
        return answered;
    }

    /** Ainda e a abertura viva (ninguem respondeu e nenhuma outra abriu)? */
    public boolean isLive() {
        return DialogSessions.isLive(this);
    }
}
