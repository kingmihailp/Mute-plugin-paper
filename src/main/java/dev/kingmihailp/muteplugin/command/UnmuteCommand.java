package dev.kingmihailp.muteplugin.command;

import dev.kingmihailp.muteplugin.MessageUtil;
import dev.kingmihailp.muteplugin.MuteManager;
import dev.kingmihailp.muteplugin.MutePlugin;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class UnmuteCommand implements CommandExecutor, TabCompleter {

    private final MutePlugin plugin;
    private final MuteManager muteManager;

    public UnmuteCommand(MutePlugin plugin, MuteManager muteManager) {
        this.plugin = plugin;
        this.muteManager = muteManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("muteplugin.unmute")) {
            sender.sendMessage(MessageUtil.colorize(msg("no-permission")));
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(MessageUtil.colorize(msg("usage-unmute")));
            return true;
        }

        String targetName = args[0];

        // Resolve player
        Player onlineTarget = Bukkit.getPlayer(targetName);
        UUID   targetUuid;
        String targetDisplayName;

        if (onlineTarget != null) {
            targetUuid        = onlineTarget.getUniqueId();
            targetDisplayName = onlineTarget.getName();
        } else {
            @SuppressWarnings("deprecation")
            OfflinePlayer offline = Bukkit.getOfflinePlayerIfCached(targetName);
            if (offline == null || offline.getName() == null) {
                sender.sendMessage(MessageUtil.colorize(
                    msg("player-not-found").replace("{player}", targetName)));
                return true;
            }
            targetUuid        = offline.getUniqueId();
            targetDisplayName = offline.getName();
        }

        if (!muteManager.isMuted(targetUuid)) {
            sender.sendMessage(MessageUtil.colorize(
                msg("not-muted").replace("{player}", targetDisplayName)));
            return true;
        }

        muteManager.removeMute(targetUuid);

        sender.sendMessage(MessageUtil.colorize(
            msg("unmute-success").replace("{player}", targetDisplayName)));

        notifyStaff(sender, msg("unmute-notify")
            .replace("{player}", targetDisplayName)
            .replace("{muter}", sender.getName()));

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("muteplugin.unmute")) return Collections.emptyList();

        if (args.length == 1) {
            // Suggest currently muted players
            Collection<?> mutes = muteManager.getAllMutes();
            return mutes.stream()
                .map(m -> ((dev.kingmihailp.muteplugin.MuteData) m).getPlayerName())
                .filter(name -> name.toLowerCase().startsWith(args[0].toLowerCase()))
                .collect(Collectors.toList());
        }

        return Collections.emptyList();
    }

    private String msg(String key) {
        String prefix  = plugin.getConfig().getString("messages.prefix", "");
        String message = plugin.getConfig().getString("messages." + key, key);
        return prefix + message;
    }

    private void notifyStaff(CommandSender sender, String rawMessage) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.hasPermission("muteplugin.notify") && !p.getName().equals(sender.getName())) {
                p.sendMessage(MessageUtil.colorize(rawMessage));
            }
        }
    }
}
