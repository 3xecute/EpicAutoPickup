package dev.autopickup.model;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.*;

public class PlayerData {

    private final UUID uuid;
    private final String name;

    // AP State
    private boolean apActive = false;
    private long apEndTime = 0L;
    private long lastUsed = 0L;

    // Settings
    private boolean soundEnabled = true;
    private boolean particleEnabled = true;
    private boolean actionbarEnabled = true;
    private boolean bossbarEnabled = true;
    private boolean xpCollectEnabled = true;
    private int radius = 5;

    // Storage
    private StorageMode storageMode = StorageMode.INVENTORY;
    private Location chestLocation = null;

    // Filter
    private FilterMode filterMode = FilterMode.BLACKLIST;
    private final Set<String> filterList = new HashSet<>();

    // Session log
    private int sessionItemsCollected = 0;
    private int sessionXpCollected = 0;
    private long sessionStartTime = 0L;
    private int lastSessionDuration = 0;
    private int totalItemsCollected = 0;

    // Chest set mode (waiting for player to right-click chest)
    private boolean awaitingChestSet = false;

    public PlayerData(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public UUID getUuid() { return uuid; }
    public String getName() { return name; }

    public boolean isApActive() {
        if (apActive && System.currentTimeMillis() > apEndTime && apEndTime != -1) {
            apActive = false;
        }
        return apActive;
    }

    public void enableAp(long durationSeconds) {
        this.apActive = true;
        this.apEndTime = durationSeconds == -1 ? -1 : System.currentTimeMillis() + (durationSeconds * 1000);
        this.sessionStartTime = System.currentTimeMillis();
        this.sessionItemsCollected = 0;
        this.sessionXpCollected = 0;
        this.lastUsed = System.currentTimeMillis();
    }

    public void disableAp() {
        if (apActive) {
            this.lastSessionDuration = (int) ((System.currentTimeMillis() - sessionStartTime) / 1000);
        }
        this.apActive = false;
        this.apEndTime = 0L;
    }

    public long getRemainingSeconds() {
        if (!apActive) return 0;
        if (apEndTime == -1) return -1; // unlimited
        long remaining = (apEndTime - System.currentTimeMillis()) / 1000;
        return Math.max(0, remaining);
    }

    public long getLastUsed() { return lastUsed; }

    public boolean isSoundEnabled() { return soundEnabled; }
    public void setSoundEnabled(boolean soundEnabled) { this.soundEnabled = soundEnabled; }

    public boolean isParticleEnabled() { return particleEnabled; }
    public void setParticleEnabled(boolean particleEnabled) { this.particleEnabled = particleEnabled; }

    public boolean isActionbarEnabled() { return actionbarEnabled; }
    public void setActionbarEnabled(boolean actionbarEnabled) { this.actionbarEnabled = actionbarEnabled; }

    public boolean isBossbarEnabled() { return bossbarEnabled; }
    public void setBossbarEnabled(boolean bossbarEnabled) { this.bossbarEnabled = bossbarEnabled; }

    public boolean isXpCollectEnabled() { return xpCollectEnabled; }
    public void setXpCollectEnabled(boolean xpCollectEnabled) { this.xpCollectEnabled = xpCollectEnabled; }

    public int getRadius() { return radius; }
    public void setRadius(int radius) { this.radius = radius; }

    public StorageMode getStorageMode() { return storageMode; }
    public void setStorageMode(StorageMode storageMode) { this.storageMode = storageMode; }

    public Location getChestLocation() { return chestLocation; }
    public void setChestLocation(Location chestLocation) { this.chestLocation = chestLocation; }

    public FilterMode getFilterMode() { return filterMode; }
    public void setFilterMode(FilterMode filterMode) { this.filterMode = filterMode; }

    public Set<String> getFilterList() { return filterList; }

    public boolean isItemAllowed(String materialName) {
        if (filterMode == FilterMode.WHITELIST) {
            return filterList.contains(materialName);
        } else {
            return !filterList.contains(materialName);
        }
    }

    public void addSessionItems(int amount) {
        this.sessionItemsCollected += amount;
        this.totalItemsCollected += amount;
    }

    public void addSessionXp(int amount) { this.sessionXpCollected += amount; }

    public int getSessionItemsCollected() { return sessionItemsCollected; }
    public int getSessionXpCollected() { return sessionXpCollected; }
    public int getLastSessionDuration() { return lastSessionDuration; }
    public int getTotalItemsCollected() { return totalItemsCollected; }

    public boolean isAwaitingChestSet() { return awaitingChestSet; }
    public void setAwaitingChestSet(boolean awaitingChestSet) { this.awaitingChestSet = awaitingChestSet; }

    public enum StorageMode {
        INVENTORY, CHEST
    }

    public enum FilterMode {
        WHITELIST, BLACKLIST
    }
}
