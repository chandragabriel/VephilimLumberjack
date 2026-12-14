package id.cdr.vephilimlumberjack;

import org.bukkit.GameMode;

/** Creative and spectator cannot enter the economy-backed production loop. */
final class ProductionEligibility {
    static boolean allows(GameMode mode) {
        return mode == GameMode.SURVIVAL || mode == GameMode.ADVENTURE;
    }
}
