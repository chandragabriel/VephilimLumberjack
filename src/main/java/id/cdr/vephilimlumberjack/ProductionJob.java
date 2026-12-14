package id.cdr.vephilimlumberjack;

import org.bukkit.entity.Player;

/** A production job uses the shared timing and processing lifecycle. */
interface ProductionJob {
    int durationTicks();
    String invalid(Player player);
    void effect(Player player);
    String complete(Player player);
    String processingLabel();
    String completionMessage();
}
