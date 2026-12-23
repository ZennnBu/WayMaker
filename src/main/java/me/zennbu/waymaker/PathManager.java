package me.zennbu.waymaker;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;\nimport org.bukkit.event.Listener;\nimport org.bukkit.event.EventHandler;\nimport org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;

import java.util.*;

public final class PathManager implements Listener {
    private final WayMakerPlugin plugin;
    private final Map<UUID, Location> first = new HashMap<>(), second = new HashMap<>();
    private final Map<UUID, Integer> widths = new HashMap<>(), curves = new HashMap<>();
    private final Map<UUID, Integer> shapes = new HashMap<>();
    private final Map<UUID, Material> materials = new HashMap<>();
    private final Map<UUID, Boolean> decor = new HashMap<>(), lights = new HashMap<>(), bridges = new HashMap<>(), avoidTrees = new HashMap<>(), shuffle = new HashMap<>();
    private final Map<UUID, Deque<LinkedHashMap<Block, BlockState>>> undo = new HashMap<>();
    private final Map<UUID, Deque<LinkedHashMap<Block, BlockState>>> redo = new HashMap<>();
    private final Map<UUID, Boolean> borders = new HashMap<>();
    private final Map<UUID, Integer> materialPatterns = new HashMap<>(), decorationStyles = new HashMap<>(), bridgeStyles = new HashMap<>();
    public boolean isBorders(Player p) { return borders.getOrDefault(p.getUniqueId(), false); }
    public void toggleBorders(Player p) { borders.put(p.getUniqueId(), !isBorders(p)); }
    public int getMaterialPattern(Player p) { return materialPatterns.getOrDefault(p.getUniqueId(), 0); }
    public String materialPatternName(Player p) { return new String[]{"Solid", "Stone Mix", "Mossy Mix", "Checker"}[getMaterialPattern(p)]; }
    public void cycleMaterialPattern(Player p) { materialPatterns.put(p.getUniqueId(), (getMaterialPattern(p)+1)%4); }
    public int getDecorationStyle(Player p) { return decorationStyles.getOrDefault(p.getUniqueId(), 0); }
    public String decorationStyleName(Player p) { return new String[]{"Flowers", "Fences", "Garden"}[getDecorationStyle(p)]; }
    public void cycleDecorationStyle(Player p) { decorationStyles.put(p.getUniqueId(), (getDecorationStyle(p)+1)%3); }
    public int getBridgeStyle(Player p) { return bridgeStyles.getOrDefault(p.getUniqueId(), 0); }
    public String bridgeStyleName(Player p) { return new String[]{"Stone", "Wood", "Nether"}[getBridgeStyle(p)]; }
    public void cycleBridgeStyle(Player p) { bridgeStyles.put(p.getUniqueId(), (getBridgeStyle(p)+1)%3); }

