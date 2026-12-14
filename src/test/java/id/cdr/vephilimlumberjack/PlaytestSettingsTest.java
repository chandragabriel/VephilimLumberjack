package id.cdr.vephilimlumberjack;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import java.util.Map;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
class PlaytestSettingsTest {
 @Test void resetsOldProfileOnce(){
  var y=new YamlConfiguration();y.set("chopping.processing-seconds",10);y.set("timing.chopping.traverse-min-ticks",24);
  PlaytestSettings.apply(y);
  assertEquals(5,y.getInt("chopping.processing-seconds"));assertEquals(6,y.getInt("cutting.processing-seconds"));assertEquals(7,y.getInt("crafting.processing-seconds"));
  assertEquals(50,y.getInt("timing.defaults.traverse-min-ticks"));assertEquals(70,y.getInt("timing.defaults.traverse-max-ticks"));
  assertFalse(y.contains("timing.chopping.traverse-min-ticks"));assertFalse(y.getBoolean("visual.enabled"));assertEquals(0,y.getInt("chopping.durability-cost"));assertEquals("custom",y.getString("hud.mode"));
  y.set("chopping.processing-seconds",9);PlaytestSettings.apply(y);assertEquals(9,y.getInt("chopping.processing-seconds"));
 }
 @Test void pricesAndUnrelatedConfigPreserved(){
  var y=new YamlConfiguration();y.set("npc-sell.npcs.12.prices.wooden_box",100);y.set("other",true);PlaytestSettings.apply(y);
  assertEquals(100,y.getInt("npc-sell.npcs.12.prices.wooden_box"));assertTrue(y.getBoolean("other"));
 }
 @Test void onlyBarkAndBoxesAllowed(){
  assertTrue(PlaytestSettings.sellable("wood_bark"));assertTrue(PlaytestSettings.sellable("wooden_box"));
  assertFalse(PlaytestSettings.sellable("pile_of_logs"));assertFalse(PlaytestSettings.sellable("wood_planks"));assertFalse(PlaytestSettings.sellable("vephilim_timber"));assertFalse(PlaytestSettings.sellable(null));
 }
 @Test void legacyAndIntermediatePricesNeverReachLiveQuote(){
  var raw=new ForemanPrices(false,Map.of("vephilim_timber",BigDecimal.TEN,"pile_of_logs",BigDecimal.ONE,"wood_planks",BigDecimal.ONE,"wooden_box",BigDecimal.TEN,"wood_bark",BigDecimal.ONE));
  var filtered=PlaytestSettings.salePrices(raw);assertTrue(filtered.menu());assertEquals(Map.of("wooden_box",BigDecimal.TEN,"wood_bark",BigDecimal.ONE),filtered.prices());
 }
 @Test void missingNpcRemainsDisabled(){assertNull(PlaytestSettings.salePrices(null));}
}
