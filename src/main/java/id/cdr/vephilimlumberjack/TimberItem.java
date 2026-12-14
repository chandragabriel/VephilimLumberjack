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

    public TimberItem(CdrVephilimLumberjack plugin) {
        this.plugin = plugin;
        this.resourceKey = new NamespacedKey(plugin, "vephilim_resource");
        this.itemIdKey = new NamespacedKey(plugin, "item_id");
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
        ItemStack item = new ItemStack(Material.OAK_LOG, Math.max(1, Math.min(64, amount)));
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color(plugin.getConfig().getString("chopping.item-name", "&6Pile of Logs")));
        meta.setLore(List.of(color("&7Raw lumber for the Cutting Station.")));
        meta.getPersistentDataContainer().set(resourceKey, PersistentDataType.STRING, "lumber");
        meta.getPersistentDataContainer().set(itemIdKey, PersistentDataType.STRING, "pile_of_logs");
        item.setItemMeta(meta);
        return item;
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
    public boolean isBox(ItemStack item) { return hasId(item, "wooden_box"); }
    private ItemStack production(Material material, String id, String path, String fallback, int amount) {
        ItemStack item = new ItemStack(material, Math.max(1, amount));
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color(plugin.getConfig().getString(path, fallback)));
        meta.setLore(List.of(color("&7Vephilim production material.")));
        meta.getPersistentDataContainer().set(resourceKey, PersistentDataType.STRING, "lumber");
        meta.getPersistentDataContainer().set(itemIdKey, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }
    public boolean isPlanks(ItemStack item) { return hasId(item, "wood_planks"); }
    public boolean isBark(ItemStack item) { return hasId(item, "wood_bark"); }
    public boolean isProduction(ItemStack item) { return isPile(item) || isPlanks(item) || isBark(item) || isBox(item); }
    private boolean hasId(ItemStack item, String id) {
        return item != null && item.hasItemMeta() && id.equals(item.getItemMeta().getPersistentDataContainer().get(itemIdKey, PersistentDataType.STRING));
    }

    public boolean isPile(ItemStack item) {
        return item != null && item.hasItemMeta() && "pile_of_logs".equals(
                item.getItemMeta().getPersistentDataContainer().get(itemIdKey, PersistentDataType.STRING));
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
