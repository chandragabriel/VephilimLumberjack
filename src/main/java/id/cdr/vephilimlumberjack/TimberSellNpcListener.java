package id.cdr.vephilimlumberjack;

import net.citizensnpcs.api.event.NPCRightClickEvent;
import net.citizensnpcs.api.npc.NPC;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import java.util.*;

public final class TimberSellNpcListener implements Listener {
    private final CdrVephilimLumberjack plugin;
    private final Map<UUID,Long> lastInteraction = new HashMap<>();
    private final Set<UUID> inFlight = new HashSet<>();
    private final SaleJournal journal;
    private final Map<UUID,Menu> open = new HashMap<>();
    TimberSellNpcListener(CdrVephilimLumberjack plugin,SaleJournal journal) { this.plugin=plugin;this.journal=journal; }

    private Economy economy() {
        var registration=plugin.getServer().getServicesManager().getRegistration(Economy.class);
        return registration==null?null:registration.getProvider();
    }
    private ForemanPrices prices(int npcId) {
        if(!plugin.getConfig().getBoolean("npc-sell.enabled",true)) return null;
        return PlaytestSettings.salePrices(ForemanPrices.read(plugin.getConfig().getConfigurationSection("npc-sell.npcs"),npcId));
    }
    private boolean blocked(Player player) {
        return !ProductionEligibility.allows(player.getGameMode()) || plugin.timingPreview().blocksLegacy(player.getUniqueId()) || inFlight.contains(player.getUniqueId())
                || journal.blocked(player.getUniqueId());
    }
    private boolean near(Player player,NPC npc) {
        if(!npc.isSpawned() || npc.getEntity()==null) return false;
        var location=npc.getEntity().getLocation();
        return player.getWorld().equals(location.getWorld()) && player.getLocation().distanceSquared(location)<=36;
    }
    @EventHandler(priority=EventPriority.NORMAL,ignoreCancelled=true)
    public void onNpcRightClick(NPCRightClickEvent event) {
        ForemanPrices prices=prices(event.getNPC().getId());
        if(prices==null)return;
        Player player=event.getClicker();
        event.setCancelled(true);
        if(journal.blocked(player.getUniqueId())){action(player,"&cUnresolved sale. Contact staff.");return;}
        if(blocked(player)||!near(player,event.getNPC()))return;
        long now=System.currentTimeMillis();
        long delay=Math.max(0,Math.min(60000,plugin.getConfig().getLong("npc-sell.interaction-cooldown-ms",750)));
        if(now-lastInteraction.getOrDefault(player.getUniqueId(),0L)<delay)return;
        lastInteraction.put(player.getUniqueId(),now);
        Economy economy=economy();
        if(economy==null){action(player,"&cEconomy unavailable.");return;}
        if(prices.prices().isEmpty()){action(player,"&cNPC has no valid prices.");return;}
        show(player,event.getNPC(),prices,economy);
    }
    private SalePlan.Quote quote(ItemStack[] storage, ForemanPrices prices,String selected,Economy economy) {
        return SalePlan.quote(Arrays.asList(storage),plugin.timber()::saleId,ItemStack::getAmount,
                prices.prices(),selected,economy.fractionalDigits());
    }
    private void show(Player player,NPC npc,ForemanPrices prices,Economy economy) {
        Menu menu=new Menu(player.getUniqueId(),npc);
        menu.inventory=Bukkit.createInventory(menu,27,plugin.color("&8Lumberjack &6| &8Foreman"));
        for(int slot:new int[]{0,1,2,3,5,6,7,8,9,17,18,19,20,21,23,24,25})
            menu.inventory.setItem(slot,decor(slot==0||slot==8||slot==18?Material.YELLOW_STAINED_GLASS_PANE:Material.BLACK_STAINED_GLASS_PANE," ",List.of()));
        menu.inventory.setItem(4,decor(Material.PLAYER_HEAD,"&6"+npc.getName(),List.of("&7Woodworking merchant","&7Sell Wood Bark and Wooden Box")));
        ItemStack[] storage=player.getInventory().getStorageContents();
        for(int i=0;i<PlaytestSettings.SALE_PRODUCTS.size();i++){
            String id=PlaytestSettings.SALE_PRODUCTS.get(i);
            var quote=quote(storage,prices,id,economy);
            int slot=12+i*2;
            menu.quotes.put(slot,quote);
            ItemStack icon=id.equals("wood_bark")?plugin.timber().createBark(1):plugin.timber().createBox(1);
            java.math.BigDecimal unit=prices.prices().get(id);
            List<String> lore=new ArrayList<>();
            lore.add("&8Production material");lore.add("");
            lore.add("&7In inventory: &f"+quote.amount());
            lore.add("&7Unit price: &6"+(unit==null?"Not configured":economy.format(unit.doubleValue())));
            lore.add("&7Total: &a"+economy.format(quote.total().doubleValue()));
            lore.add("");lore.add(quote.state()==SalePlan.State.READY?"&eLeft-click to sell all of this item":"&cNot available to sell");
            menu.inventory.setItem(slot,styled(icon,"&6"+label(id),lore));
        }
        var all=quote(storage,prices,SalePlan.ALL,economy);
        menu.quotes.put(22,all);
        menu.inventory.setItem(22,decor(Material.GOLD_INGOT,"&a&lSell All",List.of("&7Eligible items: &f"+all.amount(),"&7Total payment: &a"+economy.format(all.total().doubleValue()),"",all.state()==SalePlan.State.READY?"&eLeft-click to confirm sale":"&cNothing to sell")));
        menu.inventory.setItem(26,decor(Material.BARRIER,"&cClose",List.of("&7Return to the world")));
        open.put(player.getUniqueId(),menu);
        player.openInventory(menu.inventory);
    }
    private ItemStack decor(Material material,String title,List<String> lore){
        return styled(new ItemStack(material),title,lore);
    }
    private ItemStack styled(ItemStack item,String title,List<String> lore){
        ItemMeta meta=item.getItemMeta();
        meta.setDisplayName(plugin.color(title));
        meta.setLore(lore.stream().map(plugin::color).toList());
        item.setItemMeta(meta);return item;
    }
    private String label(String id) {
        return switch(id) {
            case "pile_of_logs" -> "Pile of Logs";
            case "wood_planks" -> "Wood Planks";
            case "wood_bark" -> "Wood Bark";
            case "wooden_box" -> "Wooden Box";
            default -> "Vephilim Timber";
        };
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false)
    public void click(InventoryClickEvent event) {
        if(!(event.getView().getTopInventory().getHolder() instanceof Menu menu))return;
        event.setCancelled(true);
        if(!(event.getWhoClicked() instanceof Player player) || !menu.owner.equals(player.getUniqueId())
                || open.get(player.getUniqueId())!=menu || event.getClick()!=org.bukkit.event.inventory.ClickType.LEFT)return;
        int slot=event.getRawSlot();
        if(slot==26){plugin.getServer().getScheduler().runTask(plugin,()->{if(player.getOpenInventory().getTopInventory().getHolder()==menu)player.closeInventory();});return;}
        var expected=menu.quotes.get(slot);
        if(expected==null||expected.state()!=SalePlan.State.READY||menu.used)return;
        menu.used=true;
        // InventoryClickEvent must not close/open an inventory inside the event itself.
        plugin.getServer().getScheduler().runTask(plugin,()->{
            if(!player.isOnline()||open.get(player.getUniqueId())!=menu
                    ||player.getOpenInventory().getTopInventory().getHolder()!=menu)return;
            player.closeInventory();
            String selected=slot==22?SalePlan.ALL:PlaytestSettings.SALE_PRODUCTS.get((slot-12)/2);
            sell(player,menu.npc,selected,expected);
        });
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false)
    public void drag(InventoryDragEvent event) {
        if(event.getView().getTopInventory().getHolder() instanceof Menu)event.setCancelled(true);
    }
    @EventHandler public void close(org.bukkit.event.inventory.InventoryCloseEvent event) {
        if(event.getView().getTopInventory().getHolder() instanceof Menu menu)open.remove(menu.owner,menu);
    }
    @EventHandler public void quit(PlayerQuitEvent event) {
        UUID id=event.getPlayer().getUniqueId();lastInteraction.remove(id);open.remove(id);
    }
    void closeMenus() {
        for(UUID id:new ArrayList<>(open.keySet())){
            Player player=Bukkit.getPlayer(id);
            if(player!=null&&player.getOpenInventory().getTopInventory().getHolder() instanceof Menu)player.closeInventory();
        }
        open.clear();
    }
    private void sell(Player player,NPC npc,String selected,SalePlan.Quote expected) {
        UUID id=player.getUniqueId();
        if(!SalePlan.ALL.equals(selected)&&!PlaytestSettings.sellable(selected))return;
        if(blocked(player)||!near(player,npc))return;
        if(!inFlight.add(id))return;
        try{
            Economy economy=economy();
            ForemanPrices prices=prices(npc.getId());
            if(economy==null||prices==null||(expected!=null&&!prices.menu())){action(player,"&cSale unavailable.");return;}
            PlayerInventory inventory=player.getInventory();
            ItemStack[] before=inventory.getStorageContents();
            for(int i=0;i<before.length;i++)if(before[i]!=null)before[i]=before[i].clone();
            var quote=quote(before,prices,selected,economy);
            if(quote.state()!=SalePlan.State.READY){action(player,"&eNo eligible items or invalid sale total.");return;}
            if(expected!=null&&(!expected.counts().equals(quote.counts())||expected.total().compareTo(quote.total())!=0)){
                action(player,"&eQuote changed. Reopen the Foreman.");return;
            }
            ItemStack[] after=before.clone();
            for(int slot:quote.slots())after[slot]=null;
            UUID transaction=UUID.randomUUID();
            String audit="tx="+transaction+" player="+id+" npc="+npc.getId()+" items="+quote.counts()+" amount="+quote.total().toPlainString();
            try{
                journal.prepare(id,transaction,y->{
                    y.set("npc",npc.getId());y.set("provider",economy.getName());
                    y.set("amount",quote.total().toPlainString());
                    for(var entry:quote.counts().entrySet())y.set("counts."+entry.getKey(),entry.getValue());
                    for(int slot:quote.slots())y.set("sold-slots."+slot,before[slot]);
                });
            }catch(java.io.IOException|RuntimeException ex){
                plugin.getLogger().severe("FOREMAN JOURNAL FAILED "+audit+" "+ex);
                action(player,"&cSale unavailable: journal save failed.");return;
            }
            plugin.getLogger().info("FOREMAN PREPARED "+audit);
            try {
                inventory.setStorageContents(after);
                // Ask Paper to persist the removed items before contacting Vault.
                // This reduces, but does not eliminate, the cross-system crash window.
                player.saveData();
            } catch (RuntimeException ex) {
                plugin.getLogger().log(java.util.logging.Level.SEVERE,"FOREMAN INVENTORY UNKNOWN "+audit,ex);
                action(player,"&cInventory state uncertain. Contact staff: "+transaction);
                return;
            }
            EconomyResponse response;
            try{response=economy.depositPlayer(player,quote.total().doubleValue());}
            catch(RuntimeException ex){
                // A provider may throw after crediting. Never blindly refund an ambiguous payment.
                plugin.getLogger().log(java.util.logging.Level.SEVERE,"FOREMAN UNKNOWN "+audit+"; manual reconciliation required",ex);
                action(player,"&cPayment uncertain. Contact staff: "+transaction);
                return;
            }
            if(response==null){
                plugin.getLogger().severe("FOREMAN UNKNOWN "+audit+"; null response; manual reconciliation required");
                action(player,"&cPayment uncertain. Contact staff: "+transaction);
                return;
            }
            if(!response.transactionSuccess()){
                // Restore the original stacks and slots rather than recreating items and losing metadata.
                try {
                    inventory.setStorageContents(before);
                    player.saveData();
                } catch(RuntimeException ex) {
                    plugin.getLogger().log(java.util.logging.Level.SEVERE,"FOREMAN REFUND UNKNOWN "+audit,ex);
                    action(player,"&cRefund state uncertain. Contact staff: "+transaction);
                    return;
                }
                finalizeSale(player,id,transaction,"REJECTED");
                plugin.getLogger().warning("FOREMAN REJECTED "+audit+" error="+response.errorMessage);
                action(player,"&cSale failed. Original items restored.");
                return;
            }
            if(!Double.isFinite(response.amount)||java.math.BigDecimal.valueOf(response.amount).compareTo(java.math.BigDecimal.valueOf(quote.total().doubleValue()))!=0){
                plugin.getLogger().severe("FOREMAN UNKNOWN "+audit+"; provider credited a different amount: "+response.amount);
                action(player,"&cPayment uncertain. Contact staff: "+transaction);return;
            }
            finalizeSale(player,id,transaction,"PAID");
            plugin.getLogger().info("FOREMAN PAID "+audit);
            action(player,"&aSold &f"+quote.amount()+" &7| &a+"+economy.format(quote.total().doubleValue()));
        } finally {inFlight.remove(id);}
    }
    private void finalizeSale(Player player,UUID id,UUID tx,String outcome){
        try{journal.finish(id,tx,outcome);}
        catch(java.io.IOException|RuntimeException ex){
            plugin.getLogger().severe("FOREMAN FINALIZE FAILED "+tx+" "+outcome+" "+ex);
            player.sendMessage(plugin.color("&cSale record requires staff review: "+tx));
        }
    }
    private void action(Player player,String message){
        player.sendActionBar(LegacyComponentSerializer.legacySection().deserialize(plugin.color(message)));
    }
    private static final class Menu implements InventoryHolder {
        final UUID owner;final NPC npc;final Map<Integer,SalePlan.Quote> quotes=new HashMap<>();
        Inventory inventory;boolean used;
        Menu(UUID owner,NPC npc){this.owner=owner;this.npc=npc;}
        public Inventory getInventory(){return inventory;}
    }
}
