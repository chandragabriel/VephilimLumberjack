package id.cdr.vephilimlumberjack;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.IOException;
import java.nio.file.*;
import java.util.function.Consumer;
import java.math.BigDecimal;

final class AdminConfig {
    static void edit(Path file, Consumer<YamlConfiguration> edit) throws IOException, InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(file.toFile());
        edit.accept(yaml);
        Path temp = Files.createTempFile(file.getParent(), "admin-config-", ".tmp");
        try {
            yaml.save(temp.toFile());
            try { Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException ex) { Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temp); }
    }
    static int adjust(int current,int min,int max,int delta) {
        return (int)Math.max(min,Math.min(max,(long)current+delta));
    }
    static BigDecimal adjustPrice(BigDecimal current,boolean increase,boolean large) {
        BigDecimal step=large?BigDecimal.TEN:new BigDecimal("0.10");
        return current.add(increase?step:step.negate()).max(BigDecimal.ZERO).min(SalePlan.MAX_TOTAL);
    }
    static int lastPage(int count,int size) { return Math.max(0,(count-1)/size); }
    static int clampPage(int page,int count,int size) { return Math.max(0,Math.min(page,lastPage(count,size))); }
    static String nextId(String prefix,java.util.function.Predicate<String> exists) {
        for(int i=1;i<=100000;i++) {
            String id=prefix+"_"+i;
            if(!exists.test(id))return id;
        }
        throw new IllegalStateException("No available ID");
    }
    static void enableForeman(YamlConfiguration yaml,int id) {
        String path="npc-sell.npcs."+id;
        Object old=yaml.get(path);
        if(old instanceof Number number) {
            yaml.set(path,null);
            yaml.set(path+".price-per-timber",number);
        } else if(old!=null&&!yaml.isConfigurationSection(path)) {
            throw new IllegalArgumentException("Invalid NPC configuration");
        }
        if(!yaml.isConfigurationSection(path+".prices")) yaml.createSection(path+".prices");
        yaml.set(path+".enabled",true);
    }
}
