package id.cdr.vephilimlumberjack;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.util.List;

/** Additive schema migration; never changes the legacy data formats or item namespace. */
final class ConfigMigration {
    static final int CURRENT = 1;
    private static final List<String> DATA_FILES = List.of("config.yml", "nodes.yml", "cooldowns.yml");

    static boolean migrate(Path directory) throws IOException, InvalidConfigurationException {
        Path configPath = directory.resolve("config.yml");
        YamlConfiguration config = new YamlConfiguration();
        config.load(configPath.toFile());
        Object raw = config.get("schema-version");
        if (raw != null && (!(raw instanceof Integer) || (Integer) raw < 0 || (Integer) raw > CURRENT)) {
            throw new IOException("Unsupported schema-version: " + raw);
        }
        // Explicit parsing avoids Bukkit's silent empty-config fallback for invalid YAML.
        for (String name : DATA_FILES.subList(1, DATA_FILES.size())) {
            Path path = directory.resolve(name);
            if (Files.exists(path)) {
                YamlConfiguration data = new YamlConfiguration();
                data.load(path.toFile());
                String key = name.equals("nodes.yml") ? "nodes" : "cooldowns";
                if (data.contains(key) && !data.isConfigurationSection(key)) {
                    throw new IOException("Invalid root in " + name);
                }
            }
        }
        if (raw != null && (Integer) raw == CURRENT) return false;
        Path backups = Files.createDirectories(directory.resolve("migration-backups"));
        Path backup = Files.createTempDirectory(backups, "schema-0-to-1-");
        for (String name : DATA_FILES) {
            Path source = directory.resolve(name);
            if (Files.exists(source)) Files.copy(source, backup.resolve(name));
        }
        config.set("schema-version", CURRENT);
        Path temp = Files.createTempFile(directory, "config-migration-", ".tmp");
        try {
            config.save(temp.toFile());
            try {
                Files.move(temp, configPath, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, configPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
        return true;
    }
}
