package me.zennbu.waymaker;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;

import java.util.*;

public final class PathManager {
    private final WayMakerPlugin plugin;
    private final Map<UUID, Location> first = new HashMap<>(), second = new HashMap<>();
    private final Map<UUID, Integer> widths = new HashMap<>(), curves = new HashMap<>();
    private final Map<UUID, Material> materials = new HashMap<>();
    private final Map<UUID, Boolean> decor = new HashMap<>(), lights = new HashMap<>(), bridges = new HashMap<>(), avoidTrees = new HashMap<>(), shuffle = new HashMap<>();
    private final Map<UUID, LinkedHashMap<Block, BlockState>> undo = new HashMap<>();

    public PathManager(WayMakerPlugin plugin) { this.plugin = plugin; }
    public void setFirst(Player p, Location l) { first.put(p.getUniqueId(), l.clone()); }
    public void setSecond(Player p, Location l) { second.put(p.getUniqueId(), l.clone()); }
    public Location getFirst(Player p) { return first.get(p.getUniqueId()); }
    public Location getSecond(Player p) { return second.get(p.getUniqueId()); }
    public int getWidth(Player p) { return widths.getOrDefault(p.getUniqueId(), Math.max(1, plugin.getConfig().getInt("settings.default-width", 3))); }
    public void changeWidth(Player p, int n) { widths.put(p.getUniqueId(), Math.max(1, Math.min(Math.max(1, plugin.getConfig().getInt("settings.max-width", 15)), getWidth(p) + n))); }
    public Material getMaterial(Player p) { return materials.getOrDefault(p.getUniqueId(), configuredMaterial()); }
    public int getCurve(Player p) { return curves.getOrDefault(p.getUniqueId(), 0); }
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

    private double[] point(Location a, Location b, int i, int steps, int curve) {
        double t = steps == 0 ? 0 : (double)i / steps;
        double dx = b.getBlockX() - a.getBlockX(), dz = b.getBlockZ() - a.getBlockZ();
        double bend = switch (curve) { case 1 -> 2.0; case 2 -> 5.0; case 3 -> -4.0; default -> 0.0; };
        double offset = Math.sin(t * Math.PI) * bend;
        double length = Math.max(1.0, Math.sqrt(dx * dx + dz * dz));
        return new double[]{a.getBlockX() + dx*t - (dz/length)*offset, a.getBlockZ() + dz*t + (dx/length)*offset};
    }

