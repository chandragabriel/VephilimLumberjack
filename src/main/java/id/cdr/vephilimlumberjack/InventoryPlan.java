package id.cdr.vephilimlumberjack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Copy-on-write inventory planning. No input is changed unless the full recipe fits. */
final class InventoryPlan {
    enum Failure { MISSING_INPUT, NO_SPACE }
    interface StackOps<T> {
        int amount(T stack);
        int limit(T stack);
        boolean similar(T a, T b);
        T withAmount(T stack, int amount);
    }
    record Result<T>(List<T> slots, Failure failure) {
        boolean success() { return failure == null; }
    }
    static <T> Result<T> plan(List<T> original, Predicate<T> input, int required,
                              List<T> outputs, StackOps<T> ops) {
        if (required < 1 || outputs.isEmpty()) throw new IllegalArgumentException("Invalid recipe");
        List<T> slots = new ArrayList<>(original);
        int remaining = required;
        for (int i = 0; i < slots.size() && remaining > 0; i++) {
            T stack = slots.get(i);
            if (stack == null || !input.test(stack)) continue;
            int take = Math.min(remaining, ops.amount(stack));
            int left = ops.amount(stack) - take;
            slots.set(i, left == 0 ? null : ops.withAmount(stack, left));
            remaining -= take;
        }
        if (remaining > 0) return new Result<>(List.of(), Failure.MISSING_INPUT);
        for (T output : outputs) {
            int toAdd = ops.amount(output);
            if (toAdd < 1 || ops.limit(output) < 1) throw new IllegalArgumentException("Invalid output");
            for (int i = 0; i < slots.size() && toAdd > 0; i++) {
                T stack = slots.get(i);
                if (stack == null || !ops.similar(stack, output)) continue;
                int add = Math.min(toAdd, Math.max(0, ops.limit(stack) - ops.amount(stack)));
                if (add > 0) slots.set(i, ops.withAmount(stack, ops.amount(stack) + add));
                toAdd -= add;
            }
            for (int i = 0; i < slots.size() && toAdd > 0; i++) {
                if (slots.get(i) != null) continue;
                int add = Math.min(toAdd, ops.limit(output));
                slots.set(i, ops.withAmount(output, add));
                toAdd -= add;
            }
            if (toAdd > 0) return new Result<>(List.of(), Failure.NO_SPACE);
        }
        return new Result<>(java.util.Collections.unmodifiableList(slots), null);
    }
}
