package id.cdr.vephilimlumberjack;

import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.entity.Player;
import java.util.Set;

/** Keep tagged resources out of vanilla conversions without blocking ordinary storage/trading between players. */
final class ProductionProtection implements Listener {
    private final CdrVephilimLumberjack plugin;
    private static final Set<String> PROCESSORS=Set.of("WORKBENCH","CRAFTING","CRAFTER","FURNACE","BLAST_FURNACE","SMOKER",
            "BREWING","ANVIL","GRINDSTONE","SMITHING","STONECUTTER","CARTOGRAPHY","LOOM","ENCHANTING","MERCHANT","BEACON");
    ProductionProtection(CdrVephilimLumberjack plugin){this.plugin=plugin;}
    static boolean processor(String name){return PROCESSORS.contains(name);}
    private boolean resource(ItemStack item){return plugin.timber().isProduction(item)||plugin.timber().isTimber(item);}
    private boolean hasResource(ItemStack[] items){for(ItemStack item:items)if(resource(item))return true;return false;}
    private boolean protectedBlock(Block block){return plugin.nodes().getByBlock(block)!=null||plugin.stations().get(block)!=null;}
    private boolean processor(Inventory inv){return processor(inv.getType().name());}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void place(BlockPlaceEvent e){if(resource(e.getItemInHand()))e.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false)
    public void use(PlayerInteractEvent e){if(resource(e.getItem()))e.setUseItemInHand(Event.Result.DENY);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false)
    public void prepare(PrepareItemCraftEvent e){if(hasResource(e.getInventory().getMatrix()))e.getInventory().setResult(null);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void craft(CraftItemEvent e){if(hasResource(e.getInventory().getMatrix()))e.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void autoCraft(CrafterCraftEvent e){
        if(e.getBlock().getState() instanceof org.bukkit.inventory.InventoryHolder holder&&hasResource(holder.getInventory().getContents()))e.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void click(InventoryClickEvent e){
        Inventory top=e.getView().getTopInventory();
        if(!processor(top))return;
        boolean inTop=e.getRawSlot()>=0&&e.getRawSlot()<top.getSize();
        if(inTop&&e.getSlotType()==InventoryType.SlotType.RESULT&&hasResource(top.getContents())){e.setCancelled(true);return;}
        if(inTop&&resource(e.getCursor())){e.setCancelled(true);return;}
        if(!inTop&&e.isShiftClick()&&resource(e.getCurrentItem())){e.setCancelled(true);return;}
        if(inTop&&e.getWhoClicked() instanceof Player p){
            int hotbar=e.getHotbarButton();
            if(hotbar>=0&&resource(p.getInventory().getItem(hotbar)))e.setCancelled(true);
            if(e.getClick()==ClickType.SWAP_OFFHAND&&resource(p.getInventory().getItemInOffHand()))e.setCancelled(true);
        }
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void drag(InventoryDragEvent e){
        Inventory top=e.getView().getTopInventory();
        if(processor(top)&&resource(e.getOldCursor())&&e.getRawSlots().stream().anyMatch(slot->slot<top.getSize()))e.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void move(InventoryMoveItemEvent e){if(processor(e.getDestination())&&resource(e.getItem()))e.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void smelt(FurnaceSmeltEvent e){if(resource(e.getSource()))e.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void fuel(FurnaceBurnEvent e){if(resource(e.getFuel()))e.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void entityExplosion(EntityExplodeEvent e){e.blockList().removeIf(this::protectedBlock);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void blockExplosion(BlockExplodeEvent e){e.blockList().removeIf(this::protectedBlock);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void extend(BlockPistonExtendEvent e){
        if(protectedBlock(e.getBlock().getRelative(e.getDirection()))||touches(e.getBlocks(),e.getDirection()))e.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void retract(BlockPistonRetractEvent e){
        if(touches(e.getBlocks(),e.getDirection().getOppositeFace()))e.setCancelled(true);
    }
    private boolean touches(java.util.List<Block> blocks,BlockFace direction){
        for(Block block:blocks)if(protectedBlock(block)||protectedBlock(block.getRelative(direction)))return true;
        return false;
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void decay(LeavesDecayEvent e){if(protectedBlock(e.getBlock()))e.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void burn(BlockBurnEvent e){if(protectedBlock(e.getBlock()))e.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void entityChange(org.bukkit.event.entity.EntityChangeBlockEvent e){if(protectedBlock(e.getBlock()))e.setCancelled(true);}
}
