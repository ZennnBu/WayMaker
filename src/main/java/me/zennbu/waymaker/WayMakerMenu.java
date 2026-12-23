package me.zennbu.waymaker;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public final class WayMakerMenu implements Listener {
    private static final String TITLE = "§0§lWayMaker §8» §6Path Editor";
    private final WayMakerPlugin plugin;
    private final PathManager paths;

    public WayMakerMenu(WayMakerPlugin plugin, PathManager paths) {
        this.plugin = plugin;
        this.paths = paths;
    }

    public void open(Player player) {
        Inventory inventory = Bukkit.createInventory(null, 27, TITLE);
        for (int slot = 0; slot < 27; slot++) inventory.setItem(slot, item(Material.BLACK_STAINED_GLASS_PANE, "&8 "));
        inventory.setItem(10, item(Material.BLAZE_ROD, "&6&lSelection Wand", "&7Get the WayMaker wand", "&eClick to receive"));
        inventory.setItem(12, item(Material.ENDER_EYE, "&a&lPreview Path", "&7Show a particle preview", "&eClick to preview"));
        inventory.setItem(14, item(paths.getMaterial(player), "&6&lPath Material", "&7Current: &f" + paths.getMaterial(player).name(), "&eClick to cycle"));
        inventory.setItem(16, item(Material.BRICKS, "&e&lBuild Path", "&7Width: &f" + paths.getWidth(player), "&eClick to generate"));
        inventory.setItem(22, item(Material.PAPER, "&b&lPath Width", "&7Current width: &f" + paths.getWidth(player), "&eLeft: -1 | Right: +1"));
        inventory.setItem(26, item(Material.BARRIER, "&c&lClose"));
        player.openInventory(inventory);
    }

    private ItemStack item(Material material, String name, String... lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(plugin.color(name));
        if (lore.length > 0) meta.setLore(List.of(lore).stream().map(plugin::color).toList());
        stack.setItemMeta(meta);
        return stack;
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!TITLE.equals(event.getView().getTitle())) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player) || event.getClickedInventory() == null
                || event.getClickedInventory() != event.getView().getTopInventory()) return;
        if (!plugin.allowed(player, "waymaker.use")) return;
        switch (event.getSlot()) {
            case 10 -> {
                if (!plugin.allowed(player, "waymaker.use")) return;
                player.getInventory().addItem(plugin.createWand());
                player.sendMessage(plugin.color("&6&lWayMaker &8» &aWand added."));
            }
            case 12 -> paths.preview(player);
            case 14 -> paths.cycleMaterial(player);
            case 16 -> {
                if (!plugin.allowed(player, "waymaker.build")) return;
                paths.build(player);
            }
            case 22 -> {
                if (event.isRightClick()) paths.changeWidth(player, 1);
                else paths.changeWidth(player, -1);
            }
            case 26 -> {
                player.closeInventory();
                return;
            }
            default -> { return; }
        }
        open(player);
    }
}