    public void preview(Player p) {
        if (!hasSelection(p)) { plugin.send(p, "need-both"); return; }
        Location a=getFirst(p), b=getSecond(p);
        int steps=Math.max(Math.abs(a.getBlockX()-b.getBlockX()), Math.abs(a.getBlockZ()-b.getBlockZ()));
        int samples=Math.min(steps, Math.max(2, plugin.getConfig().getInt("settings.preview-points", 80)));
        Particle particle;
        try { particle=Particle.valueOf(plugin.getConfig().getString("settings.preview-particle","HAPPY_VILLAGER")); }
        catch (IllegalArgumentException ex) { particle=Particle.HAPPY_VILLAGER; }
        for(int i=0;i<=samples;i++){
            double[] q=point(a,b,i,samples,getCurve(p));
            int x=(int)Math.round(q[0]), z=(int)Math.round(q[1]);
            int y=a.getWorld().getHighestBlockYAt(x,z)+1;
            p.spawnParticle(particle,x+0.5,y+0.2,z+0.5,2,0.15,0.05,0.15,0);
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

    public void build(Player p) {
        if(!hasSelection(p)){plugin.send(p,"need-both");return;}
        Location a=getFirst(p), b=getSecond(p); World w=a.getWorld();
        int dx=b.getBlockX()-a.getBlockX(), dz=b.getBlockZ()-a.getBlockZ();
        int steps=Math.max(Math.abs(dx),Math.abs(dz)), width=getWidth(p);
        long estimate=(long)(steps+1)*width;
        if(estimate>plugin.getConfig().getInt("settings.max-build-blocks",12000)){plugin.send(p,"too-large");return;}
        LinkedHashMap<Block,BlockState> changes=new LinkedHashMap<>();
        int maxChanges=Math.max(1,plugin.getConfig().getInt("settings.max-build-blocks",12000));
        Random random=new Random();
        Material base=getMaterial(p);
        Material[] randomBlocks={Material.STONE_BRICKS,Material.COBBLESTONE,Material.MOSSY_COBBLESTONE,Material.ANDESITE,Material.POLISHED_ANDESITE};
        int built=0;
        try {
        for(int i=0;i<=steps;i++){
            double[] q=point(a,b,i,steps,getCurve(p));
            int cx=(int)Math.round(q[0]), cz=(int)Math.round(q[1]);
            double len=Math.max(1.0,Math.sqrt(dx*dx+dz*dz));
            for(int off=0;off<width;off++){
                double side=off-(width-1)/2.0;
                int x=cx+(int)Math.round(-(dz/len)*side), z=cz+(int)Math.round((dx/len)*side);
                Block surface=w.getHighestBlockAt(x,z);
                boolean water=surface.getType()==Material.WATER;
                int y=surface.getY()+(water?1:0);
                if(isAvoidTrees(p)&&nearTree(w,x,y,z)) continue;
                Block deck=w.getBlockAt(x,y,z);
                Material chosen=isShuffle(p)?randomBlocks[random.nextInt(randomBlocks.length)]:base;
                set(changes,deck,chosen,maxChanges); built++;
                if(isBridge(p)&&water){
                    for(int sy=y-1;sy>w.getMinHeight();sy--){
                        Block support=w.getBlockAt(x,sy,z);
                        if(!support.getType().isAir() && support.getType()!=Material.WATER) break;
                        set(changes,support,Material.COBBLESTONE,maxChanges);
                    }
                }
                if(plugin.getConfig().getBoolean("settings.clear-plants",true)){
                    Block above=deck.getRelative(0,1,0);
                    if(!above.getType().isAir() && above.isPassable()) set(changes,above,Material.AIR,maxChanges);
                }
                if(isDecor(p)&&off==0&&i%5==0){
                    Block edge=w.getBlockAt(x+(int)Math.signum(-dz),y+1,z+(int)Math.signum(dx));
                    if(edge.getType().isAir()) set(changes,edge,random.nextBoolean()?Material.SHORT_GRASS:Material.FERN,maxChanges);
                    Block edge2=w.getBlockAt(x-(int)Math.signum(-dz),y+1,z-(int)Math.signum(dx));
                    if(edge2.getType().isAir()) set(changes,edge2,Material.MOSS_CARPET,maxChanges);
                }
                if(isLights(p)&&off==0&&i%7==0){
                    Block post=w.getBlockAt(x,y+1,z);
                    Block lamp=w.getBlockAt(x,y+2,z);
                    if(post.getType().isAir()&&lamp.getType().isAir()){
                        set(changes,post,Material.OAK_FENCE,maxChanges);
                        set(changes,lamp,Material.LANTERN,maxChanges);
                    }
                }
            }
        }
        } catch (BuildLimitReached ex) {
            restore(changes);
            plugin.send(p,"too-large");
            return;
        }
        undo.put(p.getUniqueId(),changes);
        p.sendMessage(plugin.color("&6&lWayMaker &8» &aPath generated! &7Changed blocks: &f"+changes.size()));
    }

    public void undo(Player p){
        LinkedHashMap<Block,BlockState> changes=undo.remove(p.getUniqueId());
        if(changes==null||changes.isEmpty()){plugin.send(p,"nothing-undo");return;}
        List<BlockState> states=new ArrayList<>(changes.values()); Collections.reverse(states);
        for(BlockState state:states) state.update(true,false);
        plugin.send(p,"path-undone");
    }
}
