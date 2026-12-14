package id.cdr.vephilimlumberjack;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import java.lang.reflect.Method;

/** Optional ItemsAdder API adapter, with no hard dependency on its classes at startup. */
final class ItemsAdderBridge {
    static final String NAMESPACE = "vephilim_lumberjack:";
    private final CdrVephilimLumberjack plugin;
    private Plugin bound;
    private Method getInstance, getItemStack, byItemStack, getNamespacedID;
    private boolean warned;
    ItemsAdderBridge(CdrVephilimLumberjack plugin) { this.plugin = plugin; }
    private boolean bind() throws ReflectiveOperationException {
        Plugin ia = plugin.getServer().getPluginManager().getPlugin("ItemsAdder");
        if (ia == null || !ia.isEnabled()) return false;
        if (bound == ia && getInstance != null) return true;
        Class<?> type = Class.forName("dev.lone.itemsadder.api.CustomStack", true, ia.getClass().getClassLoader());
        Method create = type.getMethod("getInstance", String.class);
        Method stack = type.getMethod("getItemStack");
        Method read = type.getMethod("byItemStack", ItemStack.class);
        Method id = type.getMethod("getNamespacedID");
        getInstance = create; getItemStack = stack; byItemStack = read; getNamespacedID = id; bound = ia;
        return true;
    }
    ItemStack create(String id, int amount) {
        if (!plugin.getConfig().getBoolean("itemsadder.enabled", true)) return null;
        try {
            if (!bind()) return null;
            Object custom = getInstance.invoke(null, NAMESPACE + id);
            if (custom == null) return null;
            Object result = getItemStack.invoke(custom);
            if (!(result instanceof ItemStack item) || item.getType() != Material.PAPER) return null;
            ItemStack copy = item.clone();
            copy.setAmount(Math.max(1, Math.min(64, amount)));
            return copy;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ex) {
            warn(ex); return null;
        }
    }
    String identify(ItemStack item) {
        // All four production items use PAPER. Legacy fallback is identified by PDC.
        if (item == null || item.getType() != Material.PAPER || !item.hasItemMeta()) return null;
        try {
            if (!bind()) return null;
            Object custom = byItemStack.invoke(null, item);
            if (custom == null) return null;
            Object value = getNamespacedID.invoke(custom);
            return value instanceof String s ? localId(s) : null;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ex) {
            warn(ex); return null;
        }
    }
    static String localId(String full) {
        if (full == null || !full.startsWith(NAMESPACE)) return null;
        String id = full.substring(NAMESPACE.length());
        return isProductionId(id) ? id : null;
    }
    static boolean isProductionId(String id) {
        return "pile_of_logs".equals(id) || "wood_planks".equals(id)
                || "wood_bark".equals(id) || "wooden_box".equals(id);
    }
    private void warn(Throwable ex) {
        if (!warned) {
            warned = true;
            plugin.getLogger().warning("ItemsAdder API unavailable; using tagged fallback items: " + ex.getClass().getSimpleName());
        }
    }
}
