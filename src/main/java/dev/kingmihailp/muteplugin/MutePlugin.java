package dev.kingmihailp.muteplugin;

import dev.kingmihailp.muteplugin.command.MuteCommand;
import dev.kingmihailp.muteplugin.command.UnmuteCommand;
import dev.kingmihailp.muteplugin.listener.ChatListener;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public class MutePlugin extends JavaPlugin {

    private MuteManager muteManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        muteManager = new MuteManager(this);
        muteManager.load();

        registerCommands();
        getServer().getPluginManager().registerEvents(new ChatListener(this, muteManager), this);

        // Clean up expired mutes every 60 seconds (20 ticks/s × 60 = 1200 ticks)
        getServer().getScheduler().runTaskTimer(this, muteManager::cleanExpiredMutes, 1200L, 1200L);

        getLogger().info("MutePlugin v" + getDescription().getVersion() + " enabled.");
    }

    @Override
    public void onDisable() {
        if (muteManager != null) {
            muteManager.save();
        }
        getLogger().info("MutePlugin disabled.");
    }

    private void registerCommands() {
        MuteCommand   muteCmd   = new MuteCommand(this, muteManager);
        UnmuteCommand unmuteCmd = new UnmuteCommand(this, muteManager);

        PluginCommand mute   = Objects.requireNonNull(getCommand("mute"),   "Command 'mute' not found in plugin.yml");
        PluginCommand unmute = Objects.requireNonNull(getCommand("unmute"), "Command 'unmute' not found in plugin.yml");

        mute.setExecutor(muteCmd);
        mute.setTabCompleter(muteCmd);

        unmute.setExecutor(unmuteCmd);
        unmute.setTabCompleter(unmuteCmd);
    }

    public MuteManager getMuteManager() {
        return muteManager;
    }
}
