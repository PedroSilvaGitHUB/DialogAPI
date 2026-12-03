package com.singlemc.dialogapi;

import com.singlemc.dialogapi.session.DialogSessions;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/** Saiu do servidor: a abertura dele morre. */
final class SessionListener implements Listener {

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        DialogSessions.forget(event.getPlayer().getUniqueId());
    }
}
