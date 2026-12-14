package id.cdr.vephilimlumberjack;
import org.bukkit.GameMode;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ProductionEligibilityTest {
    @Test void survivalAllowed(){assertTrue(ProductionEligibility.allows(GameMode.SURVIVAL));}
    @Test void adventureAllowed(){assertTrue(ProductionEligibility.allows(GameMode.ADVENTURE));}
    @Test void creativeDenied(){assertFalse(ProductionEligibility.allows(GameMode.CREATIVE));}
    @Test void spectatorDenied(){assertFalse(ProductionEligibility.allows(GameMode.SPECTATOR));}
    @Test void unknownModeDenied(){assertFalse(ProductionEligibility.allows(null));}
}
