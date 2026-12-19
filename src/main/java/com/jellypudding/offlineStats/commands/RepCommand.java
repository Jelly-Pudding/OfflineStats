package com.jellypudding.offlineStats.commands;

import com.jellypudding.offlineStats.OfflineStats;
import com.jellypudding.offlineStats.database.PlayerStats;
import com.jellypudding.offlineStats.utils.PlayerUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.awt.Color;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class RepCommand implements CommandExecutor {

    public enum Kind {
        GOOD("goodrep", "positive", NamedTextColor.GREEN, Color.GREEN,
            "You can't give yourself positive reputation you dopey narcissist."),
        BAD("badrep", "negative", NamedTextColor.RED, Color.RED,
            "I am sorry you feel that way, but you can't give negative reputation to yourself.");

        private final String command;
        private final String word;
        private final NamedTextColor chatColor;
        private final Color discordColor;
        private final String selfRefusal;

        Kind(String command, String word, NamedTextColor chatColor, Color discordColor, String selfRefusal) {
            this.command = command;
            this.word = word;
            this.chatColor = chatColor;
            this.discordColor = discordColor;
            this.selfRefusal = selfRefusal;
        }
    }

    private final OfflineStats plugin;
    private final Kind kind;

    public RepCommand(OfflineStats plugin, Kind kind) {
        this.plugin = plugin;
        this.kind = kind;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(Component.text("Only players can give reputation!", NamedTextColor.RED));
            return true;
        }

        Player giver = (Player) sender;

        if (args.length == 0) {
            sender.sendMessage(Component.text("Usage: /" + kind.command + " <player>", NamedTextColor.YELLOW));
            return true;
        }

        String targetName = args[0];
        UUID targetUuid = PlayerUtil.getPlayerUUID(targetName);

        if (targetUuid == null) {
            sender.sendMessage(Component.text("Player '", NamedTextColor.RED)
                .append(Component.text(targetName, NamedTextColor.YELLOW))
                .append(Component.text("' not found.", NamedTextColor.RED)));
            return true;
        }

        if (giver.getUniqueId().equals(targetUuid)) {
            sender.sendMessage(Component.text(kind.selfRefusal, NamedTextColor.RED));
            return true;
        }

        PlayerStats targetStats = plugin.getDatabaseManager().getPlayerStats(targetUuid);
        if (targetStats == null) {
            sender.sendMessage(Component.text("Player '", NamedTextColor.RED)
                .append(Component.text(targetName, NamedTextColor.YELLOW))
                .append(Component.text("' has never joined the server.", NamedTextColor.RED)));
            return true;
        }

        String existingRepType = plugin.getDatabaseManager().getExistingRepType(giver.getUniqueId(), targetUuid);
        if (kind.word.equals(existingRepType)) {
            sender.sendMessage(Component.text("You have already given " + kind.word + " reputation to this player.", NamedTextColor.RED));
            return true;
        }

        if (!plugin.getDatabaseManager().canGiveReputation(giver.getUniqueId(), targetUuid)) {
            long remaining = plugin.getDatabaseManager().getRepCooldownRemaining(giver.getUniqueId(), targetUuid);
            String timeRemaining = formatDuration(remaining);
            sender.sendMessage(Component.text("You must wait ", NamedTextColor.RED)
                .append(Component.text(timeRemaining, NamedTextColor.YELLOW))
                .append(Component.text(" before changing your reputation for this player.", NamedTextColor.RED)));
            return true;
        }

        plugin.getDatabaseManager().giveReputation(giver.getUniqueId(), targetUuid, kind == Kind.GOOD);

        Player targetPlayer = Bukkit.getPlayer(targetUuid);
        Component targetDisplayName = targetPlayer != null
            ? targetPlayer.displayName()
            : PlayerUtil.getPlayerDisplayName(targetStats.getUsername(), targetUuid);
        Component giverDisplayName = giver.displayName();

        Component message = Component.empty()
            .append(giverDisplayName)
            .append(Component.text(" gave " + kind.word + " reputation to ", kind.chatColor))
            .append(targetDisplayName)
            .append(Component.text(".", kind.chatColor));

        Bukkit.getServer().broadcast(message);

        String discordMessage = giver.getName() + " gave " + kind.word + " reputation to " + targetStats.getUsername() + ".";
        plugin.getDiscordUtil().sendMessage("Reputation", discordMessage, kind.discordColor);

        plugin.getMilestoneManager().checkReputationMilestones(targetUuid);

        return true;
    }

    private String formatDuration(long milliseconds) {
        long hours = TimeUnit.MILLISECONDS.toHours(milliseconds);
        long minutes = TimeUnit.MILLISECONDS.toMinutes(milliseconds) % 60;

        if (hours > 0) {
            String hourText = hours == 1 ? "hour" : "hours";
            String minuteText = minutes == 1 ? "minute" : "minutes";
            return hours + " " + hourText + ", " + minutes + " " + minuteText;
        } else {
            String minuteText = minutes == 1 ? "minute" : "minutes";
            return minutes + " " + minuteText;
        }
    }
}

