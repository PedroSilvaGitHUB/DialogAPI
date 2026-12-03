package com.singlemc.dialogapi;

import com.singlemc.dialogapi.session.DialogSession;
import org.bukkit.entity.Player;

/**
 * Um clique que valeu: na main, com o plugin ligado, o jogador online, o primeiro clique da
 * abertura e o limite do botao livre.
 *
 * @param player  quem clicou
 * @param answer  o que respondeu nas caixas (vazio num botao de fechar)
 * @param session a abertura que este clique respondeu
 */
public record DialogClick(Player player, DialogAnswer answer, DialogSession session) {
}
