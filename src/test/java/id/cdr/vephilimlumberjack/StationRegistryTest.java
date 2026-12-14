package id.cdr.vephilimlumberjack;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class StationRegistryTest {
    @TempDir Path directory;
    private StationRegistry.Position p(int x) { return new StationRegistry.Position("world", x, 64, 10); }

    @Test void detectsSupportedBlocks() {
        assertEquals(TimingEngine.Stage.CUTTING, StationRegistry.stageFor(Material.STONECUTTER));
        assertEquals(TimingEngine.Stage.CRAFTING, StationRegistry.stageFor(Material.FLETCHING_TABLE));
        assertNull(StationRegistry.stageFor(Material.CRAFTING_TABLE));
    }
    @Test void persistsBothStationKinds() throws Exception {
        var registry = new StationRegistry(directory);
        registry.load();
        assertTrue(registry.create("sawmill", p(10), TimingEngine.Stage.CUTTING));
        assertTrue(registry.create("carpenter", p(11), TimingEngine.Stage.CRAFTING));
        var restored = new StationRegistry(directory);
        restored.load();
        assertEquals(2, restored.size());
        assertEquals(Material.STONECUTTER, restored.get("sawmill").material());
        assertEquals(Material.FLETCHING_TABLE, restored.get("carpenter").material());
        assertEquals(p(11), restored.get("carpenter").position());
    }
    @Test void duplicateIdsAndPositionsAreRejectedAcrossTypes() throws Exception {
        var registry = new StationRegistry(directory);
        assertTrue(registry.create("sawmill", p(10), TimingEngine.Stage.CUTTING));
        assertFalse(registry.create("SAWMILL", p(11), TimingEngine.Stage.CRAFTING));
        assertFalse(registry.create("carpenter", p(10), TimingEngine.Stage.CRAFTING));
        assertFalse(registry.create("tree", p(12), TimingEngine.Stage.CHOPPING));
        assertEquals(1, registry.size());
    }
    @Test void removalPersistsAndReleasesPosition() throws Exception {
        var registry = new StationRegistry(directory);
        assertTrue(registry.create("carpenter", p(10), TimingEngine.Stage.CRAFTING));
        assertTrue(registry.remove("carpenter"));
        assertTrue(registry.create("sawmill", p(10), TimingEngine.Stage.CUTTING));
        registry.load();
        assertNull(registry.get("carpenter"));
        assertEquals(TimingEngine.Stage.CUTTING, registry.get("sawmill").stage());
    }
    @Test void legacyRowsDefaultToCutting() throws Exception {
        Files.writeString(directory.resolve("stations.yml"),
                "stations:\n  old:\n    world: world\n    x: 1\n    y: 64\n    z: 10\n");
        var registry = new StationRegistry(directory);
        registry.load();
        assertEquals(TimingEngine.Stage.CUTTING, registry.get("old").stage());
    }
    @Test void failedReloadDoesNotReplaceExistingRegistry() throws Exception {
        var registry = new StationRegistry(directory);
        assertTrue(registry.create("carpenter", p(10), TimingEngine.Stage.CRAFTING));
        Files.writeString(directory.resolve("stations.yml"), "stations: invalid\n");
        assertThrows(java.io.IOException.class, registry::load);
        assertEquals(1, registry.size());
        assertEquals(TimingEngine.Stage.CRAFTING, registry.get("carpenter").stage());
    }
}
