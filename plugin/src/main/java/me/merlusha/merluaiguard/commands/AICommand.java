package me.merlusha.merluaiguard.commands;

import cn.nukkit.Player;
import cn.nukkit.command.Command;
import cn.nukkit.command.CommandSender;
import me.merlusha.merluaiguard.MerluAIguard;

import java.util.Optional;

public class AICommand extends Command {

    private final MerluAIguard plugin;

    public AICommand(MerluAIguard plugin) {
        super("ai", "Main command for MerluAIguard", "/ai <train|start>");
        this.plugin = plugin;
        this.setPermission("merluaiguard.admin");
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        if (!testPermission(sender)) return false;

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "train":
                handleTrain(sender, args);
                break;
            case "start":
                plugin.getDataCollector().setRealTimeDetection(true);
                sender.sendMessage("§a[MerluAIguard] Real-time detection enabled.");
                break;
            case "stop":
                plugin.getDataCollector().setRealTimeDetection(false);
                sender.sendMessage("§c[MerluAIguard] Real-time detection disabled.");
                break;
            default:
                sendHelp(sender);
                break;
        }

        return true;
    }

    private void handleTrain(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /ai train <add|start|stop>");
            return;
        }

        switch (args[1].toLowerCase()) {
            case "add":
                if (args.length < 4) {
                    sender.sendMessage("§cUsage: /ai train add <nick> <label (0=Legit, 1=Cheater)>");
                    return;
                }
                String nick = args[2];
                int trainLabel;
                try {
                    trainLabel = Integer.parseInt(args[3]);
                } catch (NumberFormatException e) {
                    sender.sendMessage("§cLabel must be 0 or 1.");
                    return;
                }
                
                Optional<Player> player = plugin.getServer().getPlayer(nick);
                if (player.isPresent()) {
                    plugin.getDataCollector().startTraining(player.get(), trainLabel);
                } else {
                    sender.sendMessage("§cPlayer not found.");
                }
                break;
            case "start":
                plugin.getPythonBridge().train();
                sender.sendMessage("§a[MerluAIguard] Training request sent to AI service.");
                break;
            case "stop":
                if (args.length < 3) {
                    sender.sendMessage("§cUsage: /ai train stop <nick>");
                    return;
                }
                Optional<Player> stopPlayer = plugin.getServer().getPlayer(args[2]);
                if (stopPlayer.isPresent()) {
                    plugin.getDataCollector().stopTraining(stopPlayer.get());
                } else {
                    sender.sendMessage("§cPlayer not found.");
                }
                break;
            default:
                sender.sendMessage("§cUnknown train command.");
                break;
        }
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage("§6MerluAIguard Help ");
        sender.sendMessage("§e/ai train add <nick> <label> §7- Collect data (0=Legit, 1=Cheat)");
        sender.sendMessage("§e/ai train start §7- Start training on AI service");
        sender.sendMessage("§e/ai train stop <nick> §7- Stop data collection");
        sender.sendMessage("§e/ai start §7- Enable AI detection");
        sender.sendMessage("§e/ai stop §7- Disable AI detection");
    }
}
