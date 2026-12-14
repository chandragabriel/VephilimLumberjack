package id.cdr.vephilimlumberjack;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InventoryPlanTest {
    record Stack(String id, int n) {}
    private static final InventoryPlan.StackOps<Stack> OPS = new InventoryPlan.StackOps<>() {
        public int amount(Stack s) { return s.n(); }
        public int limit(Stack s) { return 64; }
        public boolean similar(Stack a, Stack b) { return a.id().equals(b.id()); }
        public Stack withAmount(Stack s, int n) { return new Stack(s.id(), n); }
    };
    private InventoryPlan.Result<Stack> plan(Stack... slots) {
        return InventoryPlan.plan(Arrays.asList(slots), s -> s.id().equals("logs"), 16,
                List.of(new Stack("planks",48), new Stack("bark",3)), OPS);
    }
    @Test void convertsExactInput() {
        var r = plan(new Stack("logs",16), null);
        assertTrue(r.success());
        assertEquals(List.of(new Stack("planks",48),new Stack("bark",3)),r.slots());
    }
    @Test void consumesAcrossStacks() {
        var r = plan(new Stack("logs",6),new Stack("logs",11),null);
        assertTrue(r.success());
        assertEquals(1,r.slots().stream().filter(s -> s!=null && s.id().equals("logs")).mapToInt(Stack::n).sum());
    }
    @Test void rejectsVanillaLookalike() {
        assertEquals(InventoryPlan.Failure.MISSING_INPUT, plan(new Stack("vanilla",64),null).failure());
    }
    @Test void insufficientInputLeavesOriginalUntouched() {
        Stack[] original = {new Stack("logs",15),null};
        assertEquals(InventoryPlan.Failure.MISSING_INPUT,plan(original).failure());
        assertArrayEquals(new Stack[]{new Stack("logs",15),null},original);
    }
    @Test void bothOutputsMustFit() {
        Stack[] original = {new Stack("logs",16),new Stack("other",64)};
        assertEquals(InventoryPlan.Failure.NO_SPACE,plan(original).failure());
        assertArrayEquals(new Stack[]{new Stack("logs",16),new Stack("other",64)},original);
    }
    @Test void mergesIntoPartialStacks() {
        var r = plan(new Stack("logs",16),new Stack("planks",16),new Stack("bark",61));
        assertTrue(r.success());
        assertEquals(new Stack("planks",64),r.slots().get(1));
        assertEquals(new Stack("bark",64),r.slots().get(2));
        assertNull(r.slots().get(0));
    }
    @Test void outputUsesFreedInputSlot() {
        var r = plan(new Stack("logs",16),new Stack("bark",61));
        assertTrue(r.success());
        assertEquals(new Stack("planks",48),r.slots().get(0));
    }
    @Test void splitsOutputAcrossStacks() {
        var r = plan(new Stack("logs",16),new Stack("planks",60),null);
        assertTrue(r.success());
        assertEquals(new Stack("planks",64),r.slots().get(1));
        assertEquals(new Stack("planks",44),r.slots().get(0));
    }
    @Test void stationIdRejectsPathSyntax() {
        assertTrue(StationRegistry.validId("sawmill_01"));
        assertFalse(StationRegistry.validId("bad.id"));
        assertFalse(StationRegistry.validId(""));
    }
    @Test void independentPlansDoNotShareInventoryState() {
        Stack[] original = {new Stack("logs",16),null};
        assertEquals(plan(original).slots(),plan(original).slots());
        assertEquals(new Stack("logs",16),original[0]);
    }
    private InventoryPlan.Result<Stack> craft(Stack... slots) {
        return InventoryPlan.plan(Arrays.asList(slots), item -> item.id().equals("planks"), 32,
                List.of(new Stack("box", 2)), OPS);
    }
    @Test void craftsExactPlanksIntoBoxes() {
        var r = craft(new Stack("planks", 32));
        assertTrue(r.success());
        assertEquals(List.of(new Stack("box", 2)), r.slots());
    }
    @Test void craftPreservesRemainingPlanksAndBark() {
        var r = craft(new Stack("planks", 48), new Stack("bark", 3), null);
        assertTrue(r.success());
        assertEquals(List.of(new Stack("planks", 16), new Stack("bark", 3), new Stack("box", 2)), r.slots());
    }
    @Test void craftRejectsVanillaPlanks() {
        assertEquals(InventoryPlan.Failure.MISSING_INPUT, craft(new Stack("vanilla_planks", 64)).failure());
    }
    @Test void craftWithNoSpaceLeavesInputUnchanged() {
        Stack[] original = {new Stack("planks", 48), new Stack("bark", 64)};
        assertEquals(InventoryPlan.Failure.NO_SPACE, craft(original).failure());
        assertArrayEquals(new Stack[]{new Stack("planks", 48), new Stack("bark", 64)}, original);
    }
    @Test void fullProductionChainConservesRecipeAmounts() {
        var cut = plan(new Stack("logs", 16), null, null);
        assertTrue(cut.success());
        var crafted = craft(cut.slots().toArray(Stack[]::new));
        assertTrue(crafted.success());
        assertEquals(List.of(new Stack("planks", 16), new Stack("bark", 3), new Stack("box", 2)), crafted.slots());
    }
    @Test void revalidationRejectsInputRemovedMidSession() {
        assertTrue(craft(new Stack("planks", 32)).success());
        assertEquals(InventoryPlan.Failure.MISSING_INPUT, craft(new Stack("planks", 31)).failure());
    }
}
