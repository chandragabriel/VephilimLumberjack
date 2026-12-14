package id.cdr.vephilimlumberjack;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;

class ConfigMigrationTest {
    @TempDir Path directory;

    @Test void preservesLegacySettingsAndDataAndBacksUpOnce() throws Exception {
        String config = "settings:\n  hits-required: 7\ncustom: retained\nnpc-sell:\n  npcs:\n    '12':\n      price-per-timber: 250.0\n";
        String nodes = "nodes:\n  oak:\n    world: world\n    x: 10\n    y: 64\n    z: 20\n";
        String cooldowns = "cooldowns:\n  12345678-1234-1234-1234-123456789abc:\n    oak: 9999999999999\n";
        Files.writeString(directory.resolve("config.yml"), config);
        Files.writeString(directory.resolve("nodes.yml"), nodes);
        Files.writeString(directory.resolve("cooldowns.yml"), cooldowns);
        assertTrue(ConfigMigration.migrate(directory));
        YamlConfiguration migrated = new YamlConfiguration();
        migrated.load(directory.resolve("config.yml").toFile());
        assertEquals(1, migrated.getInt("schema-version"));
        assertEquals(7, migrated.getInt("settings.hits-required"));
        assertEquals("retained", migrated.getString("custom"));
        assertEquals(250.0, migrated.getDouble("npc-sell.npcs.12.price-per-timber"));
        assertEquals(nodes, Files.readString(directory.resolve("nodes.yml")));
        assertEquals(cooldowns, Files.readString(directory.resolve("cooldowns.yml")));
        try (var backups = Files.list(directory.resolve("migration-backups"))) {
            Path backup = backups.findFirst().orElseThrow();
            assertEquals(config, Files.readString(backup.resolve("config.yml")));
            assertEquals(nodes, Files.readString(backup.resolve("nodes.yml")));
            assertEquals(cooldowns, Files.readString(backup.resolve("cooldowns.yml")));
        }
        assertFalse(ConfigMigration.migrate(directory));
        try (var backups = Files.list(directory.resolve("migration-backups"))) {
            assertEquals(1, backups.count());
        }
    }
    @Test void rejectsFutureSchemaWithoutModification() throws Exception {
        String text = "schema-version: 99\n";
        Files.writeString(directory.resolve("config.yml"), text);
        assertThrows(IOException.class, () -> ConfigMigration.migrate(directory));
        assertEquals(text, Files.readString(directory.resolve("config.yml")));
        assertFalse(Files.exists(directory.resolve("migration-backups")));
    }
    @Test void rejectsInvalidLegacyDataBeforeMigration() throws Exception {
        Files.writeString(directory.resolve("config.yml"), "settings: {}\n");
        Files.writeString(directory.resolve("nodes.yml"), "nodes: [broken\n");
        assertThrows(InvalidConfigurationException.class, () -> ConfigMigration.migrate(directory));
        assertEquals("settings: {}\n", Files.readString(directory.resolve("config.yml")));
        assertFalse(Files.exists(directory.resolve("migration-backups")));
    }
    @Test void freshSchemaDoesNotRequireBackup() throws Exception {
        Files.writeString(directory.resolve("config.yml"), "schema-version: 1\n");
        assertFalse(ConfigMigration.migrate(directory));
        assertFalse(Files.exists(directory.resolve("migration-backups")));
    }
}
