package id.cdr.vephilimlumberjack;

import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Session-only modifiers. Never changes walk speed or writes permanent attributes. */
final class FreezeLock {
    private final NamespacedKey key;
    FreezeLock(CdrVephilimLumberjack plugin){key=new NamespacedKey(plugin,"work_freeze");}
    private static final Attribute[] ATTRIBUTES={Attribute.MOVEMENT_SPEED,Attribute.JUMP_STRENGTH};
    void apply(Player player){
        release(player);
        try{
            for(Attribute type:ATTRIBUTES){
                var instance=player.getAttribute(type);
                if(instance!=null)instance.addTransientModifier(new AttributeModifier(key,-1.0,AttributeModifier.Operation.MULTIPLY_SCALAR_1));
            }
            player.setVelocity(new Vector());
        }catch(RuntimeException ex){release(player);throw ex;}
    }
    void release(Player player){
        for(Attribute type:ATTRIBUTES){
            var instance=player.getAttribute(type);
            if(instance!=null&&instance.getModifier(key)!=null)instance.removeModifier(key);
        }
    }
}
