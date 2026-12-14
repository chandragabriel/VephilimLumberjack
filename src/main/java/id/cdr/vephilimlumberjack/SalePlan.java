package id.cdr.vephilimlumberjack;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/** Quotes exact storage slots without mutating the inventory. */
final class SalePlan {
    static final String ALL = "all";
    static final String LEGACY = "vephilim_timber";
    static final List<String> PRODUCTS = List.of(LEGACY, "pile_of_logs", "wood_planks", "wood_bark", "wooden_box");
    static final BigDecimal MAX_TOTAL = new BigDecimal("1000000000000");
    enum State { READY, EMPTY, INVALID }
    record Quote(State state, Map<String,Integer> counts, List<Integer> slots, BigDecimal total) {
        int amount() { return counts.values().stream().mapToInt(Integer::intValue).sum(); }
    }
    static BigDecimal price(Object raw) {
        if (!(raw instanceof Number number)) return null;
        try {
            BigDecimal value = new BigDecimal(number.toString());
            return value.signum() > 0 && value.compareTo(MAX_TOTAL) <= 0 ? value : null;
        } catch (NumberFormatException ex) { return null; }
    }
    static <T> Quote quote(List<T> items, Function<T,String> identify, ToIntFunction<T> amount,
                           Map<String,BigDecimal> prices, String selected, int digits) {
        Map<String,Integer> counts = new LinkedHashMap<>();
        List<Integer> slots = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        if (!ALL.equals(selected) && !PRODUCTS.contains(selected)) return invalid();
        for (int i=0;i<items.size();i++) {
            T item = items.get(i);
            if (item == null) continue;
            String id = identify.apply(item);
            if (id == null || !PRODUCTS.contains(id) || (!ALL.equals(selected) && !id.equals(selected))) continue;
            BigDecimal unit = prices.get(id);
            if (unit == null || unit.signum() <= 0) continue;
            int n = amount.applyAsInt(item);
            if (n < 1 || n > 64) return invalid();
            counts.merge(id,n,Integer::sum);
            slots.add(i);
            total = total.add(unit.multiply(BigDecimal.valueOf(n)));
        }
        if (slots.isEmpty()) return new Quote(State.EMPTY,Map.of(),List.of(),BigDecimal.ZERO);
        if (digits >= 0) total = total.setScale(Math.min(8,digits),RoundingMode.DOWN);
        if (total.signum() <= 0 || total.compareTo(MAX_TOTAL)>0 || !Double.isFinite(total.doubleValue())) return invalid();
        return new Quote(State.READY,Collections.unmodifiableMap(counts),List.copyOf(slots),total);
    }
    private static Quote invalid() { return new Quote(State.INVALID,Map.of(),List.of(),BigDecimal.ZERO); }
}
