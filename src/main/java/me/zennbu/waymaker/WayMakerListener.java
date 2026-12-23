package me.zennbu.waymaker;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

public final class WayMakerListener implements Listener {
    private final WayMakerPlugin plugin;
    private final PathManager paths;
    private final WayMakerMenu menu;

    public WayMakerListener(WayMakerPlugin plugin, PathManager paths, WayMakerMenu menu) {
        this.plugin = plugin;
        this.paths = paths;
        this.menu = menu;
    }

    @EventHandler
    public void onWandUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        if (!plugin.isWand(event.getItem())) return;
        event.setCancelled(true);
        if (!plugin.allowed(player, "waymaker.use")) return;
        Block clicked = event.getClickedBlock();
        if (clicked == null) return;
        Location selected = clicked.getLocation();
        if (event.getAction() == Action.LEFT_CLICK_BLOCK) {
            paths.setFirst(player, selected);
            plugin.send(player, "selection-first".replace("%x%", String.valueOf(selected.getBlockX()))
                    .replace("%y%", String.valueOf(selected.getBlockY())).replace("%z%", String.valueOf(selected.getBlockZ())));
            player.sendMessage(plugin.color("&6&lWayMaker &8» &ePosition 1: &f" + selected.getBlockX() + ", " + selected.getBlockY() + ", " + selected.getBlockZ()));
        } else if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            paths.setSecond(player, selected);
            player.sendMessage(plugin.color("&6&lWayMaker &8» &ePosition 2: &f" + selected.getBlockX() + ", " + selected.getBlockY() + ", " + selected.getBlockZ()));
            player.sendMessage(plugin.color("&7Use &6/waymaker &7to preview and build."));
        }
    }
}