    public PathManager(WayMakerPlugin plugin) { this.plugin = plugin; }
    public void setFirst(Player p, Location l) { first.put(p.getUniqueId(), l.clone()); }
    public void setSecond(Player p, Location l) { second.put(p.getUniqueId(), l.clone()); }
    public Location getFirst(Player p) { return first.get(p.getUniqueId()); }
    public Location getSecond(Player p) { return second.get(p.getUniqueId()); }
    public int getWidth(Player p) { return widths.getOrDefault(p.getUniqueId(), Math.max(1, plugin.getConfig().getInt("settings.default-width", 3))); }
    public void changeWidth(Player p, int n) { widths.put(p.getUniqueId(), Math.max(1, Math.min(Math.max(1, plugin.getConfig().getInt("settings.max-width", 15)), getWidth(p) + n))); }
    public Material getMaterial(Player p) { return materials.getOrDefault(p.getUniqueId(), configuredMaterial()); }
    public int getCurve(Player p) { return curves.getOrDefault(p.getUniqueId(), 0); }
    public int getShape(Player p) { return shapes.getOrDefault(p.getUniqueId(), 0); }
    public void cycleShape(Player p) { shapes.put(p.getUniqueId(), (getShape(p)+1)%3); }
    public String shapeName(Player p) { return new String[]{"Straight","Zigzag","Circle"}[getShape(p)]; }
    public void applyPreset(Player p) {
        Material[] preset={Material.STONE_BRICKS,Material.SANDSTONE,Material.MOSSY_COBBLESTONE,Material.NETHER_BRICKS};
        int n=(getPreset(p)+1)%4; presets.put(p.getUniqueId(),n); materials.put(p.getUniqueId(),preset[n]);
        decor.put(p.getUniqueId(),n==2); lights.put(p.getUniqueId(),n==0||n==3); shuffle.put(p.getUniqueId(),n==2);
    }
    private final Map<UUID,Integer> presets=new HashMap<>();
    public String presetName(Player p) { return new String[]{"Medieval","Desert","Nature","Nether"}[getPreset(p)]; }
    private int getPreset(Player p) { return presets.getOrDefault(p.getUniqueId(),0); }
    public void saveDesign(Player p) {
        if(!hasSelection(p)){plugin.send(p,"need-both");return;}
        File file=new File(plugin.getDataFolder(),"designs.yml"); YamlConfiguration y=YamlConfiguration.loadConfiguration(file); String id=p.getUniqueId().toString();
        y.set(id+".world",getFirst(p).getWorld().getName()); y.set(id+".x1",getFirst(p).getBlockX()); y.set(id+".y1",getFirst(p).getBlockY()); y.set(id+".z1",getFirst(p).getBlockZ());
        y.set(id+".x2",getSecond(p).getBlockX()); y.set(id+".y2",getSecond(p).getBlockY()); y.set(id+".z2",getSecond(p).getBlockZ()); y.set(id+".width",getWidth(p)); y.set(id+".material",getMaterial(p).name()); y.set(id+".shape",getShape(p));
        try { y.save(file); plugin.send(p,"design-saved"); } catch(Exception ex) { plugin.send(p,"design-error"); }
    }
    public void loadDesign(Player p) {
        File file=new File(plugin.getDataFolder(),"designs.yml"); if(!file.exists()){plugin.send(p,"design-missing");return;}
        YamlConfiguration y=YamlConfiguration.loadConfiguration(file); String id=p.getUniqueId().toString(); String world=y.getString(id+".world");
        if(world==null||plugin.getServer().getWorld(world)==null){plugin.send(p,"design-missing");return;}
        World w=plugin.getServer().getWorld(world); setFirst(p,new Location(w,y.getInt(id+".x1"),y.getInt(id+".y1"),y.getInt(id+".z1"))); setSecond(p,new Location(w,y.getInt(id+".x2"),y.getInt(id+".y2"),y.getInt(id+".z2")));
        widths.put(p.getUniqueId(),Math.max(1,Math.min(15,y.getInt(id+".width",3)))); Material m=Material.matchMaterial(y.getString(id+".material","STONE_BRICKS")); if(m!=null&&m.isBlock())materials.put(p.getUniqueId(),m); shapes.put(p.getUniqueId(),Math.max(0,Math.min(2,y.getInt(id+".shape",0)))); plugin.send(p,"design-loaded");
    }
    public boolean isDecor(Player p) { return decor.getOrDefault(p.getUniqueId(), false); }
    public boolean isLights(Player p) { return lights.getOrDefault(p.getUniqueId(), false); }
    public boolean isBridge(Player p) { return bridges.getOrDefault(p.getUniqueId(), true); }
    public boolean isAvoidTrees(Player p) { return avoidTrees.getOrDefault(p.getUniqueId(), true); }
    public boolean isShuffle(Player p) { return shuffle.getOrDefault(p.getUniqueId(), false); }
    public void cycleCurve(Player p) { curves.put(p.getUniqueId(), (getCurve(p) + 1) % 4); }
    public void toggleDecor(Player p) { decor.put(p.getUniqueId(), !isDecor(p)); }
    public void toggleLights(Player p) { lights.put(p.getUniqueId(), !isLights(p)); }
    public void toggleBridge(Player p) { bridges.put(p.getUniqueId(), !isBridge(p)); }
    public void toggleAvoidTrees(Player p) { avoidTrees.put(p.getUniqueId(), !isAvoidTrees(p)); }
    public void toggleShuffle(Player p) { shuffle.put(p.getUniqueId(), !isShuffle(p)); }

