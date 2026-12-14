package id.cdr.vephilimlumberjack;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

/** Isolated custom font; no default.json modifications or resource pack sending. */
final class CustomHud {
    private static final Key FONT = Key.key("vephilim_lumberjack", "hud");
    private final CdrVephilimLumberjack plugin;
    CustomHud(CdrVephilimLumberjack plugin) { this.plugin = plugin; }
    boolean enabled(Player player) {
        // ItemsAdder can publish the merged pack independently of Bukkit's last pack status.
        // Staff explicitly choose native if the custom font is not installed.
        return "custom".equalsIgnoreCase(plugin.getConfig().getString("hud.mode", "custom"));
    }
    private Component glyph(String s) {
        return Component.empty().append(Component.text(s, NamedTextColor.WHITE).font(FONT));
    }
    void timing(Player player, TimingEngine.Stage stage, TimingEngine.Frame frame, int required, String feedback) {
        Component line = glyph(String.valueOf(HudLayout.icon(stage)))
                .append(Component.text(" " + ((frame.remainingTicks()+19)/20) + "s ", NamedTextColor.GOLD))
                .append(glyph(HudLayout.timing(frame)))
                .append(Component.text(" ", NamedTextColor.WHITE));
        String combo = HudLayout.combo(frame.hits(), required);
        line = line.append(combo.isEmpty() ? Component.text(frame.hits()+"/"+required, NamedTextColor.WHITE) : glyph(combo));
        if (!feedback.isEmpty()) line = line.append(Component.text(" ")).append(glyph(HudLayout.feedback(feedback)));
        player.sendActionBar(line);
    }
    void processing(Player player, TimingEngine.Stage stage, int percent) {
        player.sendActionBar(glyph(String.valueOf(HudLayout.icon(stage)))
                .append(Component.text(" "))
                .append(glyph(HudLayout.processing(percent)))
                .append(Component.text(" "+percent+"% | Do not move", NamedTextColor.GOLD)));
    }
    void result(Player player, TimingEngine.Stage stage, String feedback, String message, boolean success) {
        player.sendActionBar(glyph(String.valueOf(HudLayout.icon(stage)))
                .append(Component.text(" "))
                .append(glyph(HudLayout.feedback(feedback)))
                .append(Component.text(" "+message, success ? NamedTextColor.GREEN : NamedTextColor.RED)));
    }
}
