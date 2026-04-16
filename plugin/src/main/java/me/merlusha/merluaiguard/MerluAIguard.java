package me.merlusha.merluaiguard;

import cn.nukkit.plugin.PluginBase;
import me.merlusha.merluaiguard.bridge.PythonBridge;
import me.merlusha.merluaiguard.collector.DataCollector;
import me.merlusha.merluaiguard.commands.AICommand;
import me.merlusha.merluaiguard.notifications.TelegramBot;
import me.merlusha.merluaiguard.utils.ConfigManager;

public class MerluAIguard extends PluginBase {

    private static MerluAIguard instance;
    private ConfigManager configManager;
    private PythonBridge pythonBridge;
    private TelegramBot telegramBot;
    private DataCollector dataCollector;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();
        configManager = new ConfigManager(this);

        pythonBridge = new PythonBridge(this);
        telegramBot = new TelegramBot(this);
        dataCollector = new DataCollector(this);

        getServer().getCommandMap().register("ai", new AICommand(this));

        getLogger().info("MerluAIguard enabled successfully!");
    }

    @Override
    public void onDisable() {
        getLogger().info("MerluAIguard disabled.");
    }

    public static MerluAIguard getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public PythonBridge getPythonBridge() {
        return pythonBridge;
    }

    public TelegramBot getTelegramBot() {
        return telegramBot;
    }

    public DataCollector getDataCollector() {
        return dataCollector;
    }
}