    public void cycleMaterial(Player p) {
        Material[] choices = {Material.STONE_BRICKS, Material.COBBLESTONE, Material.MOSSY_COBBLESTONE,
                Material.MUD_BRICKS, Material.DEEPSLATE_BRICKS, Material.SANDSTONE, Material.OAK_PLANKS,
                Material.BRICKS, Material.POLISHED_ANDESITE};
        int index = 0;
        for (int i = 0; i < choices.length; i++) if (choices[i] == getMaterial(p)) index = i;
        materials.put(p.getUniqueId(), choices[(index + 1) % choices.length]);
    }

    private Material configuredMaterial() {
        Material m = Material.matchMaterial(plugin.getConfig().getString("settings.path-material", "STONE_BRICKS"));
        return m == null || !m.isBlock() ? Material.STONE_BRICKS : m;
    }
    public boolean hasSelection(Player p) {
        return getFirst(p) != null && getSecond(p) != null && getFirst(p).getWorld().equals(getSecond(p).getWorld());
    }

    private double[] point(Location a, Location b, int i, int steps, int curve, int shape) {
        double t = steps == 0 ? 0 : (double)i / steps;
        double dx = b.getBlockX() - a.getBlockX(), dz = b.getBlockZ() - a.getBlockZ();
        double bend = switch (curve) { case 1 -> 2.0; case 2 -> 5.0; case 3 -> -4.0; default -> 0.0; };
        double length = Math.max(1.0, Math.sqrt(dx * dx + dz * dz));
        double offset = Math.sin(t * Math.PI) * bend;
        if(shape==1) offset += Math.sin(t*Math.PI*8)*2.0;
        if(shape==2) { double angle=t*Math.PI*2; double radius=Math.max(3.0,length/2.0); return new double[]{(a.getBlockX()+b.getBlockX())/2.0+Math.cos(angle)*radius,(a.getBlockZ()+b.getBlockZ())/2.0+Math.sin(angle)*radius}; }

        return new double[]{a.getBlockX() + dx*t - (dz/length)*offset, a.getBlockZ() + dz*t + (dx/length)*offset};
    }

    public void preview(Player p) {
        if (!hasSelection(p)) { plugin.send(p, "need-both"); return; }
        Location a=getFirst(p), b=getSecond(p);
        int steps=Math.max(Math.abs(a.getBlockX()-b.getBlockX()), Math.abs(a.getBlockZ()-b.getBlockZ()));
        int samples=Math.min(steps, Math.max(2, plugin.getConfig().getInt("settings.preview-points", 160)));
        Particle particle;
        try { particle=Particle.valueOf(plugin.getConfig().getString("settings.preview-particle","HAPPY_VILLAGER")); }
        catch (IllegalArgumentException ex) { particle=Particle.HAPPY_VILLAGER; }
        for(int i=0;i<=samples;i++){
            double[] q=point(a,b,i,samples,getCurve(p),getShape(p));
            int x=(int)Math.round(q[0]), z=(int)Math.round(q[1]);
            int y=a.getWorld().getHighestBlockYAt(x,z)+1+(int)Math.round((double)(b.getBlockY()-a.getBlockY())*i/Math.max(1,samples));
            for(int off=0;off<getWidth(p);off++) {
                double side=off-(getWidth(p)-1)/2.0;
                int px=x+(int)Math.round(-((b.getBlockZ()-a.getBlockZ())/Math.max(1.0,Math.hypot(b.getBlockX()-a.getBlockX(),b.getBlockZ()-a.getBlockZ())))*side);
                int pz=z+(int)Math.round(((b.getBlockX()-a.getBlockX())/Math.max(1.0,Math.hypot(b.getBlockX()-a.getBlockX(),b.getBlockZ()-a.getBlockZ())))*side);
                p.spawnParticle(particle,px+0.5,y+0.2,pz+0.5,1,0.05,0.03,0.05,0);
            }
        }
        p.sendMessage(plugin.color("&6&lWayMaker &8» &aPath preview displayed."));
    }

    private static final class BuildLimitReached extends RuntimeException { }

    private void set(Map<Block,BlockState> changes, Block block, Material type, int limit) {
        if (!changes.containsKey(block) && changes.size() >= limit) throw new BuildLimitReached();
        changes.putIfAbsent(block, block.getState());
        block.setType(type, false);
    }

