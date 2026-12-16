package com.jellypudding.offlineStats.listeners;

import com.jellypudding.offlineStats.OfflineStats;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

public class PlayerStatsListener implements Listener {

    private final OfflineStats plugin;

    public PlayerStatsListener(OfflineStats plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        plugin.getDatabaseManager().createOrUpdatePlayer(player);

        plugin.getMilestoneManager().checkTimePlayedMilestones(player);

        // Leaving on the death screen brings the player back to it.
        if (player.isDead()) {
            plugin.getDatabaseManager().endSession(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        plugin.getDatabaseManager().endSession(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        plugin.getDatabaseManager().resumeSession(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();

        // Time on the death screen is not time played.
        plugin.getDatabaseManager().endSession(player);

        if (plugin.getAntiFarmingManager().shouldCountDeath(player.getUniqueId())) {
            plugin.getDatabaseManager().incrementDeaths(player.getUniqueId());
            plugin.getMilestoneManager().checkDeathMilestones(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        // A player who dies to their own arrow or crystal is their own killer as far as the server is concerned.
        if (event.getEntity() instanceof Player victim && event.getEntity().getKiller() instanceof Player killer
                && !killer.equals(victim)) {
            if (plugin.getAntiFarmingManager().shouldCountKill(killer.getUniqueId(), victim.getUniqueId())) {
                plugin.getDatabaseManager().incrementKills(killer.getUniqueId());
                plugin.getMilestoneManager().checkKillMilestones(killer);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerChat(AsyncChatEvent event) {
        Player player = event.getPlayer();

        plugin.getDatabaseManager().incrementChatMessages(player.getUniqueId());
    }
}
