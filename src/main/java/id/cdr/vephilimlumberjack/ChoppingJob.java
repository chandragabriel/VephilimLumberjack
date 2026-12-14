package id.cdr.vephilimlumberjack;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;

/** A single registered tree harvest. Nothing is consumed before completion. */
final class ChoppingJob implements ProductionJob {
    private final CdrVephilimLumberjack plugin;
    private final TreeNode node;
    private final Location target;
    private final int slot, reward, durability, seconds;
    private final long cooldown;
    private final ItemStack tool;
    ChoppingJob(CdrVephilimLumberjack plugin, Player player, TreeNode node, Block block) {
        this.plugin = plugin;
        this.node = node;
        this.target = block.getLocation();
        this.slot = player.getInventory().getHeldItemSlot();
        this.tool = player.getInventory().getItemInMainHand().clone();
        this.reward = Math.max(1, Math.min(64, plugin.getConfig().getInt("chopping.reward-amount", 16)));
        this.durability = Math.max(0, Math.min(1000, plugin.getConfig().getInt("chopping.durability-cost", 3)));
        this.seconds = Math.max(1, Math.min(120, plugin.getConfig().getInt("chopping.processing-seconds", 10)));
        this.cooldown = Math.max(1L, Math.min(86400L, plugin.getConfig().getLong("settings.node-cooldown-seconds", 30L))) * 1000L;
    }
    public int durationTicks() { return seconds * 20; }
    public String invalid(Player player) {
        if (plugin.nodes().get(node.id()) != node) return "NODE CHANGED";
        if (!player.getWorld().equals(target.getWorld())
                || !player.getWorld().isChunkLoaded(target.getBlockX() >> 4, target.getBlockZ() >> 4)) return "OUT OF RANGE";
        Block block = target.getBlock();
        if (!Tag.LOGS.isTagged(block.getType()) || plugin.nodes().getByBlock(block) != node) return "NODE CHANGED";
        if (plugin.cooldowns().isCooling(player.getUniqueId(), node.id())) return "COOLDOWN";
        if (player.getInventory().getHeldItemSlot() != slot || !tool.equals(player.getInventory().getItemInMainHand())
                || tool.getType() != plugin.requiredTool()) return "TOOL CHANGED";
        return null;
    }
    public void effect(Player player) {
        Block block = target.getBlock();
        player.playSound(target, Sound.BLOCK_WOOD_HIT, 0.65f, 0.9f);
        player.spawnParticle(Particle.BLOCK, target.clone().add(0.5, 0.5, 0.5),
                8, 0.25, 0.25, 0.25, 0.05, block.getBlockData());
        player.swingMainHand();
    }
    public String complete(Player player) {
        String reason = invalid(player);
        if (reason != null) return reason;
        PlayerInventory inv = player.getInventory();
        ItemStack output = plugin.timber().createPile(reward);
        if (!fits(inv.getStorageContents(), output)) return "INVENTORY FULL";
        if (!plugin.cooldowns().start(player.getUniqueId(), node.id(), cooldown)) return "SAVE FAILED";
        // Main-thread execution: inventory was checked immediately before this single delivery.
        var leftover = inv.addItem(output);
        if (!leftover.isEmpty()) {
            // Defensive fallback for unexpected inventory implementations, no second reward.
            leftover.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
        }
        if (durability > 0 && tool.getItemMeta() instanceof Damageable meta && !meta.isUnbreakable()) {
            ItemStack damaged = tool.clone();
            if ((long) meta.getDamage() + durability >= tool.getType().getMaxDurability()) {
                inv.setItemInMainHand(new ItemStack(Material.AIR));
                player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 1f);
            } else {
                meta.setDamage(meta.getDamage() + durability);
                damaged.setItemMeta(meta);
                inv.setItemInMainHand(damaged);
            }
        }
        plugin.visuals().hideFor(player, node);
        player.playSound(target, Sound.BLOCK_WOOD_BREAK, 1f, 0.9f);
        return null;
    }
    int reward() { return reward; }
    public String processingLabel() { return "Chopping the tree... "; }
    public String completionMessage() { return "CHOPPING COMPLETE! +" + reward + " Pile of Logs"; }
    static boolean fits(ItemStack[] storage, ItemStack output) {
        int remaining = output.getAmount();
        for (ItemStack item : storage) {
            if (item == null || item.getType().isAir()) remaining -= output.getMaxStackSize();
            else if (item.isSimilar(output)) remaining -= Math.max(0, item.getMaxStackSize() - item.getAmount());
            if (remaining <= 0) return true;
        }
        return false;
    }
}