    private void restore(Map<Block,BlockState> changes) {
        List<BlockState> states = new ArrayList<>(changes.values());
        Collections.reverse(states);
        for (BlockState state : states) state.update(true, false);
    }

    private boolean nearTree(World w, int x, int y, int z) {
        for(int dx=-1;dx<=1;dx++) for(int dz=-1;dz<=1;dz++) for(int dy=0;dy<=4;dy++) {
            Material m=w.getBlockAt(x+dx,y+dy,z+dz).getType();
            if(m.name().endsWith("_LOG") || m.name().endsWith("_WOOD") || m.name().endsWith("_LEAVES")) return true;
        }
        return false;
    }

    private static final class BuildSession {
        final Player player;
        final Location first;
        final Location second;
        final World world;
        final int steps, width, dx, dz, maxChanges;
        final LinkedHashMap<Block,BlockState> changes = new LinkedHashMap<>();
        final Random random = new Random();
        final Material base;
        final Material[] pattern;
        org.bukkit.scheduler.BukkitTask task;
        int currentStep = 0;
        int lastProgress = -10;
        BuildSession(Player player, Location first, Location second, int steps, int width, int maxChanges, Material base, Material[] pattern) {
            this.player=player; this.first=first.clone(); this.second=second.clone(); this.world=first.getWorld();
            this.steps=steps; this.width=width; this.maxChanges=maxChanges;
            this.dx=second.getBlockX()-first.getBlockX(); this.dz=second.getBlockZ()-first.getBlockZ();
            this.base=base; this.pattern=pattern;
        }
    }
    private final Map<UUID,BuildSession> activeBuilds = new HashMap<>();

    public boolean isBuilding(Player p) { return activeBuilds.containsKey(p.getUniqueId()); }

    public void build(Player p) {
        if (!plugin.allowed(p, "waymaker.build")) return;
        if (isBuilding(p)) { plugin.send(p, "already-building"); return; }
        if(!hasSelection(p)){plugin.send(p,"need-both");return;}
        Location a=getFirst(p), b=getSecond(p); World w=a.getWorld();
        List<String> blockedWorlds = plugin.getConfig().getStringList("settings.disabled-worlds");
        if (blockedWorlds.stream().anyMatch(name -> name.equalsIgnoreCase(w.getName()))) { plugin.send(p, "world-disabled"); return; }
        int maxDistance = Math.max(1, plugin.getConfig().getInt("settings.max-selection-distance", 256));
        if (a.distanceSquared(b) > (double) maxDistance * maxDistance) { plugin.send(p, "selection-too-far"); return; }
        int dx=b.getBlockX()-a.getBlockX(), dz=b.getBlockZ()-a.getBlockZ();
        int steps=Math.max(Math.abs(dx),Math.abs(dz)), width=getWidth(p);
        long estimate=(long)(steps+1)*width;
        int maxChanges=Math.max(1,plugin.getConfig().getInt("settings.max-build-blocks",12000));
        if(estimate>maxChanges){plugin.send(p,"too-large");return;}
        Material base=getMaterial(p);
        Material[][] patterns={
            {base},
            {Material.STONE_BRICKS,Material.COBBLESTONE,Material.ANDESITE,Material.POLISHED_ANDESITE},
            {Material.MOSSY_COBBLESTONE,Material.MOSSY_STONE_BRICKS,Material.COBBLESTONE,Material.STONE_BRICKS},
            {Material.STONE_BRICKS,Material.POLISHED_ANDESITE}
        };
        BuildSession session=new BuildSession(p,a,b,steps,width,maxChanges,base,patterns[getMaterialPattern(p)]);
        activeBuilds.put(p.getUniqueId(),session);
        plugin.send(p,"build-started");
        int stepsPerTick=Math.max(1,Math.min(8,plugin.getConfig().getInt("settings.build-steps-per-tick",2)));
        session.task=plugin.getServer().getScheduler().runTaskTimer(plugin,()->{
            if (!p.isOnline() || activeBuilds.get(p.getUniqueId()) != session) {
                rollback(session);
                return;
            }
            try {
                int processed=0;
                while(processed<stepsPerTick && session.currentStep<=session.steps) {
                    buildStep(p,session,session.currentStep);
                    session.currentStep++;
                    processed++;
                }
                int progress=session.steps==0?100:(int)Math.floor((session.currentStep*100.0)/(session.steps+1));
                progress=Math.min(100,progress);
                if(progress>=session.lastProgress+10 && progress<100) {
                    session.lastProgress=progress-(progress%10);
                    p.sendMessage(plugin.color("&6&lWayMaker &8» &eBuilding: &f"+progress+"%"));
                }
                if(session.currentStep>session.steps) finish(session);
            } catch(BuildLimitReached ex) {
                rollback(session);
                plugin.send(p,"too-large");
            } catch(Throwable ex) {
                plugin.getLogger().severe("Build failed for "+p.getName()+": "+ex.getMessage());
                rollback(session);
                plugin.send(p,"build-failed");
            }
        },1L,1L);
    }

