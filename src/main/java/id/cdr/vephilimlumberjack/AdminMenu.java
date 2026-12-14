package id.cdr.vephilimlumberjack;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import java.math.BigDecimal;
import java.util.*;
import java.util.function.Consumer;
import org.bukkit.configuration.file.YamlConfiguration;

/** Native staff inventory menus. Every action is re-authorized and deferred to the main thread. */
final class AdminMenu implements Listener {
    private static final String ADMIN="cdrvephilimlumberjack.admin";
    private final CdrVephilimLumberjack plugin;
    private final Map<UUID,Page> open=new HashMap<>();
    AdminMenu(CdrVephilimLumberjack plugin){this.plugin=plugin;}
    private record Target(String world,int x,int y,int z) {
        static Target of(Block b){return b==null?null:new Target(b.getWorld().getName(),b.getX(),b.getY(),b.getZ());}
        Block resolve(Player p){
            if(!p.getWorld().getName().equals(world)||!p.getWorld().isChunkLoaded(x>>4,z>>4))return null;
            if(p.getLocation().distanceSquared(new Location(p.getWorld(),x+.5,y+.5,z+.5))>49)return null;
            return p.getWorld().getBlockAt(x,y,z);
        }
    }
    private static final class Page implements InventoryHolder {
        final UUID owner; final Target target;
        final Map<Integer,Consumer<ClickType>> actions=new HashMap<>();
        final Set<Integer> editors=new HashSet<>(), resetters=new HashSet<>();
        Inventory inv; boolean pending;
        Page(Player p,Target t){owner=p.getUniqueId();target=t;}
        public Inventory getInventory(){return inv;}
    }
    private Page page(Player p,Target t,String title){
        Page m=new Page(p,t);m.inv=Bukkit.createInventory(m,54,title);return m;
    }
    private void show(Player p,Page m){
        if(!p.hasPermission(ADMIN))return;
        open.put(p.getUniqueId(),m);
        p.openInventory(m.inv);
    }
    private void item(Page m,int slot,Material type,String title,List<String> lore,Consumer<ClickType> action){
        ItemStack stack=new ItemStack(type);ItemMeta meta=stack.getItemMeta();
        meta.setDisplayName(plugin.color(title));
        meta.setLore(lore.stream().map(plugin::color).toList());stack.setItemMeta(meta);
        m.inv.setItem(slot,stack);if(action!=null)m.actions.put(slot,action);
    }
    private void nav(Page m,Player p,Runnable back){
        item(m,49,Material.ARROW,"&eBack",List.of(),c->back.run());
        item(m,53,Material.BARRIER,"&cClose",List.of(),c->p.closeInventory());
    }
    private void msg(Player p,String text){p.sendMessage(plugin.color("&8[&6Lumberjack&8] &r"+text));}
    void open(Player p){home(p,Target.of(p.getTargetBlockExact(6)));}
    private void home(Player p,Target t){
        Page m=page(p,t,"Lumberjack | Admin");
        item(m,10,Material.OAK_LOG,"&6Logging Nodes",List.of("&7Register or remove trees"),c->nodes(p,t,0));
        item(m,12,Material.STONECUTTER,"&6Workstations",List.of("&7Cutting and crafting stations"),c->stations(p,t,0));
        item(m,14,Material.GOLD_INGOT,"&6NPC Foreman",List.of("&7Citizens NPC and product prices"),c->npcs(p,t,0));
        item(m,16,Material.CRAFTING_TABLE,"&6Production Recipes",List.of("&7Inputs, outputs and processing"),c->numbers(p,t,"Recipes",recipes(),0,()->home(p,t)));
        item(m,28,Material.CLOCK,"&6Timing Difficulty",List.of("&7Defaults and per-stage rules"),c->timing(p,t));
        item(m,30,Material.CHEST,"&6Custom Items",List.of("&7Give one sample to yourself"),c->items(p,t));
        item(m,32,Material.COMPARATOR,"&6Settings",List.of("&7HUD, ItemsAdder, visuals, sales"),c->settings(p,t));
        item(m,34,Material.BOOK,"&6Diagnostics",List.of("&7Runtime counts and dependencies"),c->diagnostics(p,t));
        item(m,45,Material.SPYGLASS,"&eCaptured target",List.of(t==null?"&7None. Reopen /lumber while aiming.":"&7"+t.world()+" "+t.x()+" "+t.y()+" "+t.z()),null);
        item(m,53,Material.BARRIER,"&cClose",List.of(),c->p.closeInventory());
        show(p,m);
    }
    private void pager(Page m,int current,int total,Consumer<Integer> next){
        if(current>0)item(m,45,Material.ARROW,"&ePrevious",List.of(),c->next.accept(current-1));
        if(current<AdminConfig.lastPage(total,36))item(m,51,Material.ARROW,"&eNext",List.of(),c->next.accept(current+1));
    }
    private void nodes(Player p,Target t,int requested){
        List<TreeNode> rows=new ArrayList<>(plugin.nodes().all());
        int page=AdminConfig.clampPage(requested,rows.size(),36);
        Page m=page(p,t,"Lumberjack | Nodes "+(page+1));
        for(int i=0;i<36&&page*36+i<rows.size();i++){
            TreeNode node=rows.get(page*36+i);
            item(m,i,Material.OAK_LOG,"&6"+node.id(),List.of("&7"+node.worldName()+" "+node.x()+" "+node.y()+" "+node.z(),
                "&7Blocks: "+plugin.nodes().blockCount(node),"&cClick to remove (confirmation)"),c->confirm(p,t,"Remove "+node.id(),()->{
                    if(plugin.nodes().get(node.id())!=node){msg(p,"&cNode changed.");return;}
                    msg(p,plugin.nodes().remove(node.id())?"&aNode removed.":"&cRemove failed.");
                },()->nodes(p,t,page)));
        }
        item(m,47,Material.EMERALD,"&aRegister captured tree",List.of("&7Aim at log before /lumber","&7ID generated automatically"),c->{
            Block b=t==null?null:t.resolve(p);
            if(b==null||!Tag.LOGS.isTagged(b.getType())||plugin.nodes().getByBlock(b)!=null){msg(p,"&cInvalid or already registered tree. Reopen /lumber while aiming.");return;}
            String id=AdminConfig.nextId("tree",x->plugin.nodes().get(x)!=null);
            TreeNode node=plugin.nodes().create(id,b);
            msg(p,node==null?"&cNode could not be saved.":"&aRegistered "+id);
            nodes(p,t,page);
        });
        pager(m,page,rows.size(),n->nodes(p,t,n));nav(m,p,()->home(p,t));show(p,m);
    }
    private void stations(Player p,Target t,int requested){
        var rows=plugin.stations().all();int page=AdminConfig.clampPage(requested,rows.size(),36);
        Page m=page(p,t,"Lumberjack | Stations "+(page+1));
        for(int i=0;i<36&&page*36+i<rows.size();i++){
            var station=rows.get(page*36+i);
            item(m,i,station.material(),"&6"+station.id(),List.of("&7"+station.stage(),"&7"+station.position(),"&cClick to remove"),c->confirm(p,t,"Remove "+station.id(),()->{
                if(plugin.stations().get(station.id())!=station){msg(p,"&cStation changed.");return;}
                try{msg(p,plugin.stations().remove(station.id())?"&aStation removed.":"&cNot found.");}
                catch(java.io.IOException ex){msg(p,"&cSave failed.");plugin.getLogger().warning(ex.toString());}
            },()->stations(p,t,page)));
        }
        item(m,47,Material.EMERALD,"&aRegister captured station",List.of("&7Stonecutter or Fletching Table"),c->{
            Block b=t==null?null:t.resolve(p);
            if(b==null||StationRegistry.stageFor(b.getType())==null){msg(p,"&cAim at a supported station and reopen /lumber.");return;}
            String prefix=b.getType()==Material.STONECUTTER?"sawmill":"carpenter";
            String id=AdminConfig.nextId(prefix,x->plugin.stations().get(x)!=null);
            try{msg(p,plugin.stations().create(id,b)?"&aRegistered "+id:"&cDuplicate station.");}
            catch(java.io.IOException ex){msg(p,"&cSave failed.");plugin.getLogger().warning(ex.toString());}
            stations(p,t,page);
        });
        pager(m,page,rows.size(),n->stations(p,t,n));nav(m,p,()->home(p,t));show(p,m);
    }
    private void confirm(Player p,Target t,String title,Runnable yes,Runnable back){
        Page m=page(p,t,"Lumberjack | Confirm");
        item(m,13,Material.PAPER,"&e"+title,List.of("&7This changes persistent data."),null);
        item(m,21,Material.LIME_DYE,"&aConfirm",List.of(),c->{yes.run();back.run();});
        item(m,23,Material.RED_DYE,"&cCancel",List.of(),c->back.run());nav(m,p,back);show(p,m);
    }
    private void npcs(Player p,Target t,int requested){
        List<NPC> rows=new ArrayList<>();CitizensAPI.getNPCRegistry().forEach(rows::add);
        rows.sort(Comparator.comparingInt(NPC::getId));int page=AdminConfig.clampPage(requested,rows.size(),36);
        Page m=page(p,t,"Lumberjack | NPCs "+(page+1));
        for(int i=0;i<36&&page*36+i<rows.size();i++){
            NPC npc=rows.get(page*36+i);int id=npc.getId();
            boolean configured=plugin.getConfig().contains("npc-sell.npcs."+id);
            item(m,i,configured?Material.GOLD_INGOT:Material.PLAYER_HEAD,"&6#"+id+" "+npc.getName(),
                List.of(configured?"&aConfigured":"&7Not registered","&eClick to manage"),c->npc(p,t,id,page));
        }
        pager(m,page,rows.size(),n->npcs(p,t,n));nav(m,p,()->home(p,t));show(p,m);
    }
    private void npc(Player p,Target t,int id,int returnPage){
        if(CitizensAPI.getNPCRegistry().getById(id)==null){msg(p,"&cNPC missing.");npcs(p,t,returnPage);return;}
        String path="npc-sell.npcs."+id;
        var cfg=plugin.getConfig();var prices=ForemanPrices.read(cfg.getConfigurationSection("npc-sell.npcs"),id);
        Page m=page(p,t,"Lumberjack | Foreman #"+id);
        item(m,4,Material.EMERALD,"&aEnable Foreman menu",List.of("&7Only Wood Bark and Wooden Box are sold","&7New products disabled until priced"),c->{
            edit(p,y->AdminConfig.enableForeman(y,id));npc(p,t,id,returnPage);
        });
        for(int i=0;i<PlaytestSettings.SALE_PRODUCTS.size();i++){
            String product=PlaytestSettings.SALE_PRODUCTS.get(i);
            m.editors.add(19+i);
            BigDecimal value=prices==null?BigDecimal.ZERO:prices.prices().getOrDefault(product,BigDecimal.ZERO);
            item(m,19+i,Material.PAPER,"&6"+product,List.of("&7Price: &f"+value.toPlainString(),"&7Left/right: +/- 0.10","&7Shift: +/- 10","&7Zero disables sale"),c->{
                if(CitizensAPI.getNPCRegistry().getById(id)==null)return;
                edit(p,y->{
                    var current=ForemanPrices.read(y.getConfigurationSection("npc-sell.npcs"),id);
                    // Disabled NPC may still have configured prices; read temporarily without changing the enabled state.
                    boolean enabled=y.contains(path)&&y.getBoolean(path+".enabled",true);
                    AdminConfig.enableForeman(y,id);
                    current=ForemanPrices.read(y.getConfigurationSection("npc-sell.npcs"),id);
                    BigDecimal old=current.prices().getOrDefault(product,BigDecimal.ZERO);
                    y.set(path+".prices."+product,AdminConfig.adjustPrice(old,c.isLeftClick(),c.isShiftClick()).doubleValue());
                    y.set(path+".enabled",enabled);
                });npc(p,t,id,returnPage);
            });
        }
        item(m,40,Material.REDSTONE,"&eDisable NPC sales",List.of("&7Prices retained"),c->confirm(p,t,"Disable NPC #"+id,()->edit(p,y->{
            AdminConfig.enableForeman(y,id);y.set(path+".enabled",false);
        }),()->npc(p,t,id,returnPage)));
        nav(m,p,()->npcs(p,t,returnPage));show(p,m);
    }
    private record NumberSetting(String path,String name,int fallback,int min,int max,String inherited){}
    private NumberSetting n(String path,String label,int value,int min,int max){return new NumberSetting(path,label,value,min,max,null);}
    private List<NumberSetting> recipes(){return List.of(
        n("chopping.reward-amount","Logs per harvest",16,1,64),n("chopping.processing-seconds","Chop seconds",PlaytestSettings.CHOP,1,120),
        n("settings.node-cooldown-seconds","Tree cooldown seconds",30,1,86400),
        n("cutting.input-logs","Cutting input logs",16,1,2304),n("cutting.output-planks","Cutting planks",48,1,2304),
        n("cutting.output-bark","Cutting bark",3,1,2304),n("cutting.processing-seconds","Cutting seconds",PlaytestSettings.CUT,1,120),
        n("crafting.input-planks","Crafting planks",32,1,2304),n("crafting.output-boxes","Crafting boxes",2,1,2304),
        n("crafting.processing-seconds","Crafting seconds",PlaytestSettings.CRAFT,1,120));}
    private void timing(Player p,Target t){
        Page m=page(p,t,"Lumberjack | Timing");
        String[] groups={"defaults","chopping","cutting","crafting"};
        for(int i=0;i<groups.length;i++){
            String group=groups[i];
            item(m,10+i*2,Material.CLOCK,"&6"+group,List.of("&7Edit timing parameters"),c->numbers(p,t,"Timing "+group,timingRules(group),0,()->timing(p,t)));
        }
        nav(m,p,()->home(p,t));show(p,m);
    }
    private List<NumberSetting> timingRules(String group){
        String[] keys={"duration-seconds","hits-required","miss-tolerance","minimum-click-ticks","traverse-min-ticks","traverse-max-ticks","good-radius-cells","perfect-radius-cells"};
        int[] defaults={15,3,0,5,50,70,4,1},mins={1,1,0,1,10,10,1,0},maxs={120,20,10,40,120,120,10,9};
        List<NumberSetting> result=new ArrayList<>();
        for(int i=0;i<keys.length;i++)result.add(new NumberSetting("timing."+group+"."+keys[i],keys[i],defaults[i],mins[i],maxs[i],group.equals("defaults")?null:"timing.defaults."+keys[i]));
        return result;
    }
    private int value(org.bukkit.configuration.ConfigurationSection cfg,NumberSetting v){
        return cfg.getInt(v.path(),v.inherited()==null?v.fallback():cfg.getInt(v.inherited(),v.fallback()));
    }
    private void numbers(Player p,Target t,String title,List<NumberSetting> rows,int requested,Runnable back){
        int page=AdminConfig.clampPage(requested,rows.size(),36);Page m=page(p,t,"Lumberjack | "+title);
        for(int i=0;i<36&&page*36+i<rows.size();i++){
            NumberSetting v=rows.get(page*36+i);int current=value(plugin.getConfig(),v);
            m.editors.add(i);if(v.inherited()!=null)m.resetters.add(i);
            item(m,i,Material.PAPER,"&6"+v.name(),List.of("&7Value: &f"+current,"&7Range: "+v.min()+" - "+v.max(),"&7Left/right +/-1; shift +/-10",
                v.inherited()!=null?"&7Middle click: inherit defaults":"&7Applies to new jobs"),c->{
                edit(p,y->{
                    if(c==ClickType.MIDDLE&&v.inherited()!=null)y.set(v.path(),null);
                    else if(c.isLeftClick()||c.isRightClick()){
                        int delta=(c.isLeftClick()?1:-1)*(c.isShiftClick()?10:1);
                        y.set(v.path(),AdminConfig.adjust(value(y,v),v.min(),v.max(),delta));
                    }
                });numbers(p,t,title,rows,page,back);
            });
        }
        pager(m,page,rows.size(),x->numbers(p,t,title,rows,x,back));nav(m,p,back);show(p,m);
    }
    private void items(Player p,Target t){
        Page m=page(p,t,"Lumberjack | Items");
        for(int i=0;i<SalePlan.PRODUCTS.size();i++){
            String id=SalePlan.PRODUCTS.get(i);
            ItemStack stack=sample(id);
            item(m,10+i,stack.getType(),"&6"+id,List.of("&7Click to receive one sample"),c->{
                ItemStack output=sample(id);
                if(!ChoppingJob.fits(p.getInventory().getStorageContents(),output)){msg(p,"&cInventory full.");return;}
                p.getInventory().addItem(output);plugin.getLogger().info("ADMIN SAMPLE "+p.getUniqueId()+" "+id);msg(p,"&aSample granted.");
            });
        }
        nav(m,p,()->home(p,t));show(p,m);
    }
    private ItemStack sample(String id){
        return switch(id){
            case "pile_of_logs"->plugin.timber().createPile(1);case "wood_planks"->plugin.timber().createPlanks(1);
            case "wood_bark"->plugin.timber().createBark(1);case "wooden_box"->plugin.timber().createBox(1);
            default->plugin.timber().create(1);
        };
    }
    private void settings(Player p,Target t){
        Page m=page(p,t,"Lumberjack | Settings");
        String[] paths={"itemsadder.enabled","npc-sell.enabled","chop-range.enabled"};
        for(int i=0;i<paths.length;i++){
            String path=paths[i];boolean current=plugin.getConfig().getBoolean(path,true);
            item(m,10+i, current?Material.LIME_DYE:Material.GRAY_DYE,"&6"+path,List.of("&7"+current,"&eClick to toggle"),c->{
                edit(p,y->y.set(path,!y.getBoolean(path,true)));settings(p,t);
            });
        }
        item(m,16,Material.COMPASS,"&6HUD mode",List.of("&7"+plugin.getConfig().getString("hud.mode","custom"),"&cCustom requires installed pack"),c->{
            edit(p,y->y.set("hud.mode","custom".equalsIgnoreCase(y.getString("hud.mode","custom"))?"native":"custom"));settings(p,t);
        });
        item(m,30,Material.CLOCK,"&6Test mini-game",List.of("&7Reward-free preview"),c->tests(p,t));
        item(m,32,Material.REPEATER,"&6Reload plugin data",List.of("&7Cancels active production sessions"),c->confirm(p,t,"Reload plugin",()->msg(p,plugin.reloadPlugin()?"&aReloaded.":"&cReload failed."),()->home(p,t)));
        nav(m,p,()->home(p,t));show(p,m);
    }
    private void tests(Player p,Target t){
        Page m=page(p,t,"Lumberjack | Test");
        for(TimingEngine.Stage stage:TimingEngine.Stage.values())
            item(m,10+stage.ordinal()*2,Material.CLOCK,"&6"+stage,List.of("&7No rewards"),c->{p.closeInventory();plugin.timingPreview().start(p,stage);});
        nav(m,p,()->settings(p,t));show(p,m);
    }
    private void diagnostics(Player p,Target t){
        Page m=page(p,t,"Lumberjack | Diagnostics");
        var service=Bukkit.getServicesManager().getRegistration(Economy.class);
        item(m,13,Material.BOOK,"&6Runtime status",List.of("&7Version: "+plugin.getPluginMeta().getVersion(),
            "&7Nodes: "+plugin.nodes().size(),"&7Stations: "+plugin.stations().size(),"&7Timing sessions: "+plugin.timingPreview().size(),
            "&7Vault provider: "+(service==null?"Unavailable":service.getProvider().getName()),
            "&7ItemsAdder: "+Bukkit.getPluginManager().isPluginEnabled("ItemsAdder"),
            "&7HUD: "+plugin.getConfig().getString("hud.mode","custom")),null);
        nav(m,p,()->home(p,t));show(p,m);
    }
    private void edit(Player p,Consumer<YamlConfiguration> action){
        try{
            AdminConfig.edit(plugin.getDataFolder().toPath().resolve("config.yml"),action);
            plugin.reloadConfig();
            plugin.getLogger().info("ADMIN CONFIG updated by "+p.getUniqueId());
            msg(p,"&aSaved.");
        }catch(Exception ex){plugin.getLogger().warning("Admin config update failed: "+ex);msg(p,"&cSave failed; check console.");}
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false)
    public void click(InventoryClickEvent e){
        if(!(e.getView().getTopInventory().getHolder() instanceof Page m))return;
        e.setCancelled(true);
        if(!(e.getWhoClicked() instanceof Player p)||!m.owner.equals(p.getUniqueId())||open.get(m.owner)!=m||m.pending)return;
        if(!p.hasPermission(ADMIN)){plugin.getServer().getScheduler().runTask(plugin, () -> p.closeInventory());return;}
        ClickType click=e.getClick();
        if(click!=ClickType.LEFT&&click!=ClickType.RIGHT&&click!=ClickType.SHIFT_LEFT&&click!=ClickType.SHIFT_RIGHT&&click!=ClickType.MIDDLE)return;
        if(!m.editors.contains(e.getRawSlot())&&click!=ClickType.LEFT)return;
        if(click==ClickType.MIDDLE&&!m.resetters.contains(e.getRawSlot()))return;
        var action=m.actions.get(e.getRawSlot());if(action==null)return;m.pending=true;
        plugin.getServer().getScheduler().runTask(plugin,()->{
            try{
                if(!p.isOnline()||!p.hasPermission(ADMIN)||open.get(m.owner)!=m||p.getOpenInventory().getTopInventory().getHolder()!=m)return;
                action.accept(click);
            }catch(RuntimeException ex){plugin.getLogger().warning("Admin menu action failed: "+ex);msg(p,"&cAction failed; check console.");}
            finally{m.pending=false;}
        });
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false)
    public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Page)e.setCancelled(true);}
    @EventHandler public void close(InventoryCloseEvent e){
        if(e.getView().getTopInventory().getHolder() instanceof Page m)open.remove(m.owner,m);
    }
    @EventHandler public void quit(PlayerQuitEvent e){open.remove(e.getPlayer().getUniqueId());}
    void closeAll(){
        for(UUID id:new ArrayList<>(open.keySet())){
            Player p=Bukkit.getPlayer(id);if(p!=null&&p.getOpenInventory().getTopInventory().getHolder() instanceof Page)p.closeInventory();
        }
        open.clear();
    }
}
