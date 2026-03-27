package dev.kingmihailp.muteplugin;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class MuteManager {

    private final MutePlugin plugin;
    private final Map<UUID, MuteData> mutes = new HashMap<>();

    private File dataFile;

    public MuteManager(MutePlugin plugin) {
        this.plugin = plugin;
    }

    // -------------------------------------------------------------------------
    // Persistence
    // -------------------------------------------------------------------------

    public void load() {
        dataFile = new File(plugin.getDataFolder(), "data.yml");

        if (!dataFile.exists()) {
            try {
                plugin.getDataFolder().mkdirs();
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Could not create data.yml: " + e.getMessage());
            }
        }

        YamlConfiguration dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        mutes.clear();

        ConfigurationSection section = dataConfig.getConfigurationSection("mutes");
        if (section == null) {
            plugin.getLogger().info("No mutes found in data.yml.");
            return;
        }

        int loaded = 0;
        for (String uuidStr : section.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(uuidStr);
                ConfigurationSection entry = section.getConfigurationSection(uuidStr);
                if (entry == null) continue;

                String playerName = entry.getString("name", "Unknown");
                String muterName  = entry.getString("muter", "Console");
                String reason     = entry.getString("reason", "No reason");
                long   expiryTime = entry.getLong("expiry", -1);

                MuteData data = new MuteData(uuid, playerName, muterName, reason, expiryTime);
                if (!data.isExpired()) {
                    mutes.put(uuid, data);
                    loaded++;
                }
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Skipping invalid UUID in data.yml: " + uuidStr);
            }
        }

        plugin.getLogger().info("Loaded " + loaded + " active mute(s).");
    }

    public void save() {
        if (dataFile == null) return;

        YamlConfiguration dataConfig = new YamlConfiguration();

        for (Map.Entry<UUID, MuteData> entry : mutes.entrySet()) {
            MuteData data = entry.getValue();
            String path   = "mutes." + entry.getKey();

            dataConfig.set(path + ".name",   data.getPlayerName());
            dataConfig.set(path + ".muter",  data.getMuterName());
            dataConfig.set(path + ".reason", data.getReason());
            dataConfig.set(path + ".expiry", data.getExpiryTime());
        }

        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save data.yml: " + e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // Mute operations
    // -------------------------------------------------------------------------

    public boolean isMuted(UUID uuid) {
        MuteData data = mutes.get(uuid);
        if (data == null) return false;
        if (data.isExpired()) {
            mutes.remove(uuid);
            return false;
        }
        return true;
    }

    /**
     * Returns the mute entry, or {@code null} if the player is not muted / has expired.
     */
    public MuteData getMute(UUID uuid) {
        MuteData data = mutes.get(uuid);
        if (data == null) return null;
        if (data.isExpired()) {
            mutes.remove(uuid);
            return null;
        }
        return data;
    }

    public void addMute(MuteData data) {
        mutes.put(data.getPlayerUuid(), data);
        save();
    }

    /** Returns {@code true} if the player was actually muted. */
    public boolean removeMute(UUID uuid) {
        boolean removed = mutes.remove(uuid) != null;
        if (removed) save();
        return removed;
    }

    /** Returns an unmodifiable snapshot of active (non-expired) mutes. */
    public Collection<MuteData> getAllMutes() {
        mutes.entrySet().removeIf(e -> e.getValue().isExpired());
        return Collections.unmodifiableCollection(new ArrayList<>(mutes.values()));
    }

    /** Called periodically to remove expired mutes and persist the change. */
    public void cleanExpiredMutes() {
        int before = mutes.size();
        mutes.entrySet().removeIf(e -> e.getValue().isExpired());
        int removed = before - mutes.size();
        if (removed > 0) {
            save();
            plugin.getLogger().info("Cleaned " + removed + " expired mute(s).");
        }
    }
}
