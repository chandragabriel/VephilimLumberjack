package id.cdr.vephilimlumberjack;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.util.*;

final class StationRegistry {
    record Position(String world, int x, int y, int z) {
        static Position of(Block b) { return new Position(b.getWorld().getName(), b.getX(), b.getY(), b.getZ()); }
    }
    record Station(String id, Position position, TimingEngine.Stage stage) {
        Material material() { return stage == TimingEngine.Stage.CUTTING ? Material.STONECUTTER : Material.FLETCHING_TABLE; }
    }
    private final Path file;
    private Map<String, Station> byId = new LinkedHashMap<>();
    private Map<Position, Station> byPosition = new HashMap<>();
    StationRegistry(Path directory) { file = directory.resolve("stations.yml"); }
    static boolean validId(String id) { return id != null && id.matches("[a-z0-9_-]{1,48}"); }
    void load() throws IOException, InvalidConfigurationException {
        Map<String, Station> ids = new LinkedHashMap<>();
        Map<Position, Station> positions = new HashMap<>();
        if (Files.exists(file)) {
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.load(file.toFile());
            if (yaml.contains("stations") && !yaml.isConfigurationSection("stations"))
                throw new IOException("Invalid stations.yml root");
            ConfigurationSection section = yaml.getConfigurationSection("stations");
            if (section != null) for (String id : section.getKeys(false)) {
                ConfigurationSection row = section.getConfigurationSection(id);
                if (!validId(id) || row == null || !row.isString("world") || row.getString("world").isBlank()
                        || !row.isInt("x") || !row.isInt("y") || !row.isInt("z"))
                    throw new IOException("Invalid station: " + id);
                TimingEngine.Stage stage;
                try { stage = TimingEngine.Stage.valueOf(row.getString("stage", "CUTTING")); }
                catch (IllegalArgumentException ex) { throw new IOException("Invalid station stage: " + id, ex); }
                if (stage != TimingEngine.Stage.CUTTING && stage != TimingEngine.Stage.CRAFTING)
                    throw new IOException("Invalid station stage: " + id);
                Position p = new Position(row.getString("world"), row.getInt("x"), row.getInt("y"), row.getInt("z"));
                Station station = new Station(id, p, stage);
                if (positions.putIfAbsent(p, station) != null) throw new IOException("Duplicate station position: " + id);
                ids.put(id, station);
            }
        }
        byId = ids;
        byPosition = positions;
    }
    Station get(String id) { return byId.get(id.toLowerCase(Locale.ROOT)); }
    Station get(Block block) { return byPosition.get(Position.of(block)); }
    List<String> ids() { return List.copyOf(byId.keySet()); }
    int size() { return byId.size(); }
    List<Station> all() { return List.copyOf(byId.values()); }
    static TimingEngine.Stage stageFor(Material material) {
        if (material == Material.STONECUTTER) return TimingEngine.Stage.CUTTING;
        if (material == Material.FLETCHING_TABLE) return TimingEngine.Stage.CRAFTING;
        return null;
    }
    boolean create(String raw, Block block) throws IOException {
        return create(raw, Position.of(block), stageFor(block.getType()));
    }
    boolean create(String raw, Position p, TimingEngine.Stage stage) throws IOException {
        String id = raw.toLowerCase(Locale.ROOT);
        if (!validId(id) || byId.containsKey(id) || byPosition.containsKey(p)
                || p.world() == null || p.world().isBlank()
                || (stage != TimingEngine.Stage.CUTTING && stage != TimingEngine.Stage.CRAFTING)) return false;
        Map<String, Station> next = new LinkedHashMap<>(byId);
        Station station = new Station(id, p, stage);
        next.put(id, station);
        persist(next);
        byId = next;
        byPosition.put(p, station);
        return true;
    }
    boolean remove(String raw) throws IOException {
        Station station = get(raw);
        if (station == null) return false;
        Map<String, Station> next = new LinkedHashMap<>(byId);
        next.remove(station.id());
        persist(next);
        byId = next;
        byPosition.remove(station.position());
        return true;
    }
    private void persist(Map<String, Station> entries) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.createSection("stations");
        for (Station s : entries.values()) {
            String key = "stations." + s.id() + ".";
            yaml.set(key + "world", s.position().world());
            yaml.set(key + "x", s.position().x());
            yaml.set(key + "y", s.position().y());
            yaml.set(key + "z", s.position().z());
            yaml.set(key + "stage", s.stage().name());
        }
        Path temp = Files.createTempFile(file.getParent(), "stations-", ".tmp");
        try {
            yaml.save(temp.toFile());
            try { Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException ex) { Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temp); }
    }
}
