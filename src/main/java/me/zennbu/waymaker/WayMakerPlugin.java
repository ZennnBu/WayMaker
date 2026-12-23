package me.zennbu.waymaker;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class WayMakerPlugin extends JavaPlugin {
    private PathManager pathManager;
    private WayMakerMenu menu;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        pathManager = new PathManager(this);
        menu = new WayMakerMenu(this, pathManager);
        getServer().getPluginManager().registerEvents(new WayMakerListener(this, pathManager, menu), this);
        getServer().getPluginManager().registerEvents(menu, this);\n        getServer().getPluginManager().registerEvents(pathManager, this);
        getLogger().info("WayMaker enabled.");
    }

    @Override
    public void onDisable() {
        getLogger().info("WayMaker disabled.");
    }

    public PathManager getPathManager() {
        return pathManager;
    }

    public WayMakerMenu getMenu() {
        return menu;
    }

    public ItemStack createWand() {
        ItemStack item = new ItemStack(Material.BLAZE_ROD);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(color("&6&lWayMaker Wand"));
        meta.setLore(List.of(color("&7Left-click: Set Position 1"), color("&7Right-click: Set Position 2"), color("&8WayMaker selection tool")));
        item.setItemMeta(meta);
        return item;
    }

    public boolean isWand(ItemStack item) {
        if (item == null || item.getType() != Material.BLAZE_ROD || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        return meta.hasDisplayName() && meta.getDisplayName().equals(color("&6&lWayMaker Wand"));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("waymaker.reload") && !sender.hasPermission("waymaker.admin")) {
                send(sender, "no-permission");
                return true;
            }
            reloadConfig();
            send(sender, "reloaded");
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage("WayMaker commands must be used by a player.");
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (!allowed(player, "waymaker.use")) return true;
            menu.open(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "wand" -> {
                if (!allowed(player, "waymaker.use")) return true;
                player.getInventory().addItem(createWand()).values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
                send(player, "wand-given");
            }
            case "cancel" -> {\n                if (!allowed(player, "waymaker.cancel")) return true;\n                pathManager.cancelBuild(player);\n            }\n            case "redo" -> {
                if (!allowed(player, "waymaker.undo")) return true;
                pathManager.redo(player);
            }
            case "undo" -> {
                if (!allowed(player, "waymaker.undo")) return true;
                pathManager.undo(player);
            }
            case "help" -> {
                player.sendMessage(color("&6&lWayMaker &8- &7Commands"));
                player.sendMessage(color("&e/waymaker &7- Open the path editor"));
                player.sendMessage(color("&e/waymaker wand &7- Get the selection wand"));
                player.sendMessage(color("&e/waymaker undo &7- Undo a previous path"));
                player.sendMessage(color("&e/waymaker redo &7- Redo an undone path"));\n                player.sendMessage(color("&e/waymaker cancel &7- Cancel and roll back an active build"));
                player.sendMessage(color("&e/waymaker reload &7- Reload configuration"));
            }
            default -> player.sendMessage(color("&cUsage: /waymaker [wand|undo|redo|cancel|reload|help]"));
        }
        return true;
    }

    public boolean allowed(Player player, String permission) {
        if (player.hasPermission(permission) || player.hasPermission("waymaker.admin")) return true;
        send(player, "no-permission");
        return false;
    }

    public void send(CommandSender sender, String key) {
        String prefix = getConfig().getString("messages.prefix", "&6&lWayMaker &8» ");
        String message = getConfig().getString("messages." + key, "&cMissing message: " + key);
        sender.sendMessage(color(prefix + message));
    }

    public String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}
