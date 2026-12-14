package id.cdr.vephilimlumberjack;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;

/** Shared Paper adapter for preview and registered production sessions. */
final class TimingPreview implements Listener {
    private final CdrVephilimLumberjack plugin;
    private final Map<UUID, Preview> active = new HashMap<>();
    private final Map<UUID, Long> guard = new HashMap<>();
    private long tick;
    private final CustomHud customHud;
    private final FreezeLock freeze;
    TimingPreview(CdrVephilimLumberjack plugin) { this.plugin = plugin; this.customHud = new CustomHud(plugin); this.freeze=new FreezeLock(plugin); }
    int size() { return active.size(); }

    void start(Player player, TimingEngine.Stage stage) {
        start(player, stage, null);
    }
    void startChopping(Player player, ChoppingJob job) {
        start(player, TimingEngine.Stage.CHOPPING, job);
    }
    void startStation(Player player, StationJob job) {
        start(player, job.stage(), job);
    }
    private void start(Player player, TimingEngine.Stage stage, ProductionJob job) {
        if(player.isInsideVehicle()){player.sendActionBar(Component.text("Dismount before working.",NamedTextColor.RED));return;}
        stop(player, null);
        plugin.sessions().cancel(player.getUniqueId());
        String prefix = "timing." + stage.name().toLowerCase(java.util.Locale.ROOT) + ".";
        int duration = setting(prefix, "duration-seconds", 15, 1, 120) * 20;
        int min = setting(prefix, "traverse-min-ticks", PlaytestSettings.MIN_TRAVERSE, 10, 120);
        int max = Math.max(min, setting(prefix, "traverse-max-ticks", PlaytestSettings.MAX_TRAVERSE, 10, 120));
        int good = setting(prefix, "good-radius-cells", 4, 1, 10);
        int perfect = Math.min(good - 1, setting(prefix, "perfect-radius-cells", 1, 0, 9));
        var rules = new TimingEngine.Rules(duration, setting(prefix, "hits-required", 3, 1, 20),
                setting(prefix, "miss-tolerance", 0, 0, 10), setting(prefix, "minimum-click-ticks", 5, 1, 40),
                min, max, good, perfect);
        Preview p = new Preview(new TimingEngine(stage, rules, new Random(), tick), player.getLocation(), job);
        try{
            freeze.apply(player);
            active.put(player.getUniqueId(),p);
            render(player,p);
        }catch(RuntimeException ex){
            active.remove(player.getUniqueId());freeze.release(player);
            plugin.getLogger().log(java.util.logging.Level.SEVERE,"Cannot start frozen session",ex);
            player.sendActionBar(Component.text("Cannot start session. Contact staff.",NamedTextColor.RED));
        }
    }
    private int setting(String prefix, String key, int fallback, int min, int max) {
        int value = plugin.getConfig().getInt(prefix + key, plugin.getConfig().getInt("timing.defaults." + key, fallback));
        return Math.max(min, Math.min(max, value));
    }
    boolean blocksLegacy(UUID id) { return active.containsKey(id) || guard.getOrDefault(id, -1L) >= tick; }
    private boolean valid(Player player, Preview p) {
        Location current = player.getLocation();
        return !player.isDead() && player.isOnline() && !player.isInsideVehicle() && (p.job == null || ProductionEligibility.allows(player.getGameMode())) && current.getWorld().equals(p.origin.getWorld())
                && current.distanceSquared(p.origin) <= 0.09;
    }
    void tick() {
        tick++;
        guard.entrySet().removeIf(e -> e.getValue() < tick);
        for (UUID id : new ArrayList<>(active.keySet())) {
            Player player = Bukkit.getPlayer(id);
            Preview p = active.get(id);
            if (player == null || !player.isOnline()) { active.remove(id); continue; }
            if (p == null) continue;
            try {
            if (!valid(player, p)) { stop(player, "CANCELLED — movement"); continue; }
            if (p.job != null) {
                String invalid = p.job.invalid(player);
                if (invalid != null) { stop(player, "CANCELLED — " + invalid); continue; }
            }
            if (p.processing != null) {
                if (p.processing.claim(tick)) {
                    active.remove(id);
                    freeze.release(player);
                    guard.put(id, tick + 2);
                    String failure = p.job.complete(player);
                    String message = failure == null ? p.job.completionMessage() : "CANCELLED — " + failure;
                    if (customHud.enabled(player)) customHud.result(player, p.engine.stage(), failure == null ? "COMPLETE" : "", message, failure == null);
                    else player.sendActionBar(Component.text(message, failure == null ? NamedTextColor.GREEN : NamedTextColor.RED));
                    continue;
                }
                if (tick % 10 == 0) p.job.effect(player);
                int percent=p.processing.percent(tick);
                if(percent!=p.lastRenderedPercent||tick%20==0){renderProcessing(player,p);p.lastRenderedPercent=percent;}
                continue;
            }
            p.engine.advance(tick);
            if (p.engine.status() != TimingEngine.Status.ACTIVE) { finish(player, p); continue; }
            render(player, p);
            } catch(RuntimeException ex) {
                active.remove(id);freeze.release(player);guard.put(id,tick+2);
                plugin.getLogger().log(java.util.logging.Level.SEVERE,"Production session aborted for "+id+"; no automatic retry",ex);
                player.sendActionBar(Component.text("Session aborted. Contact staff.",NamedTextColor.RED));
            }
        }
    }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void interact(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        UUID id = player.getUniqueId();
        if (!blocksLegacy(id)) return;
        event.setCancelled(true);
        if (event.getHand() != null && event.getHand() != EquipmentSlot.HAND) return;
        Preview p = active.get(id);
        if (p == null || p.processing != null) return;
        if (event.getAction() != Action.LEFT_CLICK_AIR && event.getAction() != Action.LEFT_CLICK_BLOCK) return;
        if (!valid(player, p)) { stop(player, "CANCELLED — movement"); return; }
        if (p.job != null) {
            String invalid = p.job.invalid(player);
            if (invalid != null) { stop(player, "CANCELLED — " + invalid); return; }
        }
        TimingEngine.Result result = p.engine.click(tick);
        if (result == TimingEngine.Result.WAIT || result == TimingEngine.Result.FINISHED) return;
        p.feedback = result.name();
        p.feedbackUntil = tick + 12;
        if (p.engine.status() != TimingEngine.Status.ACTIVE) { finish(player, p); return; }
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.6f,
                result == TimingEngine.Result.PERFECT ? 1.8f : result == TimingEngine.Result.MISS ? 0.5f : 1.2f);
        render(player, p);
    }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void breakBlock(BlockBreakEvent event) {
        if (blocksLegacy(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void interactEntity(PlayerInteractEntityEvent event) {
        if (blocksLegacy(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void attack(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player && blocksLegacy(player.getUniqueId())) event.setCancelled(true);
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void damage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && active.containsKey(player.getUniqueId())
                && event.getFinalDamage() > 0) stop(player, "CANCELLED — damage");
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void teleport(PlayerTeleportEvent event) {
        if (active.containsKey(event.getPlayer().getUniqueId())) stop(event.getPlayer(), "CANCELLED — teleport");
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false)
    public void move(org.bukkit.event.player.PlayerMoveEvent event){
        if(event instanceof PlayerTeleportEvent)return;
        Preview p=active.get(event.getPlayer().getUniqueId());
        Location to=event.getTo();
        if(p==null||to==null)return;
        if(!to.getWorld().equals(p.origin.getWorld())){stop(event.getPlayer(),"CANCELLED — world change");return;}
        // Cancel translation; pure camera rotation remains available.
        if(to.distanceSquared(event.getFrom())>0.000001)event.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false)
    public void jump(com.destroystokyo.paper.event.player.PlayerJumpEvent event){
        if(active.containsKey(event.getPlayer().getUniqueId()))event.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=false)
    public void velocity(org.bukkit.event.player.PlayerVelocityEvent event){
        if(active.containsKey(event.getPlayer().getUniqueId()))event.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void gameMode(org.bukkit.event.player.PlayerGameModeChangeEvent event){
        Preview p=active.get(event.getPlayer().getUniqueId());
        if(p!=null&&p.job!=null&&!ProductionEligibility.allows(event.getNewGameMode()))stop(event.getPlayer(),"CANCELLED — game mode");
    }
    @EventHandler public void death(PlayerDeathEvent event) { stop(event.getEntity(), null); }
    @EventHandler public void quit(PlayerQuitEvent event) {
        active.remove(event.getPlayer().getUniqueId());
        freeze.release(event.getPlayer());
        guard.remove(event.getPlayer().getUniqueId());
    }
    void stop(Player player, String reason) {
        UUID id = player.getUniqueId();
        Preview p = active.remove(id);
        freeze.release(player);
        if (p == null) return;
        p.engine.cancel();
        if (p.processing != null) p.processing.cancel();
        guard.put(id, tick + 2);
        player.sendActionBar(reason == null ? Component.empty() : Component.text(reason, NamedTextColor.RED));
    }
    void clear() {
        for (UUID id : new ArrayList<>(active.keySet())) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) stop(player, null);
        }
        active.clear();
        guard.clear();
    }
    private void finish(Player player, Preview p) {
        if (p.job != null && p.engine.status() == TimingEngine.Status.SUCCESS) {
            p.processing = new ProcessingGate(tick, p.job.durationTicks());
            renderProcessing(player, p);
            return;
        }
        UUID id = player.getUniqueId();
        if (active.remove(id) == null) return;
        freeze.release(player);
        guard.put(id, tick + 2);
        boolean success = p.engine.status() == TimingEngine.Status.SUCCESS;
        String reason = success ? "COMPLETE!" : p.engine.frame(tick).remainingTicks() == 0 ? "TIMEOUT!" : "MISS — FAILED!";
        String message = p.engine.stage().name() + " " + reason + (p.job == null ? " | TEST ONLY" : "");
        if (customHud.enabled(player)) customHud.result(player, p.engine.stage(), success ? "COMPLETE" : reason.startsWith("MISS") ? "MISS" : "", message, success);
        else player.sendActionBar(Component.text(message, success ? NamedTextColor.GREEN : NamedTextColor.RED));
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.7f, success ? 1.8f : 0.5f);
    }
    private void render(Player player, Preview p) {
        TimingEngine.Frame f = p.engine.frame(tick);
        if (customHud.enabled(player)) {
            customHud.timing(player, p.engine.stage(), f, p.engine.rules().hitsRequired(), p.feedbackUntil > tick ? p.feedback : "");
            return;
        }
        Component bar = Component.text(p.engine.stage().name() + " " + ((f.remainingTicks() + 19) / 20) + "s ", NamedTextColor.GOLD);
        for (int i = 0; i < TimingEngine.CELLS; i++) {
            int d = Math.abs(i - f.target());
            NamedTextColor color = d <= f.perfectRadius() ? NamedTextColor.AQUA
                    : d <= f.goodRadius() ? NamedTextColor.BLUE : NamedTextColor.DARK_GRAY;
            bar = bar.append(Component.text(i == f.pointer() ? "|" : "■", i == f.pointer() ? NamedTextColor.WHITE : color));
        }
        bar = bar.append(Component.text(" " + f.hits() + "/" + p.engine.rules().hitsRequired(), NamedTextColor.WHITE));
        if (p.feedbackUntil > tick) bar = bar.append(Component.text(" " + p.feedback,
                p.feedback.equals("MISS") ? NamedTextColor.RED : NamedTextColor.GREEN));
        player.sendActionBar(bar);
    }
    private void renderProcessing(Player player, Preview p) {
        int percent = p.processing.percent(tick);
        if (customHud.enabled(player)) {
            customHud.processing(player, p.engine.stage(), percent);
            return;
        }
        Component bar = Component.text(p.job.processingLabel(), NamedTextColor.GOLD);
        for (int i = 0; i < 20; i++) bar = bar.append(Component.text("■",
                i < percent / 5 ? NamedTextColor.BLUE : NamedTextColor.DARK_GRAY));
        player.sendActionBar(bar.append(Component.text(" " + percent + "% | Working...", NamedTextColor.WHITE)));
    }
    private static final class Preview {
        final TimingEngine engine;
        final Location origin;
        final ProductionJob job;
        ProcessingGate processing;
        int lastRenderedPercent=-1;
        long feedbackUntil;
        String feedback = "";
        Preview(TimingEngine engine, Location origin, ProductionJob job) { this.engine = engine; this.origin = origin; this.job = job; }
    }
}
