package id.cdr.vephilimlumberjack;
import org.junit.jupiter.api.Test;
import org.bukkit.configuration.file.YamlConfiguration;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class SalePlanTest {
    record Stack(String id,int count){}
    private final Map<String,BigDecimal> prices=Map.of("pile_of_logs",new BigDecimal("2.50"),"wood_planks",new BigDecimal("1.00"),"wooden_box",new BigDecimal("40"));
    SalePlan.Quote quote(String selection,Stack... stacks){
        return SalePlan.quote(Arrays.asList(stacks),Stack::id,Stack::count,prices,selection,2);
    }
    @Test void individualProductOnly(){
        var q=quote("wooden_box",new Stack("pile_of_logs",16),new Stack("wooden_box",2));
        assertEquals(List.of(1),q.slots());assertEquals(new BigDecimal("80.00"),q.total());
    }
    @Test void allConfiguredProducts(){
        var q=quote("all",new Stack("pile_of_logs",16),null,new Stack("wood_planks",48),new Stack("wooden_box",2));
        assertEquals(SalePlan.State.READY,q.state());assertEquals(66,q.amount());assertEquals(new BigDecimal("168.00"),q.total());
    }
    @Test void unpricedAndUnknownItemsAreNotSold(){
        var q=quote("all",new Stack("wood_bark",3),new Stack("vanilla",64));
        assertEquals(SalePlan.State.EMPTY,q.state());
    }
    @Test void sameProductAcrossStacks(){
        var q=quote("pile_of_logs",new Stack("pile_of_logs",3),new Stack("pile_of_logs",5));
        assertEquals(8,q.amount());assertEquals(new BigDecimal("20.00"),q.total());
    }
    @Test void quoteDoesNotMutateSource(){
        Stack[] source={new Stack("wooden_box",2),null};
        quote("all",source);assertArrayEquals(new Stack[]{new Stack("wooden_box",2),null},source);
    }
    @Test void invalidSelectionAndOversizedStack(){
        assertEquals(SalePlan.State.INVALID,quote("unknown",new Stack("wooden_box",2)).state());
        assertEquals(SalePlan.State.INVALID,quote("all",new Stack("wooden_box",65)).state());
    }
    @Test void rejectsInvalidPrices(){
        for(Object raw:List.of(0,-1,Double.NaN,Double.POSITIVE_INFINITY,"100"))assertNull(SalePlan.price(raw));
        assertNotNull(SalePlan.price(2.5));
    }
    @Test void roundsDownToProviderPrecision(){
        var q=SalePlan.quote(List.of(new Stack("pile_of_logs",1)),Stack::id,Stack::count,prices,"all",0);
        assertEquals(new BigDecimal("2"),q.total());
    }
    @Test void zeroAfterRoundingRejected(){
        var q=SalePlan.quote(List.of(new Stack("wood_bark",1)),Stack::id,Stack::count,
            Map.of("wood_bark",new BigDecimal("0.1")),"all",0);
        assertEquals(SalePlan.State.INVALID,q.state());
    }
    @Test void totalCapRejected(){
        var q=SalePlan.quote(List.of(new Stack("wooden_box",2)),Stack::id,Stack::count,
            Map.of("wooden_box",SalePlan.MAX_TOTAL),"all",2);
        assertEquals(SalePlan.State.INVALID,q.state());
    }
    @Test void legacyNumericConfigRemainsDirect(){
        var yaml=new YamlConfiguration();yaml.set("12",250);
        var p=ForemanPrices.read(yaml,12);
        assertFalse(p.menu());assertEquals(new BigDecimal("250"),p.prices().get(SalePlan.LEGACY));
    }
    @Test void newMenuOverridesLegacyAndIgnoresUnknown(){
        var yaml=new YamlConfiguration();yaml.set("12.price-per-timber",250);yaml.set("12.prices.vephilim_timber",0);
        yaml.set("12.prices.wooden_box",40);yaml.set("12.prices.unknown",100);
        var p=ForemanPrices.read(yaml,12);
        assertTrue(p.menu());assertEquals(Map.of("wooden_box",new BigDecimal("40")),p.prices());
    }
    @Test void disabledAndMissingNpcIgnored(){
        var yaml=new YamlConfiguration();yaml.set("12.enabled",false);yaml.set("12.price-per-timber",250);
        assertNull(ForemanPrices.read(yaml,12));assertNull(ForemanPrices.read(yaml,13));
    }
}
