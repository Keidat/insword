package saint;

import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.*;
import java.io.File;
import org.bukkit.configuration.file.YamlConfiguration;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.*;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

public final class Saint extends JavaPlugin implements Listener {
    private final Map<UUID,Combat> states = new HashMap<>();
    private final Set<ItemDisplay> letters = new HashSet<>();
    private NamespacedKey key;
    private Player letterOwner;
    private LivingEntity letterVictim;
    private boolean landed;

    // damage() dispatches the damage event synchronously. Respect parries and protection plugins.
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void observeLetter(EntityDamageByEntityEvent e) {
        if (e.getDamager()==letterOwner && e.getEntity()==letterVictim && e.getFinalDamage()>0)
            landed = true;
    }

    private boolean hitLetter(Player p, LivingEntity victim) {
        letterOwner = p;
        letterVictim = victim;
        landed = false;
        try {
            victim.damage(settings.getDouble("letter-damage"),p);
            return landed && !victim.isDead();
        } finally {
            letterOwner = null;
            letterVictim = null;
        }
    }
    private long tick;

    private YamlConfiguration settings;

    private boolean readSettings() {
        var next = new YamlConfiguration();
        try {
            next.load(new File(getDataFolder(),"config.yml"));
            check(next,"parry-ticks",1,200);
            check(next,"dash-distance",0.2,32);
            check(next,"letter-range",1,64);
            check(next,"dash-damage",0,Double.MAX_VALUE);
            check(next,"letter-damage",0,Double.MAX_VALUE);
            settings = next;
            return true;
        } catch (Exception ex) {
            getLogger().severe("config.yml 오류 " + ex.getMessage());
            return false;
        }
    }

    private static void check(YamlConfiguration config,String key,double min,double max) {
        double value = config.getDouble(key,Double.NaN);
        if (!(value>=min && value<=max) || (key.equals("parry-ticks") && !config.isInt(key)))
            throw new IllegalArgumentException(key+" = "+config.get(key));
    }

    public void onEnable() {
        saveDefaultConfig();
        if (!readSettings()) {
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        key = new NamespacedKey(this,"ingeom");
        getServer().getPluginManager().registerEvents(this,this);
        getServer().getScheduler().runTaskTimer(this, () -> {
            if (++tick % 4 != 0) return;
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (!holding(p)) continue;
                Combat c = state(p);
                c.refill(tick);
                p.sendActionBar(Component.text("集中 " + c.charges + "/2",NamedTextColor.AQUA)
                    .append(Component.text("        忍 " + c.patience + "/3",NamedTextColor.GOLD))
                    .append(Component.text(c.status(tick),NamedTextColor.LIGHT_PURPLE)));
            }
        },1,1);
    }