    private void buildStep(Player p, BuildSession s, int i) {
        double[] q=point(s.first,s.second,i,s.steps,getCurve(p),getShape(p));
        int cx=(int)Math.round(q[0]), cz=(int)Math.round(q[1]);
        double len=Math.max(1.0,Math.sqrt(s.dx*s.dx+s.dz*s.dz));
        for(int off=0;off<s.width;off++){
            double side=off-(s.width-1)/2.0;
            int x=cx+(int)Math.round(-(s.dz/len)*side), z=cz+(int)Math.round((s.dx/len)*side);
            Block surface=s.world.getHighestBlockAt(x,z);
            boolean water=surface.getType()==Material.WATER;
            int y=surface.getY()+(water?1:0)+(int)Math.round(((double)(s.second.getBlockY()-s.first.getBlockY())*i/Math.max(1,s.steps)));
            y=Math.max(s.world.getMinHeight()+1,Math.min(s.world.getMaxHeight()-3,y));
            if(isAvoidTrees(p)&&nearTree(s.world,x,y,z)) continue;
            Block deck=s.world.getBlockAt(x,y,z);
            Material chosen;
            if(getMaterialPattern(p)==0 && !isShuffle(p)) chosen=s.base;
            else if(getMaterialPattern(p)==3) chosen=s.pattern[(i+off)%s.pattern.length];
            else chosen=s.pattern[s.random.nextInt(s.pattern.length)];
            set(s.changes,deck,chosen,s.maxChanges);
            if(isBorders(p)&&(off==0||off==s.width-1)){
                Block border=s.world.getBlockAt(x,y+1,z);
                if(border.getType().isAir()) set(s.changes,border,Material.STONE_BRICK_WALL,s.maxChanges);
            }
            if(isBridge(p)&&water){
                Material supportMaterial=switch(getBridgeStyle(p)){case 1->Material.STRIPPED_OAK_LOG;case 2->Material.BASALT;default->Material.COBBLESTONE;};
                for(int sy=y-1;sy>s.world.getMinHeight();sy--){
                    Block support=s.world.getBlockAt(x,sy,z);
                    if(!support.getType().isAir() && support.getType()!=Material.WATER) break;
                    set(s.changes,support,supportMaterial,s.maxChanges);
                }
                if(off==0 || off==s.width-1){
                    Material rail=switch(getBridgeStyle(p)){case 1->Material.OAK_FENCE;case 2->Material.NETHER_BRICK_FENCE;default->Material.COBBLESTONE_WALL;};
                    Block railing=s.world.getBlockAt(x,y+1,z);
                    if(railing.getType().isAir()) set(s.changes,railing,rail,s.maxChanges);
                }
            }
            if(plugin.getConfig().getBoolean("settings.clear-plants",true)){
                Block above=deck.getRelative(0,1,0);
                if(!above.getType().isAir() && above.isPassable()) set(s.changes,above,Material.AIR,s.maxChanges);
            }
            if(isDecor(p)&&off==0&&i%5==0){
                Block edge=s.world.getBlockAt(x+(int)Math.signum(-s.dz),y+1,z+(int)Math.signum(s.dx));
                Block edge2=s.world.getBlockAt(x-(int)Math.signum(-s.dz),y+1,z-(int)Math.signum(s.dx));
                if(getDecorationStyle(p)==1){
                    if(edge.getType().isAir()) set(s.changes,edge,Material.OAK_FENCE,s.maxChanges);
                    if(edge2.getType().isAir()) set(s.changes,edge2,Material.OAK_FENCE,s.maxChanges);
                } else if(getDecorationStyle(p)==2){
                    if(edge.getType().isAir()) set(s.changes,edge,s.random.nextBoolean()?Material.FERN:Material.FLOWERING_AZALEA,s.maxChanges);
                    if(edge2.getType().isAir()) set(s.changes,edge2,Material.MOSS_CARPET,s.maxChanges);
                } else {
                    if(edge.getType().isAir()) set(s.changes,edge,s.random.nextBoolean()?Material.POPPY:Material.DANDELION,s.maxChanges);
                    if(edge2.getType().isAir()) set(s.changes,edge2,Material.SHORT_GRASS,s.maxChanges);
                }
            }
            if(isLights(p)&&off==0&&i%7==0){
                Block post=s.world.getBlockAt(x,y+1,z);
                Block lamp=s.world.getBlockAt(x,y+2,z);
                if(post.getType().isAir()&&lamp.getType().isAir()){
                    set(s.changes,post,Material.OAK_FENCE,s.maxChanges);
                    set(s.changes,lamp,Material.LANTERN,s.maxChanges);
                }
            }
        }
    }

