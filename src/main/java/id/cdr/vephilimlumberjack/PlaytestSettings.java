package id.cdr.vephilimlumberjack;
import org.bukkit.configuration.file.YamlConfiguration;
import java.nio.file.*;
import java.io.IOException;
import java.util.List;

final class PlaytestSettings {
    static final int CHOP=5,CUT=6,CRAFT=7,MIN_TRAVERSE=50,MAX_TRAVERSE=70;
    static final List<String> SALE_PRODUCTS=List.of("wood_bark","wooden_box");
    static boolean sellable(String id){return id!=null&&SALE_PRODUCTS.contains(id);}
    static void apply(YamlConfiguration y){
        if(y.getInt("playtest-revision",0)>=1)return;
        // Reset the tested profile once, then retain staff edits on later reloads.
        y.set("visual.enabled",false);
        y.set("chopping.durability-cost",0);
        y.set("chopping.processing-seconds",CHOP);
        y.set("cutting.processing-seconds",CUT);
        y.set("crafting.processing-seconds",CRAFT);
        y.set("timing.defaults.traverse-min-ticks",MIN_TRAVERSE);
        y.set("timing.defaults.traverse-max-ticks",MAX_TRAVERSE);
        for(String stage:List.of("chopping","cutting","crafting")){
            y.set("timing."+stage+".traverse-min-ticks",null);
            y.set("timing."+stage+".traverse-max-ticks",null);
        }
        y.set("hud.mode","custom");
        y.set("playtest-revision",1);
    }
    static boolean migrate(Path directory)throws IOException,org.bukkit.configuration.InvalidConfigurationException{
        Path file=directory.resolve("config.yml");
        YamlConfiguration y=new YamlConfiguration();y.load(file.toFile());
        if(y.getInt("playtest-revision",0)>=1)return false;
        Path backup=Files.createTempDirectory(Files.createDirectories(directory.resolve("migration-backups")),"rc10-playtest-");
        Files.copy(file,backup.resolve("config.yml"));
        AdminConfig.edit(file,PlaytestSettings::apply);
        return true;
    }
    static ForemanPrices salePrices(ForemanPrices raw){
        if(raw==null)return null;
        java.util.Map<String,java.math.BigDecimal> allowed=new java.util.LinkedHashMap<>();
        for(String id:SALE_PRODUCTS)if(raw.prices().containsKey(id))allowed.put(id,raw.prices().get(id));
        return new ForemanPrices(true,java.util.Map.copyOf(allowed));
    }
}
