package id.cdr.vephilimlumberjack;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.Axis;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Orientable;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class VisualManager {
    private final CdrVephilimLumberjack plugin;
    private final Map<UUID, Map<String, List<Location>>> hiddenViews = new HashMap<>();

    public VisualManager(CdrVephilimLumberjack plugin) {
        this.plugin = plugin;
    }

    public void hideFor(Player player, TreeNode node) {
        if (!plugin.getConfig().getBoolean("visual.enabled", true)) return;

        if (!player.getWorld().getName().equals(node.worldName())) return;
        List<Block> visualBlocks = plugin.nodes().blocks(node);
        Block root = node.block();
        if (visualBlocks.isEmpty() && root != null) visualBlocks = List.of(root);
        if (visualBlocks.isEmpty()) return;

        Material deadLeaf = resolveDeadLeafMaterial();
        BlockData deadLeafData = deadLeaf.createBlockData();

        List<Location> changed = new ArrayList<>();
        for (Block block : visualBlocks) {
            if (!block.getWorld().isChunkLoaded(block.getX() >> 4,block.getZ() >> 4)) continue;
            changed.add(block.getLocation());

            if (Tag.LOGS.isTagged(block.getType())) {
                player.sendBlockChange(block.getLocation(), harvestedLogData(block));
                continue;
            }

            if (Tag.LEAVES.isTagged(block.getType())) {
                player.sendBlockChange(block.getLocation(), deadLeafData);
                continue;
            }

            // Keep any unexpected captured block visually identical to the real world.
            // Never fake AIR here because server-side collision still exists.
            player.sendBlockChange(block.getLocation(), block.getBlockData());
        }

        if(changed.isEmpty())return;
        hiddenViews.computeIfAbsent(player.getUniqueId(), ignored -> new HashMap<>())
                .put(node.id(), changed);
    }

    public void restoreFor(Player player, String nodeId) {
        Map<String, List<Location>> playerViews = hiddenViews.get(player.getUniqueId());
        if (playerViews == null) return;
        List<Location> changed = playerViews.remove(nodeId);
        if (changed == null) return;

        for (Location location : changed) {
            if (location.getWorld() == null) continue;
            if (!player.getWorld().equals(location.getWorld()) || !location.getWorld().isChunkLoaded(location.getBlockX() >> 4, location.getBlockZ() >> 4)) continue;
            player.sendBlockChange(location, location.getBlock().getBlockData());
        }
        if (playerViews.isEmpty()) hiddenViews.remove(player.getUniqueId());
    }

    public void restoreIfReady(Player player, TreeNode node) {
        if (plugin.cooldowns().remainingMillis(player.getUniqueId(), node.id()) <= 0L) {
            restoreFor(player, node.id());
        }
    }

    public void restoreAll(Player player) {
        Map<String, List<Location>> playerViews = hiddenViews.remove(player.getUniqueId());
        if (playerViews == null) return;
        for (List<Location> locations : playerViews.values()) {
            for (Location location : locations) {
                if (location.getWorld() != null && player.getWorld().equals(location.getWorld())
                        && location.getWorld().isChunkLoaded(location.getBlockX() >> 4, location.getBlockZ() >> 4)) {
                    player.sendBlockChange(location, location.getBlock().getBlockData());
                }
            }
        }
    }

    /** One plugin-wide ticker restores expired views; no task per harvest. */
    public void tick() {
        for (UUID uuid : new ArrayList<>(hiddenViews.keySet())) {
            Player player = Bukkit.getPlayer(uuid);
            if (player == null || !player.isOnline()) {
                forget(uuid);
                continue;
            }
            Map<String, List<Location>> views = hiddenViews.get(uuid);
            if (views == null) continue;
            for (String nodeId : new ArrayList<>(views.keySet())) {
                if (plugin.nodes().get(nodeId) == null || plugin.cooldowns().remainingMillis(uuid, nodeId) <= 0L) {
                    restoreFor(player, nodeId);
                }
            }
        }
    }

    public void forget(UUID uuid) { hiddenViews.remove(uuid); }

    public void reapplyActiveCooldowns(Player player) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            for (String nodeId : plugin.cooldowns().activeNodes(player.getUniqueId())) {
                TreeNode node = plugin.nodes().get(nodeId);
                if (node == null) continue;
                long remaining = plugin.cooldowns().remainingMillis(player.getUniqueId(), nodeId);
                if (remaining <= 0L) {
                    restoreFor(player, nodeId);
                    continue;
                }
                hideFor(player, node);
            }
        }, 10L);
    }

    private BlockData harvestedLogData(Block block) {
        Material original = block.getType();
        Material stripped = strippedVariant(original);
        if (stripped == null || !stripped.isBlock() || !stripped.isSolid()) {
            stripped = resolveFallbackLogMaterial();
        }

        BlockData replacement = stripped.createBlockData();
        BlockData originalData = block.getBlockData();

        if (originalData instanceof Orientable originalOrientable
                && replacement instanceof Orientable replacementOrientable) {
            Axis axis = originalOrientable.getAxis();
            if (replacementOrientable.getAxes().contains(axis)) {
                replacementOrientable.setAxis(axis);
            }
        }
        return replacement;
    }

    private Material strippedVariant(Material original) {
        String name = original.name();
        if (name.startsWith("STRIPPED_")) return original;

        String strippedName = null;
        if (name.endsWith("_LOG")) {
            strippedName = "STRIPPED_" + name;
        } else if (name.endsWith("_WOOD")) {
            strippedName = "STRIPPED_" + name;
        } else if (name.endsWith("_STEM")) {
            strippedName = "STRIPPED_" + name;
        } else if (name.endsWith("_HYPHAE")) {
            strippedName = "STRIPPED_" + name;
        } else if (name.equals("BAMBOO_BLOCK")) {
            strippedName = "STRIPPED_BAMBOO_BLOCK";
        }

        return strippedName == null ? null : Material.matchMaterial(strippedName);
    }

    private Material resolveFallbackLogMaterial() {
        Material material = Material.matchMaterial(plugin.getConfig().getString(
                "visual.harvested-fallback-log-material", "STRIPPED_OAK_LOG"));
        if (material == null || !material.isBlock() || !material.isSolid()) {
            return Material.STRIPPED_OAK_LOG;
        }
        return material;
    }

    private Material resolveDeadLeafMaterial() {
        Material material = Material.matchMaterial(plugin.getConfig().getString(
                "visual.harvested-leaf-material", "BROWN_STAINED_GLASS"));
        if (material == null || !material.isBlock() || !material.isSolid()) {
            return Material.BROWN_STAINED_GLASS;
        }
        return material;
    }

    private void clearView(UUID uuid, String nodeId) {
        Map<String, List<Location>> views = hiddenViews.get(uuid);
        if (views == null) return;
        views.remove(nodeId);
        if (views.isEmpty()) hiddenViews.remove(uuid);
    }
}
