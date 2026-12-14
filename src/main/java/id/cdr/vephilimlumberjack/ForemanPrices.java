package id.cdr.vephilimlumberjack;

import org.bukkit.configuration.ConfigurationSection;
import java.math.BigDecimal;
import java.util.*;

/** Preserves numeric and price-per-timber legacy NPC rows; new prices are opt-in. */
record ForemanPrices(boolean menu, Map<String,BigDecimal> prices) {
    static ForemanPrices read(ConfigurationSection root, int npcId) {
        if (root == null) return null;
        String key = String.valueOf(npcId);
        if (!root.contains(key)) return null;
        Object raw = root.get(key);
        Map<String,BigDecimal> prices = new LinkedHashMap<>();
        if (raw instanceof Number) {
            put(prices,SalePlan.LEGACY,raw);
            return new ForemanPrices(false,Map.copyOf(prices));
        }
        ConfigurationSection section = root.getConfigurationSection(key);
        if (section == null) return new ForemanPrices(false,Map.of());
        if (!section.getBoolean("enabled",true)) return null;
        put(prices,SalePlan.LEGACY,section.get("price-per-timber"));
        ConfigurationSection products = section.getConfigurationSection("prices");
        if (products != null) for (String id : SalePlan.PRODUCTS) {
            if (products.contains(id)) {
                prices.remove(id);
                put(prices,id,products.get(id));
            }
        }
        return new ForemanPrices(section.contains("prices"),Map.copyOf(prices));
    }
    private static void put(Map<String,BigDecimal> prices,String id,Object raw) {
        BigDecimal price=SalePlan.price(raw);
        if(price!=null) prices.put(id,price);
    }
}
