package id.cdr.vephilimlumberjack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.bukkit.configuration.file.YamlConfiguration;
import java.nio.file.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class AdminConfigTest {
    @TempDir Path dir;
    @Test void numericBoundsAndOverflow(){
        assertEquals(120,AdminConfig.adjust(119,1,120,10));
        assertEquals(1,AdminConfig.adjust(2,1,120,-10));
        assertEquals(120,AdminConfig.adjust(Integer.MAX_VALUE,1,120,10));
    }
    @Test void priceNeverNegative(){
        assertEquals(BigDecimal.ZERO,AdminConfig.adjustPrice(BigDecimal.ZERO,false,true));
        assertEquals(new BigDecimal("0.10"),AdminConfig.adjustPrice(BigDecimal.ZERO,true,false));
    }
    @Test void priceCap(){
        assertEquals(SalePlan.MAX_TOTAL,AdminConfig.adjustPrice(SalePlan.MAX_TOTAL,true,true));
    }
    @Test void pageBounds(){
        assertEquals(0,AdminConfig.clampPage(99,0,36));assertEquals(0,AdminConfig.lastPage(36,36));
        assertEquals(1,AdminConfig.clampPage(3,37,36));assertEquals(0,AdminConfig.clampPage(-2,100,36));
    }
    @Test void uniqueId(){
        assertEquals("tree_3",AdminConfig.nextId("tree",s->s.equals("tree_1")||s.equals("tree_2")));
    }
    @Test void legacyNumericNpcMigratesWithoutChangingPrice(){
        var y=new YamlConfiguration();y.set("npc-sell.npcs.12",250);
        AdminConfig.enableForeman(y,12);
        var p=ForemanPrices.read(y.getConfigurationSection("npc-sell.npcs"),12);
        assertTrue(p.menu());assertEquals(new BigDecimal("250"),p.prices().get(SalePlan.LEGACY));
    }
    @Test void newNpcHasNoActivePrices(){
        var y=new YamlConfiguration();AdminConfig.enableForeman(y,12);
        assertTrue(ForemanPrices.read(y.getConfigurationSection("npc-sell.npcs"),12).prices().isEmpty());
    }
    @Test void preservesExistingPriceAndUnknownKeys(){
        var y=new YamlConfiguration();y.set("npc-sell.npcs.12.prices.wooden_box",40);y.set("npc-sell.npcs.12.note","keep");
        AdminConfig.enableForeman(y,12);
        assertEquals(40,y.getInt("npc-sell.npcs.12.prices.wooden_box"));assertEquals("keep",y.getString("npc-sell.npcs.12.note"));
    }
    @Test void editsOnlyRequestedPath()throws Exception{
        Path p=dir.resolve("config.yml");Files.writeString(p,"schema-version: 1\nother: keep\n");
        AdminConfig.edit(p,y->y.set("crafting.input-planks",32));
        var y=YamlConfiguration.loadConfiguration(p.toFile());assertEquals("keep",y.getString("other"));assertEquals(32,y.getInt("crafting.input-planks"));
    }
    @Test void invalidYamlNotOverwritten()throws Exception{
        Path p=dir.resolve("config.yml");String old="broken: [\n";Files.writeString(p,old);
        assertThrows(org.bukkit.configuration.InvalidConfigurationException.class,()->AdminConfig.edit(p,y->y.set("x",1)));
        assertEquals(old,Files.readString(p));
    }
    @Test void failedEditDoesNotReplaceFile()throws Exception{
        Path p=dir.resolve("config.yml");String old="other: keep\n";Files.writeString(p,old);
        assertThrows(IllegalArgumentException.class,()->AdminConfig.edit(p,y->{y.set("other","changed");throw new IllegalArgumentException();}));
        assertEquals(old,Files.readString(p));
    }
}
