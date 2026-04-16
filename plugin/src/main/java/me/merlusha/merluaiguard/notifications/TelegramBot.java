package me.merlusha.merluaiguard.notifications;

import me.merlusha.merluaiguard.MerluAIguard;
import okhttp3.*;

import java.io.IOException;

public class TelegramBot {

    private final MerluAIguard plugin;
    private final OkHttpClient client;
    private final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    public TelegramBot(MerluAIguard plugin) {
        this.plugin = plugin;
        this.client = new OkHttpClient();
    }

    public void sendAlert(String player, double probability, String level) {
        String token = plugin.getConfigManager().getTelegramToken();
        String chatId = plugin.getConfigManager().getTelegramChatId();
        
        if ("YOUR_BOT_TOKEN".equals(token) || "YOUR_CHAT_ID".equals(chatId)) {
            return;
        }

        String message = String.format("🚨 *MerluAIguard Alert* 🚨\n\nPlayer: *%s*\nLevel: *%s*\nProbability: *%.2f%%*\n\nAction: *%s*", 
            player, level, probability * 100, plugin.getConfigManager().getActionMode());

        plugin.getServer().getScheduler().scheduleAsyncTask(plugin, new cn.nukkit.scheduler.AsyncTask() {
            @Override
            public void onRun() {
                String url = "https://api.telegram.org/bot" + token + "/sendMessage";
                String jsonBody = String.format("{\"chat_id\": \"%s\", \"text\": \"%s\", \"parse_mode\": \"Markdown\"}", 
                    chatId, message.replace("\n", "\\n"));

                RequestBody body = RequestBody.create(jsonBody, JSON);
                Request request = new Request.Builder()
                        .url(url)
                        .post(body)
                        .build();

                try (Response response = client.newCall(request).execute()) {
                    if (!response.isSuccessful()) {
                        plugin.getLogger().error("Telegram notification failed: " + response.code());
                    }
                } catch (IOException e) {
                    plugin.getLogger().error("Telegram notification error: " + e.getMessage());
                }
            }
        });
    }
}
