package dev.kingmihailp.muteplugin.command;

import dev.kingmihailp.muteplugin.MessageUtil;
import dev.kingmihailp.muteplugin.MuteData;
import dev.kingmihailp.muteplugin.MuteManager;
import dev.kingmihailp.muteplugin.MutePlugin;
import dev.kingmihailp.muteplugin.TimeParser;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class MuteCommand implements CommandExecutor, TabCompleter {

    private final MutePlugin plugin;
    private final MuteManager muteManager;

    public MuteCommand(MutePlugin plugin, MuteManager muteManager) {
        this.plugin = plugin;
        this.muteManager = muteManager;
    }

    // -------------------------------------------------------------------------
    // /mute execution
    // -------------------------------------------------------------------------

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("muteplugin.mute")) {
            sender.sendMessage(MessageUtil.colorize(msg("no-permission")));
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(MessageUtil.colorize(msg("usage-mute")));
            return true;
        }

        // /mute list
        if (args[0].equalsIgnoreCase("list")) {
            handleList(sender);
            return true;
        }

        // /mute check <player>
        if (args[0].equalsIgnoreCase("check")) {
            if (args.length < 2) {
                sender.sendMessage(MessageUtil.colorize(msg("usage-mute")));
                return true;
            }
            handleCheck(sender, args[1]);
            return true;
        }

        // /mute <player> <duration> [reason...]
        if (args.length < 2) {
            sender.sendMessage(MessageUtil.colorize(msg("usage-mute")));
            return true;
        }

        String targetName = args[0];
        String timeArg    = args[1];
        String reason     = args.length > 2
            ? String.join(" ", Arrays.copyOfRange(args, 2, args.length))
            : plugin.getConfig().getString("default-reason", "Причина не указана");

        // Parse duration
        long duration;
        try {
            duration = TimeParser.parse(timeArg);
        } catch (IllegalArgumentException e) {
            sender.sendMessage(MessageUtil.colorize(msg("invalid-time")));
            return true;
        }

        // Resolve target player (online first, then cached offline)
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

        // Already muted?
        if (muteManager.isMuted(targetUuid)) {
            sender.sendMessage(MessageUtil.colorize(
                msg("already-muted").replace("{player}", targetDisplayName)));
            return true;
        }

        // Create and store mute
        long expiryTime = (duration == -1) ? -1 : System.currentTimeMillis() + duration;
        MuteData muteData = new MuteData(targetUuid, targetDisplayName, sender.getName(), reason, expiryTime);
        muteManager.addMute(muteData);

        if (duration == -1) {
            // --- Permanent mute ---
            sender.sendMessage(MessageUtil.colorize(
                msg("mute-permanent")
                    .replace("{player}", targetDisplayName)
                    .replace("{reason}", reason)));

            if (onlineTarget != null) {
                onlineTarget.sendMessage(MessageUtil.colorize(
                    msg("muted-player-permanent")
                        .replace("{muter}", sender.getName())
                        .replace("{reason}", reason)));
            }

            notifyStaff(sender, msg("mute-notify-permanent")
                .replace("{player}", targetDisplayName)
                .replace("{muter}", sender.getName())
                .replace("{reason}", reason));
        } else {
            // --- Timed mute ---
            String durationStr = TimeParser.format(duration);

            sender.sendMessage(MessageUtil.colorize(
                msg("mute-success")
                    .replace("{player}", targetDisplayName)
                    .replace("{duration}", durationStr)
                    .replace("{reason}", reason)));

            if (onlineTarget != null) {
                onlineTarget.sendMessage(MessageUtil.colorize(
                    msg("muted-player")
                        .replace("{muter}", sender.getName())
                        .replace("{duration}", durationStr)
                        .replace("{reason}", reason)));
            }

            notifyStaff(sender, msg("mute-notify")
                .replace("{player}", targetDisplayName)
                .replace("{muter}", sender.getName())
                .replace("{duration}", durationStr)
                .replace("{reason}", reason));
        }

        return true;
    }

    // -------------------------------------------------------------------------
    // Sub-commands
    // -------------------------------------------------------------------------

    private void handleList(CommandSender sender) {
        Collection<MuteData> all = muteManager.getAllMutes();
        sender.sendMessage(MessageUtil.colorize(
            msg("list-header").replace("{count}", String.valueOf(all.size()))));

        if (all.isEmpty()) {
            sender.sendMessage(MessageUtil.colorize(msg("list-empty")));
            return;
        }

        for (MuteData data : all) {
            if (data.isPermanent()) {
                sender.sendMessage(MessageUtil.colorize(
                    msg("list-entry-permanent")
                        .replace("{player}", data.getPlayerName())
                        .replace("{muter}",  data.getMuterName())
                        .replace("{reason}", data.getReason())));
            } else {
                sender.sendMessage(MessageUtil.colorize(
                    msg("list-entry")
                        .replace("{player}",    data.getPlayerName())
                        .replace("{remaining}", TimeParser.format(data.getRemainingMillis()))
                        .replace("{muter}",     data.getMuterName())
                        .replace("{reason}",    data.getReason())));
            }
        }
    }

    private void handleCheck(CommandSender sender, String targetName) {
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
                return;
            }
            targetUuid        = offline.getUniqueId();
            targetDisplayName = offline.getName();
        }

        MuteData data = muteManager.getMute(targetUuid);
        if (data == null) {
            sender.sendMessage(MessageUtil.colorize(
                msg("check-not-muted").replace("{player}", targetDisplayName)));
            return;
        }

        if (data.isPermanent()) {
            sender.sendMessage(MessageUtil.colorize(
                msg("check-muted-permanent")
                    .replace("{player}", targetDisplayName)
                    .replace("{muter}",  data.getMuterName())
                    .replace("{reason}", data.getReason())));
        } else {
            sender.sendMessage(MessageUtil.colorize(
                msg("check-muted")
                    .replace("{player}",   targetDisplayName)
                    .replace("{muter}",    data.getMuterName())
                    .replace("{duration}", TimeParser.format(data.getRemainingMillis()))
                    .replace("{reason}",   data.getReason())));
        }
    }

    // -------------------------------------------------------------------------
    // Tab completion
    // -------------------------------------------------------------------------

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("muteplugin.mute")) return Collections.emptyList();

        if (args.length == 1) {
            List<String> completions = new ArrayList<>(List.of("list", "check"));
            Bukkit.getOnlinePlayers().stream()
                .map(Player::getName)
                .filter(name -> name.toLowerCase().startsWith(args[0].toLowerCase()))
                .forEach(completions::add);
            return completions;
        }

        if (args.length == 2) {
            if (args[0].equalsIgnoreCase("check")) {
                return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
            }
            if (!args[0].equalsIgnoreCase("list")) {
                List<String> times = List.of("1m", "5m", "10m", "30m", "1h", "6h", "12h", "1d", "3d", "7d", "1mo", "1y", "perm");
                return times.stream()
                    .filter(t -> t.startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
            }
        }

        return Collections.emptyList();
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private String msg(String key) {
        String prefix  = plugin.getConfig().getString("messages.prefix", "");
        String message = plugin.getConfig().getString("messages." + key, key);
        return prefix + message;
    }

    /** Sends a notification to all online players with muteplugin.notify (excluding the sender). */
    private void notifyStaff(CommandSender sender, String rawMessage) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.hasPermission("muteplugin.notify") && !p.getName().equals(sender.getName())) {
                p.sendMessage(MessageUtil.colorize(rawMessage));
            }
        }
    }
}
