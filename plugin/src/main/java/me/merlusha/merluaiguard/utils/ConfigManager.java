package me.merlusha.merluaiguard.utils;

import cn.nukkit.utils.Config;
import me.merlusha.merluaiguard.MerluAIguard;

public class ConfigManager {

    private final MerluAIguard plugin;
    private Config config;

    public ConfigManager(MerluAIguard plugin) {
        this.plugin = plugin;
        this.config = plugin.getConfig();
    }

    public void reload() {
        plugin.reloadConfig();
        this.config = plugin.getConfig();
    }

    public int getCheckIntervalTicks() {
        return config.getInt("check-interval-ticks", 20);
    }

    public String getActionMode() {
        return config.getString("action-mode", "REPORT");
    }

    public boolean isTelegramAlertsEnabled() {
        return config.getBoolean("telegram-alerts", true);
    }

    public double getMinProbability() {
        return config.getDouble("min-probability", 0.95);
    }

    public double getSoftCheatThreshold() {
        return config.getDouble("soft-cheat-threshold", 0.75);
    }

    public String getPythonServiceUrl() {
        return config.getString("python-service-url", "http://localhost:8000");
    }

    public String getTelegramToken() {
        return config.getString("telegram-token", "YOUR_BOT_TOKEN");
    }

    public String getTelegramChatId() {
        return config.getString("telegram-chat-id", "YOUR_CHAT_ID");
    }
}
