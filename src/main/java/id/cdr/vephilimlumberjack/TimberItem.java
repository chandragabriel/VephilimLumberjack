package id.cdr.vephilimlumberjack;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public final class TimberItem {
    private final CdrVephilimLumberjack plugin;
    private final NamespacedKey resourceKey;
    private final NamespacedKey itemIdKey;
    private final ItemsAdderBridge itemsAdder;

    public TimberItem(CdrVephilimLumberjack plugin) {
        this.plugin = plugin;
        this.resourceKey = new NamespacedKey(plugin, "vephilim_resource");
        this.itemIdKey = new NamespacedKey(plugin, "item_id");
        this.itemsAdder = new ItemsAdderBridge(plugin);
    }

    public ItemStack create(int amount) {
        FileConfiguration config = plugin.getConfig();
        Material material = Material.matchMaterial(config.getString("resource.material", "OAK_LOG"));
        if (material == null || material.isAir()) material = Material.OAK_LOG;

        ItemStack item = new ItemStack(material, Math.max(1, amount));
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color(config.getString("resource.name", "&6Vephilim Timber")));

        List<String> lore = new ArrayList<>();
        for (String line : config.getStringList("resource.lore")) lore.add(color(line));
        meta.setLore(lore);

        meta.getPersistentDataContainer().set(resourceKey, PersistentDataType.STRING, "lumber");
        meta.getPersistentDataContainer().set(itemIdKey, PersistentDataType.STRING, "vephilim_timber");
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createPile(int amount) {
        return production(Material.OAK_LOG, "pile_of_logs", "chopping.item-name", "&6Pile of Logs", amount);
    }
    public ItemStack createPlanks(int amount) {
        return production(Material.OAK_PLANKS, "wood_planks", "cutting.planks-name", "&6Wood Planks", amount);
    }
    public ItemStack createBark(int amount) {
        return production(Material.STICK, "wood_bark", "cutting.bark-name", "&6Wood Bark", amount);
    }
    public ItemStack createBox(int amount) {
        return production(Material.CHEST, "wooden_box", "crafting.box-name", "&6Wooden Box", amount);
    }
    private ItemStack production(Material fallback, String id, String path, String name, int amount) {
        int count = Math.max(1, Math.min(64, amount));
        ItemStack item = itemsAdder.create(id, count);
        boolean nativeFallback = item == null;
        if (nativeFallback) item = new ItemStack(fallback, count);
        ItemMeta meta = item.getItemMeta();
        if (nativeFallback) {
            meta.setDisplayName(color(plugin.getConfig().getString(path, name)));
            meta.setLore(List.of(color("&7Vephilim production material.")));
        }
        meta.getPersistentDataContainer().set(resourceKey, PersistentDataType.STRING, "lumber");
        meta.getPersistentDataContainer().set(itemIdKey, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }
    private String productionId(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        String id = item.getItemMeta().getPersistentDataContainer().get(itemIdKey, PersistentDataType.STRING);
        if (ItemsAdderBridge.isProductionId(id)) return id;
        return itemsAdder.identify(item);
    }
    public boolean isPile(ItemStack item) { return "pile_of_logs".equals(productionId(item)); }
    public boolean isPlanks(ItemStack item) { return "wood_planks".equals(productionId(item)); }
    public boolean isBark(ItemStack item) { return "wood_bark".equals(productionId(item)); }
    public boolean isBox(ItemStack item) { return "wooden_box".equals(productionId(item)); }
    public boolean isProduction(ItemStack item) { return productionId(item) != null; }

    String saleId(ItemStack item) {
        if (isTimber(item)) return SalePlan.LEGACY;
        return productionId(item);
    }
    public boolean isTimber(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        String id = item.getItemMeta().getPersistentDataContainer().get(itemIdKey, PersistentDataType.STRING);
        return "vephilim_timber".equals(id);
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
    }
}
