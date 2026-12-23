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
    private final Map<UUID, Location> first = new HashMap<>();
    private final Map<UUID, Location> second = new HashMap<>();
    private final Map<UUID, Integer> widths = new HashMap<>();
    private final Map<UUID, Material> materials = new HashMap<>();
    private final Map<UUID, LinkedHashMap<Block, BlockState>> undo = new HashMap<>();

    public PathManager(WayMakerPlugin plugin) {
        this.plugin = plugin;
    }

    public void setFirst(Player player, Location location) { first.put(player.getUniqueId(), location.clone()); }
    public void setSecond(Player player, Location location) { second.put(player.getUniqueId(), location.clone()); }
    public Location getFirst(Player player) { return first.get(player.getUniqueId()); }
    public Location getSecond(Player player) { return second.get(player.getUniqueId()); }

    public int getWidth(Player player) {
        return widths.getOrDefault(player.getUniqueId(), Math.max(1, plugin.getConfig().getInt("settings.default-width", 3)));
    }

    public void changeWidth(Player player, int amount) {
        int max = Math.max(1, plugin.getConfig().getInt("settings.max-width", 15));
        widths.put(player.getUniqueId(), Math.max(1, Math.min(max, getWidth(player) + amount)));
    }

    public Material getMaterial(Player player) {
        return materials.getOrDefault(player.getUniqueId(), configuredMaterial());
    }

    public void cycleMaterial(Player player) {
        Material[] choices = {Material.STONE_BRICKS, Material.COBBLESTONE, Material.MOSSY_COBBLESTONE,
                Material.MUD_BRICKS, Material.DEEPSLATE_BRICKS, Material.SANDSTONE, Material.OAK_PLANKS,
                Material.BRICKS, Material.POLISHED_ANDESITE};
        Material current = getMaterial(player);
        int index = 0;
        for (int i = 0; i < choices.length; i++) if (choices[i] == current) index = i;
        materials.put(player.getUniqueId(), choices[(index + 1) % choices.length]);
    }

    private Material configuredMaterial() {
        Material material = Material.matchMaterial(plugin.getConfig().getString("settings.path-material", "STONE_BRICKS"));
        return material == null || !material.isBlock() ? Material.STONE_BRICKS : material;
    }

    public boolean hasSelection(Player player) {
        return getFirst(player) != null && getSecond(player) != null
                && getFirst(player).getWorld().equals(getSecond(player).getWorld());
    }

    public void preview(Player player) {
        if (!hasSelection(player)) {
            plugin.send(player, "need-both");
            return;
        }
        Location a = getFirst(player);
        Location b = getSecond(player);
        int steps = Math.max(Math.abs(a.getBlockX() - b.getBlockX()), Math.abs(a.getBlockZ() - b.getBlockZ()));
        int limit = Math.max(2, plugin.getConfig().getInt("settings.preview-points", 80));
        Particle particle;
        try {
            particle = Particle.valueOf(plugin.getConfig().getString("settings.preview-particle", "HAPPY_VILLAGER"));
        } catch (IllegalArgumentException ex) {
            particle = Particle.HAPPY_VILLAGER;
        }
        for (int i = 0; i <= Math.min(steps, limit); i++) {
            double t = steps == 0 ? 0 : (double) i / Math.min(steps, limit);
            int x = (int) Math.round(a.getX() + (b.getX() - a.getX()) * t);
            int z = (int) Math.round(a.getZ() + (b.getZ() - a.getZ()) * t);
            int y = a.getWorld().getHighestBlockYAt(x, z) + 1;
            player.spawnParticle(particle, x + 0.5, y + 0.2, z + 0.5, 2, 0.15, 0.05, 0.15, 0);
        }
    }

    public void build(Player player) {
        if (!hasSelection(player)) {
            plugin.send(player, "need-both");
            return;
        }
        Location a = getFirst(player);
        Location b = getSecond(player);
        World world = a.getWorld();
        int dx = b.getBlockX() - a.getBlockX();
        int dz = b.getBlockZ() - a.getBlockZ();
        int steps = Math.max(Math.abs(dx), Math.abs(dz));
        int width = getWidth(player);
        long estimate = (long) (steps + 1) * width;
        if (estimate > plugin.getConfig().getInt("settings.max-build-blocks", 12000)) {
            plugin.send(player, "too-large");
            return;
        }

        LinkedHashMap<Block, BlockState> changes = new LinkedHashMap<>();
        Material pathMaterial = getMaterial(player);
        for (int i = 0; i <= steps; i++) {
            double t = steps == 0 ? 0 : (double) i / steps;
            int centerX = (int) Math.round(a.getBlockX() + dx * t);
            int centerZ = (int) Math.round(a.getBlockZ() + dz * t);
            for (int offset = 0; offset < width; offset++) {
                int x = centerX + (Math.abs(dx) >= Math.abs(dz) ? 0 : offset - width / 2);
                int z = centerZ + (Math.abs(dx) >= Math.abs(dz) ? offset - width / 2 : 0);
                Block surface = world.getHighestBlockAt(x, z);
                Block target = surface;
                if (target.getType().isAir()) target = world.getBlockAt(x, Math.max(world.getMinHeight(), target.getY() - 1), z);
                changes.putIfAbsent(target, target.getState());
                target.setType(pathMaterial, false);
                if (plugin.getConfig().getBoolean("settings.clear-plants", true)) {
                    Block above = target.getRelative(0, 1, 0);
                    if (!above.getType().isAir() && above.getType().isBlock() && above.getType().getHardness() <= 0.1f) {
                        changes.putIfAbsent(above, above.getState());
                        above.setType(Material.AIR, false);
                    }
                }
            }
        }
        undo.put(player.getUniqueId(), changes);
        plugin.send(player, "path-built".replace("%blocks%", String.valueOf(changes.size())));
        player.sendMessage(plugin.color("&6&lWayMaker &8» &aPath created! &7Blocks changed: &f" + changes.size()));
    }

    public void undo(Player player) {
        LinkedHashMap<Block, BlockState> changes = undo.remove(player.getUniqueId());
        if (changes == null || changes.isEmpty()) {
            plugin.send(player, "nothing-undo");
            return;
        }
        List<BlockState> states = new ArrayList<>(changes.values());
        Collections.reverse(states);
        for (BlockState state : states) state.update(true, false);
        plugin.send(player, "path-undone");
    }
}