    private void finish(BuildSession s) {
        if(s.task!=null) s.task.cancel();
        activeBuilds.remove(s.player.getUniqueId());
        Deque<LinkedHashMap<Block,BlockState>> history=undo.computeIfAbsent(s.player.getUniqueId(),k->new ArrayDeque<>());
        history.push(s.changes); while(history.size()>10) history.removeLast();
        redo.remove(s.player.getUniqueId());
        s.player.sendMessage(plugin.color("&6&lWayMaker &8» &aPath generated! &7Changed blocks: &f"+s.changes.size()+" &8(&a100%&8)"));
    }

    public void cancelBuild(Player p) {
        BuildSession s=activeBuilds.get(p.getUniqueId());
        if(s==null){plugin.send(p,"no-active-build");return;}
        rollback(s);
        plugin.send(p,"build-cancelled");
    }

    private void rollback(BuildSession s) {
        if(s.task!=null) s.task.cancel();
        activeBuilds.remove(s.player.getUniqueId(),s);
        restore(s.changes);
    }

    public void cancelAllBuilds() {
        for(BuildSession s:new ArrayList<>(activeBuilds.values())) rollback(s);
    }

    @EventHandler\n    public void onQuit(PlayerQuitEvent event) { handleQuit(event.getPlayer()); }\n\n    public void handleQuit(Player p) {
        BuildSession s=activeBuilds.get(p.getUniqueId());
        if(s!=null) rollback(s);
    }

    public void undo(Player p){
        Deque<LinkedHashMap<Block,BlockState>> history=undo.get(p.getUniqueId());
        if(history==null||history.isEmpty()){plugin.send(p,"nothing-undo");return;}
        LinkedHashMap<Block,BlockState> changes=history.pop();
        LinkedHashMap<Block,BlockState> redoSnapshot=new LinkedHashMap<>();
        for(Block block:changes.keySet()) redoSnapshot.put(block,block.getState());
        restore(changes);
        redo.computeIfAbsent(p.getUniqueId(),k->new ArrayDeque<>()).push(redoSnapshot);
        plugin.send(p,"path-undone");
    }

    public void redo(Player p){
        Deque<LinkedHashMap<Block,BlockState>> history=redo.get(p.getUniqueId());
        if(history==null||history.isEmpty()){plugin.send(p,"nothing-redo");return;}
        LinkedHashMap<Block,BlockState> snapshot=history.pop();
        LinkedHashMap<Block,BlockState> undoSnapshot=new LinkedHashMap<>();
        for(Block block:snapshot.keySet()) undoSnapshot.put(block,block.getState());
        restore(snapshot);
        undo.computeIfAbsent(p.getUniqueId(),k->new ArrayDeque<>()).push(undoSnapshot);
        plugin.send(p,"path-redone");
    }
}
