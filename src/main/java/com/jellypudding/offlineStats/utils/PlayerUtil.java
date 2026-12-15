package com.jellypudding.offlineStats.utils;

import com.jellypudding.offlineStats.OfflineStats;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.UUID;

public class PlayerUtil {

    public static UUID getPlayerUUID(String playerName) {
        Player onlinePlayer = Bukkit.getPlayerExact(playerName);
        if (onlinePlayer != null) {
            return onlinePlayer.getUniqueId();
        }

        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayerIfCached(playerName);
        if (offlinePlayer != null && offlinePlayer.hasPlayedBefore()) {
            return offlinePlayer.getUniqueId();
        }

        return JavaPlugin.getPlugin(OfflineStats.class).getDatabaseManager().getUuidByUsername(playerName);
    }

    public static String getExactPlayerName(String playerName) {
        Player onlinePlayer = Bukkit.getPlayerExact(playerName);
        if (onlinePlayer != null) {
            return onlinePlayer.getName();
        }

        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayerIfCached(playerName);
        if (offlinePlayer != null && offlinePlayer.hasPlayedBefore()) {
            String cachedName = offlinePlayer.getName();
            if (cachedName != null) {
                return cachedName;
            }
        }

        return playerName;
    }

    public static Component getPlayerDisplayName(String playerName, UUID playerUuid) {
        Player onlinePlayer = Bukkit.getPlayerExact(playerName);
        if (onlinePlayer != null) {
            return onlinePlayer.displayName();
        }

        Plugin chromaTagPlugin = Bukkit.getPluginManager().getPlugin("ChromaTag");
        if (chromaTagPlugin != null && chromaTagPlugin.isEnabled()) {
            try {
                Class<?> chromaTagClass = chromaTagPlugin.getClass();
                java.lang.reflect.Method getPlayerColourMethod = chromaTagClass.getMethod("getPlayerColor", UUID.class);
                TextColor colour = (TextColor) getPlayerColourMethod.invoke(chromaTagPlugin, playerUuid);

                if (colour != null) {
                    return Component.text(playerName, colour);
                }
            } catch (Exception e) {
            }
        }
        // Fallback.
        return Component.text(playerName, NamedTextColor.WHITE);
    }
}
