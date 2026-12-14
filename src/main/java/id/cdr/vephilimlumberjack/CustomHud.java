package id.cdr.vephilimlumberjack;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

/** Two vertically separated rows from a dedicated bitmap font; no newline or default font override. */
final class CustomHud {
    private static final Key FONT=Key.key("vephilim_lumberjack","hud_v2");
    private final CdrVephilimLumberjack plugin;
    CustomHud(CdrVephilimLumberjack plugin){this.plugin=plugin;}
    boolean enabled(Player player){
        return "custom".equalsIgnoreCase(plugin.getConfig().getString("hud.mode","custom"));
    }
    private Component glyph(String s){return Component.text(s,NamedTextColor.WHITE).font(FONT);}
    void timing(Player player,TimingEngine.Stage stage,TimingEngine.Frame frame,int required,String feedback){
        player.sendActionBar(glyph(HudRows.timing(stage,frame,required,feedback)));
    }
    void processing(Player player,TimingEngine.Stage stage,int percent){
        player.sendActionBar(glyph(HudRows.processing(stage,percent)));
    }
    void result(Player player,TimingEngine.Stage stage,String feedback,String message,boolean success){
        player.sendActionBar(Component.text(message,success?NamedTextColor.GREEN:NamedTextColor.RED));
    }
}
