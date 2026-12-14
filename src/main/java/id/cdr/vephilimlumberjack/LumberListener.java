package id.cdr.vephilimlumberjack;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Locale;

public final class LumberListener implements Listener {
    private final CdrVephilimLumberjack plugin;

    public LumberListener(CdrVephilimLumberjack plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onInteract(PlayerInteractEvent event) {
        if (plugin.timingPreview().blocksLegacy(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
            return;
        }
        Action interactAction = event.getAction();
        if (interactAction != Action.LEFT_CLICK_BLOCK && interactAction != Action.RIGHT_CLICK_BLOCK) return;
        Block block = event.getClickedBlock();
        if (block == null) return;
        StationRegistry.Station station = plugin.stations().get(block);
        if (station != null) {
            event.setCancelled(true);
            if (event.getHand() != EquipmentSlot.HAND || interactAction != Action.RIGHT_CLICK_BLOCK) return;
            Player worker = event.getPlayer();
            if (!ProductionEligibility.allows(worker.getGameMode())) { action(worker, plugin.color("&cProduction requires Survival or Adventure.")); return; }
            StationJob job = new StationJob(plugin, station, block.getLocation());
            String reason = job.ready(worker);
            if (reason != null) { action(worker, plugin.color("&c" + reason)); return; }
            plugin.timingPreview().startStation(worker, job);
            return;
        }
        if (event.getHand() != null && event.getHand() != EquipmentSlot.HAND) return;

        TreeNode node = plugin.nodes().getByBlock(block);
        if (node == null) return;

        // Registered tree interactions are owned by the lumber system. This also
        // prevents right-clicking with an axe from stripping the real server log.
        event.setCancelled(true);

        Player player = event.getPlayer();
        if (!ProductionEligibility.allows(player.getGameMode())) { action(player, plugin.color("&cProduction requires Survival or Adventure.")); return; }

        if (!Tag.LOGS.isTagged(block.getType())) {
            action(player, plugin.message("messages.hit-leaves", "&eTebang bagian batang pohon."));
            return;
        }

        double maxDistance = Math.max(0.0D, plugin.getConfig().getDouble("chop-range.max-distance", 3.5D));
        if (plugin.getConfig().getBoolean("chop-range.enabled", true)
                && maxDistance > 0.0D
                && !isNearTree(player, node, maxDistance)) {
            action(player, plugin.message("messages.too-far", "&cTerlalu jauh dari pohon. &7Maks. &f{distance} blok")
                    .replace("{distance}", formatDistance(maxDistance)));
            return;
        }

        long remaining = plugin.cooldowns().remainingMillis(player.getUniqueId(), node.id());
        if (remaining > 0L) {
            long seconds = Math.max(1L, (remaining + 999L) / 1000L);
            action(player, plugin.message("messages.cooldown", "&7Pohon ini sedang tumbuh kembali. &f{seconds}s")
                    .replace("{seconds}", String.valueOf(seconds)));
            return;
        }

        // Safety net: if an older scheduled restore was missed, make the original
        // tree visible again as soon as the node is actually available.
        plugin.visuals().restoreIfReady(player, node);

        Material requiredTool = plugin.requiredTool();
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType() != requiredTool) {
            action(player, plugin.message("messages.wrong-tool", "&cGunakan Diamond Axe untuk menebang pohon ini."));
            return;
        }

        plugin.timingPreview().startChopping(player, new ChoppingJob(plugin, player, node, block));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onBreak(BlockBreakEvent event) {
        if (plugin.nodes().getByBlock(event.getBlock()) != null || plugin.stations().get(event.getBlock()) != null) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onPlace(org.bukkit.event.block.BlockPlaceEvent event) {
        if (plugin.timber().isProduction(event.getItemInHand())) event.setCancelled(true);
    }

    @EventHandler
    public void onPrepareCraft(org.bukkit.event.inventory.PrepareItemCraftEvent event) {
        for (ItemStack item : event.getInventory().getMatrix()) {
            if (plugin.timber().isProduction(item)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.visuals().reapplyActiveCooldowns(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.sessions().cancel(event.getPlayer().getUniqueId());
        plugin.visuals().forget(event.getPlayer().getUniqueId());
    }

    private boolean isNearTree(Player player, TreeNode node, double maxDistance) {
        Location location = player.getLocation();
        double maxDistanceSquared = maxDistance * maxDistance;

        for (Block treeBlock : plugin.nodes().blocks(node)) {
            if (!Tag.LOGS.isTagged(treeBlock.getType())) continue;
            if (!treeBlock.getWorld().equals(location.getWorld())) continue;
            if (distanceSquaredToBlock(location, treeBlock) <= maxDistanceSquared) return true;
        }

        Block root = node.block();
        return root != null
                && root.getWorld().equals(location.getWorld())
                && distanceSquaredToBlock(location, root) <= maxDistanceSquared;
    }

    private double distanceSquaredToBlock(Location location, Block block) {
        double dx = axisDistance(location.getX(), block.getX(), block.getX() + 1.0D);
        double dy = axisDistance(location.getY(), block.getY(), block.getY() + 1.0D);
        double dz = axisDistance(location.getZ(), block.getZ(), block.getZ() + 1.0D);
        return (dx * dx) + (dy * dy) + (dz * dz);
    }

    private double axisDistance(double value, double min, double max) {
        if (value < min) return min - value;
        if (value > max) return value - max;
        return 0.0D;
    }

    private String formatDistance(double distance) {
        return String.format(Locale.US, "%.1f", distance);
    }

    private void action(Player player, String legacyColoredText) {
        player.sendActionBar(LegacyComponentSerializer.legacySection().deserialize(legacyColoredText));
    }

}
