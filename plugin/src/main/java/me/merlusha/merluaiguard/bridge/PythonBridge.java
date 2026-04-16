package me.merlusha.merluaiguard.bridge;

import cn.nukkit.Player;
import com.google.gson.Gson;
import me.merlusha.merluaiguard.MerluAIguard;
import okhttp3.*;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class PythonBridge {

    private final MerluAIguard plugin;
    private final OkHttpClient client;
    private final Gson gson = new Gson();
    private final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    public PythonBridge(MerluAIguard plugin) {
        this.plugin = plugin;
        this.client = new OkHttpClient.Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .writeTimeout(5, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .build();
    }

    public void predict(Player player, List<double[]> sequence) {
        plugin.getServer().getScheduler().scheduleAsyncTask(plugin, new cn.nukkit.scheduler.AsyncTask() {
            @Override
            public void onRun() {
                String url = plugin.getConfigManager().getPythonServiceUrl() + "/predict";
                String json = gson.toJson(new PredictRequest(player.getName(), sequence));

                RequestBody body = RequestBody.create(json, JSON);
                Request request = new Request.Builder()
                        .url(url)
                        .post(body)
                        .build();

                try (Response response = client.newCall(request).execute()) {
                    if (response.isSuccessful() && response.body() != null) {
                        PredictResponse result = gson.fromJson(response.body().string(), PredictResponse.class);
                        handlePrediction(player, result);
                    }
                } catch (IOException e) {
                    plugin.getLogger().error("AI Service prediction failed: " + e.getMessage());
                }
            }
        });
    }

    public void train() {
        plugin.getServer().getScheduler().scheduleAsyncTask(plugin, new cn.nukkit.scheduler.AsyncTask() {
            @Override
            public void onRun() {
                String url = plugin.getConfigManager().getPythonServiceUrl() + "/train";
                Request request = new Request.Builder()
                        .url(url)
                        .post(RequestBody.create("", null))
                        .build();

                try (Response response = client.newCall(request).execute()) {
                    if (response.isSuccessful()) {
                        plugin.getLogger().info("AI Training started successfully.");
                    }
                } catch (IOException e) {
                    plugin.getLogger().error("AI Service training failed: " + e.getMessage());
                }
            }
        });
    }

    private void handlePrediction(Player player, PredictResponse response) {
        double prob = response.probability;
        double minProb = plugin.getConfigManager().getMinProbability();
        double softProb = plugin.getConfigManager().getSoftCheatThreshold();
        String mode = plugin.getConfigManager().getActionMode();

        if (prob >= minProb) {
            if ("BAN".equalsIgnoreCase(mode)) {
                plugin.getServer().getScheduler().scheduleTask(plugin, () -> {
                    player.kick("§c[MerluAIguard] Banned for Cheating (Prob: " + (int)(prob * 100) + "%)", false);
                    plugin.getServer().broadcastMessage("§c[MerluAIguard] Player " + player.getName() + " was banned for cheating.");
                });
            } else if ("REPORT".equalsIgnoreCase(mode)) {
                plugin.getLogger().warning("High cheat probability detected for " + player.getName() + ": " + prob);
            }
            
            if (plugin.getConfigManager().isTelegramAlertsEnabled()) {
                plugin.getTelegramBot().sendAlert(player.getName(), prob, "CRITICAL (BAN LEVEL)");
            }
        } else if (prob >= softProb) {
            if (plugin.getConfigManager().isTelegramAlertsEnabled()) {
                plugin.getTelegramBot().sendAlert(player.getName(), prob, "SUSPICIOUS");
            }
        }
    }

    private static class PredictRequest {
        String nick;
        List<double[]> sequence;

        public PredictRequest(String nick, List<double[]> sequence) {
            this.nick = nick;
            this.sequence = sequence;
        }
    }

    private static class PredictResponse {
        double probability;
    }
}
