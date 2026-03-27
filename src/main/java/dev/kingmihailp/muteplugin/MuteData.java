package dev.kingmihailp.muteplugin;

import java.util.UUID;

public class MuteData {

    private final UUID playerUuid;
    private final String playerName;
    private final String muterName;
    private final String reason;
    private final long expiryTime; // milliseconds epoch; -1 means permanent

    public MuteData(UUID playerUuid, String playerName, String muterName, String reason, long expiryTime) {
        this.playerUuid = playerUuid;
        this.playerName = playerName;
        this.muterName = muterName;
        this.reason = reason;
        this.expiryTime = expiryTime;
    }

    public UUID getPlayerUuid() {
        return playerUuid;
    }

    public String getPlayerName() {
        return playerName;
    }

    public String getMuterName() {
        return muterName;
    }

    public String getReason() {
        return reason;
    }

    public long getExpiryTime() {
        return expiryTime;
    }

    public boolean isPermanent() {
        return expiryTime == -1;
    }

    public boolean isExpired() {
        return !isPermanent() && System.currentTimeMillis() > expiryTime;
    }

    public long getRemainingMillis() {
        if (isPermanent()) return Long.MAX_VALUE;
        return Math.max(0, expiryTime - System.currentTimeMillis());
    }
}