    public void onDisable() { letters.forEach(Entity::remove); }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length==1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("saint.reload")) sender.sendMessage("설정 변경 권한이 없습니다.");
            else sender.sendMessage(readSettings() ? "성인 설정을 다시 읽었습니다." : "설정 오류로 기존 값을 유지합니다. 서버 로그를 확인하세요.");
            return true;
        }
        if (args.length!=0 || !(sender instanceof Player p)) {
            sender.sendMessage("/ins (게임 내 지급) · /ins reload (설정 적용)");
            return true;
        }
        if (!p.hasPermission("saint.give")) {
            p.sendMessage("인검 지급 권한이 없습니다.");
            return true;
        }
        ItemStack sword = new ItemStack(Material.IRON_SWORD);
        sword.editMeta(m -> {
            m.displayName(Component.text("忍劍",NamedTextColor.GOLD));
            m.lore(List.of(Component.text("참을 인 자 세 번이면 살인도 면한다",NamedTextColor.GRAY),
                Component.empty(),
                Component.text("우클릭  이대도강  ·  10초",NamedTextColor.GOLD),
                Component.text("Shift + 우클릭  忍 모두 소모",NamedTextColor.GOLD),
                Component.text("Q  집중  ·  2회 충전",NamedTextColor.AQUA),
                Component.text("Shift + 좌클릭  명예결투  ·  20초",NamedTextColor.LIGHT_PURPLE)));
            m.setUnbreakable(true);
            var model = m.getCustomModelDataComponent();
            model.setStrings(List.of("saint:ingeom"));
            m.setCustomModelDataComponent(model);
            m.getPersistentDataContainer().set(key,PersistentDataType.BYTE,(byte)1);
        });
        if (!p.getInventory().addItem(sword).isEmpty()) p.sendMessage("인벤토리에 빈칸이 필요합니다.");
        return true;
    }

    private Combat state(Player p) { return states.computeIfAbsent(p.getUniqueId(), id -> new Combat()); }
    private boolean sword(ItemStack item) {
        return item.getType() == Material.IRON_SWORD && item.getPersistentDataContainer().has(key,PersistentDataType.BYTE);
    }
    private boolean holding(Player p) { return sword(p.getInventory().getItemInMainHand()); }

    @EventHandler public void quit(PlayerQuitEvent e) { clear(e.getPlayer()); }
    @EventHandler public void death(EntityDeathEvent e) { clear(e.getEntity()); }

    private void clear(Entity entity) {
        UUID id = entity.getUniqueId();
        states.remove(id);
        states.values().forEach(c -> c.unmark(id));
    }

    @EventHandler public void click(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        if (e.getHand()!=EquipmentSlot.HAND || !holding(p)) return;
        if (e.getAction().isRightClick()) {
            e.setCancelled(true);
            defend(p);
        } else if (e.getAction().isLeftClick() && p.isSneaking()) {
            e.setCancelled(true);
            invite(p);
        }
    }

    @EventHandler(ignoreCancelled=true) public void interact(PlayerInteractEntityEvent e) {
        if (e instanceof PlayerInteractAtEntityEvent || e.getHand()!=EquipmentSlot.HAND || !holding(e.getPlayer())) return;
        e.setCancelled(true);
        defend(e.getPlayer());
    }

    @EventHandler public void attack(PrePlayerAttackEntityEvent e) {
        Player p = e.getPlayer();
        if (holding(p) && p.isSneaking()) {
            e.setCancelled(true);
            invite(p);
        }
    }

    private void defend(Player p) {
        Combat c = state(p);
        if (!p.isSneaking()) {
            if (c.guard(tick,Math.clamp(settings.getInt("parry-ticks"),1,200)))
                p.playSound(p,Sound.ITEM_ARMOR_EQUIP_IRON,1,1.5f);
            else cooldown(p,c.guardReady);
            return;
        }
        Combat.Buff b = c.consume();
        if (b == null) { p.sendMessage("忍이 부족합니다."); return; }
        p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH,b.seconds()*20,b.strength()-1));
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED,b.seconds()*20,b.speed()-1));
        p.sendMessage(Component.text(b.name(),NamedTextColor.GOLD));
        p.getWorld().spawnParticle(Particle.CHERRY_LEAVES,p.getLocation().add(0,1,0),30,.5,.7,.5);
    }

    private void cooldown(Player p,long until) {
        p.sendActionBar(Component.text("재사용까지" + Combat.timer(until,tick),NamedTextColor.GRAY));
    }

    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void damage(EntityDamageByEntityEvent e) {
        Entity source = e.getDamager();
        if (source instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter)
            source = shooter;
        if (source instanceof Player p) {
            if (holding(p) && e.getCause()==EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK) {
                e.setCancelled(true);
                return;
            }
            Combat c = states.get(p.getUniqueId());
            if (c!=null && c.multiplier(e.getEntity().getUniqueId(),tick)>1)
                e.setDamage(e.getDamage()*1.5);
        }
        if (e.getEntity() instanceof Player p && holding(p) && e.getFinalDamage()>0 && state(p).block(tick)) {
            e.setCancelled(true);
            p.getWorld().playSound(p.getLocation(),Sound.ITEM_SHIELD_BLOCK,1,1.6f);
            p.getWorld().spawnParticle(Particle.CRIT,p.getEyeLocation(),18,.4,.3,.4,.2);
        }
    }

    private boolean enemy(Player p,Entity e) {
        if (!(e instanceof LivingEntity) || e==p || e instanceof ArmorStand || e.isDead() || e.isInvulnerable()) return false;
        if (e instanceof Player other && (!p.getWorld().getPVP() || other.getGameMode()==GameMode.SPECTATOR
                || other.getGameMode()==GameMode.CREATIVE || !p.canSee(other))) return false;
        var team = p.getScoreboard().getEntryTeam(p.getName());
        return team==null || team.allowFriendlyFire() || !team.hasEntity(e);
    }

    @EventHandler(ignoreCancelled=true) public void drop(PlayerDropItemEvent e) {
        Player p = e.getPlayer();
        if (!sword(e.getItemDrop().getItemStack())) return;
        e.setCancelled(true);
        Combat c = state(p);
        c.refill(tick);
        if (c.charges==0) { cooldown(p,c.recharge); return; }
        Vector dir = p.getLocation().getDirection().setY(0).normalize();
        Location start = p.getLocation();
        double distance = Math.clamp(settings.getDouble("dash-distance"),0,32);
        double travel = 0;
        for (double d=.2; d<=distance+.001; d+=.2) {
            Location next = start.clone().add(dir.clone().multiply(d));
            if (!next.getWorld().getWorldBorder().isInside(next) || p.wouldCollideUsing(p.getBoundingBox().shift(dir.clone().multiply(d)))) break;
            travel = d;
        }
        Location end = start.clone().add(dir.clone().multiply(travel));
        if (travel==0 || !p.teleport(end) || !p.getWorld().equals(end.getWorld())
                || p.getLocation().distanceSquared(end)>.01) return;
        c.dash(tick);
        World w = start.getWorld();
        w.playSound(start,Sound.ENTITY_PLAYER_ATTACK_SWEEP,1,1.4f);
        Set<UUID> hit = new HashSet<>();
        for (double d=0; d<=travel+.001; d+=.2) {
            Location point = start.clone().add(dir.clone().multiply(d)).add(0,1,0);
            w.spawnParticle(Particle.END_ROD,point,1,0,0,0,0);
            for (LivingEntity victim : w.getNearbyLivingEntities(point,.65,1,.65)) {
                if (enemy(p,victim) && !hit.contains(victim.getUniqueId()) && victim.hasLineOfSight(point)) {
                    hit.add(victim.getUniqueId());
                    victim.damage(settings.getDouble("dash-damage"),p);
                }
            }
        }
    }

    private void invite(Player p) {
        Combat c = state(p);
        if (tick<c.letterReady) { cooldown(p,c.letterReady); return; }
        c.letterReady = tick+400;
        Location pos = p.getEyeLocation();
        Vector dir = pos.getDirection();
        World world = pos.getWorld();
        ItemDisplay paper = world.spawn(pos,ItemDisplay.class, item -> {
            item.setPersistent(false);
            item.setItemStack(new ItemStack(Material.PAPER));
            item.setBillboard(Display.Billboard.CENTER);
            item.setTeleportDuration(1);
        });
        letters.add(paper);
        new BukkitRunnable() {
            double left = Math.clamp(settings.getDouble("letter-range"),1,64);
            void finish() { cancel(); letters.remove(paper); paper.remove(); }
            public void run() {
                if (!paper.isValid() || states.get(p.getUniqueId())!=c || p.getWorld()!=world) { finish(); return; }
                double step = Math.min(left,1.5);
                var result = world.rayTrace(pos,dir,step,FluidCollisionMode.NEVER,true,.15,e -> enemy(p,e));
                if (result!=null) {
                    finish();
                    if (result.getHitEntity() instanceof LivingEntity victim) {
                        if (!hitLetter(p,victim)) return;
                        victim.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,60,1));
                        world.spawnParticle(Particle.CHERRY_LEAVES,victim.getEyeLocation(),14,.35,.25,.35);
                        if (victim instanceof Player opponent)
                            opponent.sendMessage(Component.text(p.getName()+" 님의 명예결투 대상이 되었습니다. 15초간 상대의 피해 1.5배",NamedTextColor.LIGHT_PURPLE));
                        c.target = victim.getUniqueId();
                        c.markEnd = tick+300;
                        p.sendMessage(Component.text("名譽決鬪  ·  ").append(victim.name()));
                        world.playSound(victim.getLocation(),Sound.ITEM_BOOK_PAGE_TURN,1,1);
                    }
                    return;
                }
                pos.add(dir.clone().multiply(step));
                paper.teleport(pos);
                if ((left-=step)<=0) finish();
            }
        }.runTaskTimer(this,1,1);
    }
}
