package id.cdr.vephilimlumberjack;

/** Glyph contract for the RC6 asset pack v1.1. No Bukkit dependency. */
final class HudLayout {
    static final char SPACING = '\uE1FF';
    static final char TIMING_LEFT = '\uE100', TIMING_RIGHT = '\uE101';
    static final char PROCESS_LEFT = '\uE110', PROCESS_RIGHT = '\uE111';
    static final char COMBO_OFF = '\uE120', COMBO_ON = '\uE121';
    static String timing(TimingEngine.Frame frame) {
        StringBuilder b = new StringBuilder(66);
        add(b, TIMING_LEFT);
        for (int i = 0; i < TimingEngine.CELLS; i++) {
            int d = Math.abs(i - frame.target());
            int zone = d <= frame.perfectRadius() ? 2 : d <= frame.goodRadius() ? 1 : 0;
            add(b, (char) (0xE102 + zone * 2 + (i == frame.pointer() ? 1 : 0)));
        }
        add(b, TIMING_RIGHT);
        return b.toString();
    }
    static String processing(int percent) {
        int pixels = Math.max(0, Math.min(100, percent)) * 248 / 100;
        StringBuilder b = new StringBuilder(66);
        add(b, PROCESS_LEFT);
        for (int i = 0; i < TimingEngine.CELLS; i++) {
            int fill = Math.max(0, Math.min(8, pixels - i * 8));
            add(b, (char) (0xE112 + fill));
        }
        add(b, PROCESS_RIGHT);
        return b.toString();
    }
    static String combo(int hits, int required) {
        if (required > 5 || required < 1) return "";
        StringBuilder b = new StringBuilder(required);
        for (int i = 0; i < required; i++) b.append(i < hits ? COMBO_ON : COMBO_OFF);
        return b.toString();
    }
    static char icon(TimingEngine.Stage stage) {
        return switch (stage) {
            case CHOPPING -> '\uE126'; case CUTTING -> '\uE127'; case CRAFTING -> '\uE128';
        };
    }
    static String feedback(String state) {
        return switch (state) {
            case "GOOD" -> "\uE122"; case "PERFECT" -> "\uE123";
            case "MISS" -> "\uE124"; case "COMPLETE" -> "\uE125"; default -> "";
        };
    }
    private static void add(StringBuilder b, char glyph) { b.append(glyph).append(SPACING); }
}
