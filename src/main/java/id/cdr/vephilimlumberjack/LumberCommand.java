package id.cdr.vephilimlumberjack;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class LumberCommand implements CommandExecutor, TabCompleter {
    private final CdrVephilimLumberjack plugin;

    public LumberCommand(CdrVephilimLumberjack plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if(sender instanceof Player player && sender.hasPermission("cdrvephilimlumberjack.admin")) {
                if(plugin.timingPreview().blocksLegacy(player.getUniqueId())) {ui(sender,"&cFinish or cancel the current job first.");return true;}
                plugin.adminMenu().open(player);
            } else help(sender);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "node" -> handleNode(sender, args);
            case "timber" -> handleTimber(sender, args);
            case "reload" -> handleReload(sender);
            case "status" -> handleStatus(sender);
            case "test" -> handleTest(sender, args);
            case "station" -> handleStation(sender, args);
            case "recovery" -> handleRecovery(sender,args);
            default -> help(sender);
        }
        return true;
    }

    private void handleRecovery(CommandSender sender,String[] args){
        // Console only: reconciliation requires verifying provider and player data independently.
        if(!(sender instanceof org.bukkit.command.ConsoleCommandSender)){ui(sender,"&cConsole only.");return;}
        SaleJournal journal=plugin.saleJournal();
        if(journal==null){ui(sender,"&cJournal unavailable.");return;}
        try{
            if(args.length==2&&args[1].equalsIgnoreCase("list")){
                sender.sendMessage("Pending sales: "+journal.pending());return;
            }
            if(args.length==5&&args[1].equalsIgnoreCase("resolve")&&args[4].equals("VERIFIED")){
                java.util.UUID player=java.util.UUID.fromString(args[2]),tx=java.util.UUID.fromString(args[3]);
                journal.finish(player,tx,"MANUALLY_RECONCILED");
                plugin.getLogger().warning("MANUAL SALE RECONCILIATION player="+player+" tx="+tx);
                sender.sendMessage("Record archived; no item or money operation was performed.");return;
            }
            sender.sendMessage("/lumber recovery list | /lumber recovery resolve <player-uuid> <tx-uuid> VERIFIED");
        }catch(java.io.IOException|IllegalArgumentException ex){sender.sendMessage("Recovery failed: "+ex.getMessage());}
    }
    private void handleNode(CommandSender sender, String[] args) {
        if (!sender.hasPermission("cdrvephilimlumberjack.node")) {
            noPermission(sender);
            return;
        }
        if (args.length < 2) {
            ui(sender, "&e/lumber node <create|remove|list|info>");
            return;
        }

        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "create" -> {
                if (!(sender instanceof Player player)) {
                    ui(sender, "&cCommand ini harus dijalankan oleh player.");
                    return;
                }
                if (args.length < 3) {
                    ui(sender, "&e/lumber node create <id>");
                    return;
                }
                Block target = player.getTargetBlockExact(6);
                if (target == null || !Tag.LOGS.isTagged(target.getType())) {
                    ui(sender, "&cArahkan crosshair ke batang pohon dalam jarak 6 blok.");
                    return;
                }
                if (plugin.nodes().get(args[2]) != null) {
                    ui(sender, "&cNode dengan ID itu sudah ada.");
                    return;
                }
                TreeNode owner = plugin.nodes().getByBlock(target);
                if (owner != null) {
                    ui(sender, "&cPohon ini sudah terdaftar sebagai &f" + owner.id() + "&c.");
                    return;
                }

                TreeNode node = plugin.nodes().create(args[2], target);
                if(node==null){ui(sender,"&cInvalid ID or node save failed.");return;}
                ui(sender, "&aNode &f" + node.id() + " &adibuat. &7Batang + daun: &f" + plugin.nodes().blockCount(node) + " blok");
            }
            case "remove" -> {
                if (args.length < 3) {
                    ui(sender, "&e/lumber node remove <id>");
                    return;
                }
                if (plugin.nodes().remove(args[2])) ui(sender, "&aNode berhasil dihapus.");
                else ui(sender, "&cNode tidak ditemukan.");
            }
            case "list" -> {
                Collection<TreeNode> nodes = plugin.nodes().all();
                if (nodes.isEmpty()) {
                    ui(sender, "&7Belum ada lumber node.");
                    return;
                }
                ui(sender, "&6Lumber Nodes &7(" + nodes.size() + "): &f"
                        + nodes.stream().map(TreeNode::id).collect(Collectors.joining(", ")));
            }
            case "info" -> {
                if (args.length < 3) {
                    ui(sender, "&e/lumber node info <id>");
                    return;
                }
                TreeNode node = plugin.nodes().get(args[2]);
                if (node == null) {
                    ui(sender, "&cNode tidak ditemukan.");
                    return;
                }
                ui(sender, "&6" + node.id()
                        + " &7| &f" + node.worldName() + " " + node.x() + " " + node.y() + " " + node.z()
                        + " &7| Tree blocks: &f" + plugin.nodes().blockCount(node));
            }
            default -> ui(sender, "&e/lumber node <create|remove|list|info>");
        }
    }

    private void handleTimber(CommandSender sender, String[] args) {
        if (!sender.hasPermission("cdrvephilimlumberjack.timber")) {
            noPermission(sender);
            return;
        }
        if (args.length < 3 || !args[1].equalsIgnoreCase("give")) {
            ui(sender, "&e/lumber timber give <player> [amount]");
            return;
        }

        Player target = Bukkit.getPlayerExact(args[2]);
        if (target == null) {
            ui(sender, "&cPlayer tidak online.");
            return;
        }

        int amount = 1;
        if (args.length >= 4) {
            try {
                amount = Math.max(1, Math.min(2304, Integer.parseInt(args[3])));
            } catch (NumberFormatException ex) {
                ui(sender, "&cAmount tidak valid.");
                return;
            }
        }

        int remaining = amount;
        while (remaining > 0) {
            int stackAmount = Math.min(64, remaining);
            ItemStack stack = plugin.timber().create(stackAmount);
            target.getInventory().addItem(stack).values()
                    .forEach(leftover -> target.getWorld().dropItemNaturally(target.getLocation(), leftover));
            remaining -= stackAmount;
        }
        ui(sender, "&aMemberikan &f" + amount + " Vephilim Timber &ake &f" + target.getName() + "&a.");
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("cdrvephilimlumberjack.reload")) {
            noPermission(sender);
            return;
        }
        if (plugin.reloadPlugin()) ui(sender, "&aCdrVephilimLumberjack berhasil direload.");
        else ui(sender, "&cReload gagal. Periksa log server.");
    }

    private void handleStation(CommandSender sender, String[] args) {
        if (!sender.hasPermission("cdrvephilimlumberjack.admin")) { noPermission(sender); return; }
        if (args.length < 2) { ui(sender, "&e/lumber station <create|remove|list> [id]"); return; }
        try {
            switch (args[1].toLowerCase(Locale.ROOT)) {
                case "create" -> {
                    if (!(sender instanceof Player player) || args.length != 3) {
                        ui(sender, "&eLook at a Stonecutter or Fletching Table; /lumber station create <id>"); return;
                    }
                    Block block = player.getTargetBlockExact(6);
                    if (block == null || StationRegistry.stageFor(block.getType()) == null) {
                        ui(sender, "&cLook at a Stonecutter or Fletching Table."); return;
                    }
                    ui(sender, plugin.stations().create(args[2], block)
                            ? "&a" + StationRegistry.stageFor(block.getType()).name() + " station registered."
                            : "&cInvalid or duplicate station ID/position.");
                }
                case "remove" -> {
                    if (args.length != 3) { ui(sender, "&e/lumber station remove <id>"); return; }
                    ui(sender, plugin.stations().remove(args[2]) ? "&aStation removed." : "&cStation not found.");
                }
                case "list" -> ui(sender, "&6Stations: &f" + plugin.stations().all().stream()
                        .map(station -> station.id() + " [" + station.stage().name() + "]")
                        .collect(Collectors.joining(", ")));
                default -> ui(sender, "&e/lumber station <create|remove|list> [id]");
            }
        } catch (java.io.IOException ex) {
            plugin.getLogger().severe("Station save failed: " + ex.getMessage());
            ui(sender, "&cStation save failed.");
        }
    }

    private void handleTest(CommandSender sender, String[] args) {
        if (!sender.hasPermission("cdrvephilimlumberjack.admin")) { noPermission(sender); return; }
        if (!(sender instanceof Player player)) { ui(sender, "&cPlayer only."); return; }
        if (args.length != 2) { ui(sender, "&e/lumber test <chopping|cutting|crafting|cancel>"); return; }
        if (args[1].equalsIgnoreCase("cancel")) {
            plugin.timingPreview().stop(player, "CANCELLED");
            return;
        }
        try {
            plugin.timingPreview().start(player, TimingEngine.Stage.valueOf(args[1].toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            ui(sender, "&cUnknown timing stage.");
        }
    }

    private void handleStatus(CommandSender sender) {
        if (!sender.hasPermission("cdrvephilimlumberjack.status")) {
            noPermission(sender);
            return;
        }
        String economy = Bukkit.getPluginManager().isPluginEnabled("CdrVephilimEconomy") ? "DETECTED" : "NOT DETECTED";
        ui(sender, "&6Lumberjack &fv" + plugin.getPluginMeta().getVersion()
                + " &7| Nodes: &f" + plugin.nodes().size()
                + " &7| Hits: &f" + plugin.getConfig().getInt("timing.chopping.hits-required", plugin.getConfig().getInt("timing.defaults.hits-required", 3))
                + " &7| Cooldown: &f" + plugin.getConfig().getLong("settings.node-cooldown-seconds", 30L) + "s"
                + " &7| Sessions: &f" + plugin.sessions().size()
                + " &7| Stations: &f" + plugin.stations().size()
                + " &7| Timing: &f" + plugin.timingPreview().size()
                + " &7| Economy: &f" + economy);
    }

    private void help(CommandSender sender) {
        ui(sender, "&6/lumber &7| &fnode create/remove/list/info &7| &ftimber give &7| &fstation &7| &freload &7| &fstatus");
    }

    private void noPermission(CommandSender sender) {
        ui(sender, "&cKamu tidak memiliki permission untuk command ini.");
    }

    private void ui(CommandSender sender, String input) {
        String colored = color(input);
        if (sender instanceof Player player) {
            player.sendActionBar(LegacyComponentSerializer.legacySection().deserialize(colored));
            return;
        }
        sender.sendMessage(colored);
    }

    private String color(String input) {
        return ChatColor.translateAlternateColorCodes('&', input);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return filter(sender.hasPermission("cdrvephilimlumberjack.admin") ? List.of("node", "timber", "reload", "status", "test", "station") : List.of("node", "timber", "reload", "status"), args[0]);
        if (args[0].equalsIgnoreCase("station") && sender.hasPermission("cdrvephilimlumberjack.admin")) {
            if (args.length == 2) return filter(List.of("create", "remove", "list"), args[1]);
            if (args.length == 3 && args[1].equalsIgnoreCase("remove")) return filter(plugin.stations().ids(), args[2]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("test") && sender.hasPermission("cdrvephilimlumberjack.admin")) return filter(List.of("chopping", "cutting", "crafting", "cancel"), args[1]);
        if (args.length == 2 && args[0].equalsIgnoreCase("node")) {
            return filter(List.of("create", "remove", "list", "info"), args[1]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("timber")) return filter(List.of("give"), args[1]);
        if (args.length == 3 && args[0].equalsIgnoreCase("node")
                && (args[1].equalsIgnoreCase("remove") || args[1].equalsIgnoreCase("info"))) {
            return filter(plugin.nodes().all().stream().map(TreeNode::id).toList(), args[2]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("timber") && args[1].equalsIgnoreCase("give")) {
            return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), args[2]);
        }
        return List.of();
    }

    private List<String> filter(List<String> values, String input) {
        String needle = input.toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();
        for (String value : values) {
            if (value.toLowerCase(Locale.ROOT).startsWith(needle)) result.add(value);
        }
        return result;
    }
}
