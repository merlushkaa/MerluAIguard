package me.merlusha.merluaiguard.collector;

import cn.nukkit.Player;
import cn.nukkit.event.EventHandler;
import cn.nukkit.event.Listener;
import cn.nukkit.event.entity.EntityDamageByEntityEvent;
import cn.nukkit.event.player.PlayerInteractEvent;
import cn.nukkit.event.player.PlayerMoveEvent;
import cn.nukkit.event.player.PlayerQuitEvent;
import cn.nukkit.math.Vector3;
import me.merlusha.merluaiguard.MerluAIguard;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class DataCollector implements Listener {

    private final MerluAIguard plugin;
    private final Map<UUID, PlayerData> playerDataMap = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> trainingLabels = new ConcurrentHashMap<>();
    private boolean realTimeDetection = false;

    public DataCollector(MerluAIguard plugin) {
        this.plugin = plugin;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        plugin.getServer().getScheduler().scheduleRepeatingTask(plugin, this::processData, plugin.getConfigManager().getCheckIntervalTicks());
    }

    public void setRealTimeDetection(boolean enabled) {
        this.realTimeDetection = enabled;
    }

    public void startTraining(Player player, int label) {
        trainingLabels.put(player.getUniqueId(), label);
        player.sendMessage("§aStarted collecting training data for you with label: " + (label == 1 ? "CHEATER" : "LEGIT"));
    }

    public void stopTraining(Player player) {
        trainingLabels.remove(player.getUniqueId());
        player.sendMessage("§cStopped collecting training data.");
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        PlayerData data = getPlayerData(player);
        
        Vector3 from = event.getFrom();
        Vector3 to = event.getTo();
        
        double deltaXYZ = from.distance(to);
        double deltaYaw = Math.abs(event.getTo().getYaw() - event.getFrom().getYaw());
        double deltaPitch = Math.abs(event.getTo().getPitch() - event.getFrom().getPitch());
        
        data.lastDeltaXYZ = deltaXYZ;
        data.lastDeltaRotation = deltaYaw + deltaPitch;
        data.motionConsistency = Math.abs(deltaXYZ - data.prevDeltaXYZ);
        data.prevDeltaXYZ = deltaXYZ;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() == PlayerInteractEvent.Action.LEFT_CLICK_AIR || event.getAction() == PlayerInteractEvent.Action.LEFT_CLICK_BLOCK) {
            getPlayerData(event.getPlayer()).recordClick();
        }
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player) {
            Player damager = (Player) event.getDamager();
            PlayerData data = getPlayerData(damager);
            
            double distance = damager.distance(event.getEntity());
            data.lastReach = distance;
            
            Vector3 direction = damager.getDirectionVector();
            Vector3 toEntity = event.getEntity().getLocation().subtract(damager.getLocation()).normalize();
            data.lastHitBoxAngle = Math.acos(direction.dot(toEntity));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        playerDataMap.remove(event.getPlayer().getUniqueId());
        trainingLabels.remove(event.getPlayer().getUniqueId());
    }

    private PlayerData getPlayerData(Player player) {
        return playerDataMap.computeIfAbsent(player.getUniqueId(), k -> new PlayerData());
    }

    private void processData() {
        for (Player player : plugin.getServer().getOnlinePlayers().values()) {
            PlayerData data = getPlayerData(player);
            double[] tickFeatures = data.snapshot();
            
            if (trainingLabels.containsKey(player.getUniqueId())) {
                saveTrainingData(tickFeatures, trainingLabels.get(player.getUniqueId()));
            }

            if (realTimeDetection) {
                data.sequence.add(tickFeatures);
                if (data.sequence.size() > 40) {
                    data.sequence.removeFirst();
                }
                
                if (data.sequence.size() == 40) {
                    plugin.getPythonBridge().predict(player, new ArrayList<>(data.sequence));
                }
            }
        }
    }

    private void saveTrainingData(double[] features, int label) {
        plugin.getServer().getScheduler().scheduleAsyncTask(plugin, new cn.nukkit.scheduler.AsyncTask() {
            @Override
            public void onRun() {
                try (BufferedWriter writer = new BufferedWriter(new FileWriter("train_data.csv", true))) {
                    StringBuilder sb = new StringBuilder();
                    for (double f : features) {
                        sb.append(f).append(",");
                    }
                    sb.append(label);
                    writer.write(sb.toString());
                    writer.newLine();
                } catch (IOException e) {
                    plugin.getLogger().error("Failed to save training data: " + e.getMessage());
                }
            }
        });
    }

    private static class PlayerData {
        double lastDeltaXYZ = 0;
        double lastDeltaRotation = 0;
        double lastReach = 0;
        double lastHitBoxAngle = 0;
        double motionConsistency = 0;
        double prevDeltaXYZ = 0;
        int clicksInTick = 0;
        
        LinkedList<double[]> sequence = new LinkedList<>();

        void recordClick() {
            clicksInTick++;
        }

        double[] snapshot() {
            double[] features = new double[]{
                lastDeltaXYZ,
                lastDeltaRotation,
                (double) clicksInTick,
                lastReach,
                lastHitBoxAngle,
                motionConsistency
            };
            clicksInTick = 0;
            lastReach = 0;
            lastHitBoxAngle = 0;
            return features;
        }
    }
}
