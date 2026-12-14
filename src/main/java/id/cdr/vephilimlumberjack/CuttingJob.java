package id.cdr.vephilimlumberjack;

import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.Particle;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.Arrays;
import java.util.List;

final class CuttingJob implements ProductionJob {
    private final CdrVephilimLumberjack plugin;
    private final StationRegistry.Station station;
    private final Location target;
    private final int required, planks, bark, duration;
    private static final InventoryPlan.StackOps<ItemStack> OPS = new InventoryPlan.StackOps<>() {
        public int amount(ItemStack stack) { return stack.getAmount(); }
        public int limit(ItemStack stack) { return stack.getMaxStackSize(); }
        public boolean similar(ItemStack a, ItemStack b) { return a.isSimilar(b); }
        public ItemStack withAmount(ItemStack stack, int amount) {
            ItemStack copy = stack.clone(); copy.setAmount(amount); return copy;
        }
    };
    CuttingJob(CdrVephilimLumberjack plugin, StationRegistry.Station station, Location target) {
        this.plugin = plugin; this.station = station; this.target = target;
        required = setting("input-logs", 16, 1, 2304);
        planks = setting("output-planks", 48, 1, 2304);
        bark = setting("output-bark", 3, 1, 2304);
        duration = setting("processing-seconds", 8, 1, 120) * 20;
    }
    private int setting(String key, int fallback, int min, int max) {
        return Math.max(min, Math.min(max, plugin.getConfig().getInt("cutting." + key, fallback)));
    }
    public int durationTicks() { return duration; }
    public String processingLabel() { return "Cutting the logs... "; }
    public String completionMessage() { return "CUTTING COMPLETE! +" + planks + " Wood Planks +" + bark + " Wood Bark"; }
    public String invalid(Player player) {
        if (plugin.stations().get(station.id()) != station) return "STATION CHANGED";
        if (!player.getWorld().equals(target.getWorld())
                || !player.getWorld().isChunkLoaded(target.getBlockX() >> 4, target.getBlockZ() >> 4)
                || player.getLocation().distanceSquared(target.clone().add(.5,.5,.5)) > 16.0) return "OUT OF RANGE";
        if (target.getBlock().getType() != station.material()) return "STATION CHANGED";
        return null;
    }
    private InventoryPlan.Result<ItemStack> plan(Player player) {
        ItemStack[] slots = player.getInventory().getStorageContents();
        for (int i=0; i<slots.length; i++) if (slots[i]!=null && slots[i].getType().isAir()) slots[i]=null;
        java.util.ArrayList<ItemStack> outputs = new java.util.ArrayList<>();
        for (int left = planks; left > 0; left -= 64) outputs.add(plugin.timber().createPlanks(Math.min(64, left)));
        for (int left = bark; left > 0; left -= 64) outputs.add(plugin.timber().createBark(Math.min(64, left)));
        return InventoryPlan.plan(Arrays.asList(slots), plugin.timber()::isPile, required, outputs, OPS);
    }
    private String failure(InventoryPlan.Result<ItemStack> plan) {
        return plan.failure() == InventoryPlan.Failure.MISSING_INPUT ? "NEED " + required + " Pile of Logs" : "INVENTORY FULL";
    }
    String ready(Player player) {
        String invalid = invalid(player);
        if (invalid != null) return invalid;
        var plan = plan(player);
        return plan.success() ? null : failure(plan);
    }
    public void effect(Player player) {
        player.playSound(target, Sound.BLOCK_WOOD_HIT, .7f, 1.4f);
        player.spawnParticle(Particle.BLOCK, target.clone().add(.5,1,.5), 8, .2,.2,.2,.02, Material.OAK_PLANKS.createBlockData());
        player.swingMainHand();
    }
    public String complete(Player player) {
        String invalid = invalid(player);
        if (invalid != null) return invalid;
        var result = plan(player);
        if (!result.success()) return failure(result);
        // All changes applied in one main-thread storage replacement, after both outputs fit.
        player.getInventory().setStorageContents(result.slots().toArray(ItemStack[]::new));
        player.playSound(target, Sound.BLOCK_WOOD_BREAK, .9f, 1.1f);
        return null;
    }
}
