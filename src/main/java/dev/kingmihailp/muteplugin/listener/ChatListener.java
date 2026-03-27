package dev.kingmihailp.muteplugin.listener;

import dev.kingmihailp.muteplugin.MessageUtil;
import dev.kingmihailp.muteplugin.MuteData;
import dev.kingmihailp.muteplugin.MuteManager;
import dev.kingmihailp.muteplugin.MutePlugin;
import dev.kingmihailp.muteplugin.TimeParser;
import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public class ChatListener implements Listener {

    private final MutePlugin plugin;
    private final MuteManager muteManager;

    public ChatListener(MutePlugin plugin, MuteManager muteManager) {
        this.plugin = plugin;
        this.muteManager = muteManager;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();

        if (player.hasPermission("muteplugin.bypass")) return;

        MuteData data = muteManager.getMute(player.getUniqueId());
        if (data == null) return;

        event.setCancelled(true);

        if (data.isPermanent()) {
            player.sendMessage(MessageUtil.colorize(
                plugin.getConfig().getString("messages.chat-blocked-permanent",
                    "&cВы замьючены навсегда и не можете писать в чат!")
            ));
        } else {
            String remaining = TimeParser.format(data.getRemainingMillis());
            player.sendMessage(MessageUtil.colorize(
                plugin.getConfig().getString("messages.chat-blocked",
                        "&cВы замьючены! Оставшееся время: &e{remaining}&c.")
                    .replace("{remaining}", remaining)
            ));
        }
    }
}
