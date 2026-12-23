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

    public WayMakerMenu(WayMakerPlugin plugin, PathManager paths) { this.plugin=plugin; this.paths=paths; }

    public void open(Player player) {
        Inventory inv=Bukkit.createInventory(null,54,TITLE);
        for(int i=0;i<54;i++) inv.setItem(i,item(Material.BLACK_STAINED_GLASS_PANE,"&8 "));
        inv.setItem(10,item(Material.BLAZE_ROD,"&6&lSelection Wand","&7Get the WayMaker wand"));
        inv.setItem(12,item(Material.ENDER_EYE,"&a&lPreview Path","&7Preview selected route"));
        inv.setItem(14,item(paths.getMaterial(player),"&6&lPath Material","&7Current: &f"+paths.getMaterial(player).name(),"&eClick to cycle"));
        inv.setItem(16,item(Material.BRICKS,"&e&lBuild Path","&7Width: &f"+paths.getWidth(player),"&eClick to generate"));
        inv.setItem(19,item(Material.PAPER,"&b&lPath Width","&7Current: &f"+paths.getWidth(player),"&eLeft: -1 | Right: +1"));
        inv.setItem(21,item(Material.RAIL,"&d&lCurve Style","&7Level: &f"+paths.getCurve(player),"&eClick to cycle"));
        inv.setItem(23,item(Material.FLOWER_POT,"&a&lDecorations","&7Enabled: &f"+paths.isDecor(player),"&eClick to toggle"));
        inv.setItem(25,item(Material.LANTERN,"&e&lPath Lights","&7Enabled: &f"+paths.isLights(player),"&eClick to toggle"));
        inv.setItem(28,item(Material.OAK_FENCE,"&6&lBridge Support","&7Enabled: &f"+paths.isBridge(player),"&eClick to toggle"));
        inv.setItem(30,item(Material.OAK_LEAVES,"&2&lAvoid Trees","&7Enabled: &f"+paths.isAvoidTrees(player),"&eClick to toggle"));
        inv.setItem(32,item(Material.MOSSY_COBBLESTONE,"&a&lShuffle Design","&7Enabled: &f"+paths.isShuffle(player),"&eClick to toggle"));
        inv.setItem(34,item(Material.COMPASS,"&d&lPath Shape","&7Current: &f"+paths.shapeName(player),"&eClick to cycle"));
        inv.setItem(37,item(Material.BOOK,"&6&lDesign Preset","&7Current: &f"+paths.presetName(player),"&eClick to cycle"));
        inv.setItem(39,item(Material.WRITABLE_BOOK,"&a&lSave Design","&7Save your current positions and settings"));
        inv.setItem(41,item(Material.KNOWLEDGE_BOOK,"&b&lLoad Design","&7Load your saved design"));
        inv.setItem(43,item(Material.STONE_BRICK_WALL,"&6&lPath Borders","&7Enabled: &f"+paths.isBorders(player),"&eClick to toggle"));
        inv.setItem(45,item(Material.POLISHED_ANDESITE,"&b&lMaterial Pattern","&7Mode: &f"+paths.materialPatternName(player),"&eClick to cycle"));
        inv.setItem(46,item(Material.FLOWERING_AZALEA,"&a&lDecoration Style","&7Style: &f"+paths.decorationStyleName(player),"&eClick to cycle"));
        inv.setItem(47,item(Material.OAK_FENCE,"&6&lBridge Style","&7Style: &f"+paths.bridgeStyleName(player),"&eClick to cycle"));\n        inv.setItem(48,paths.isBuilding(player)?item(Material.REDSTONE_BLOCK,"&c&lCancel Build","&7Rollback the active build","&eClick to cancel"):item(Material.GRAY_DYE,"&7&lNo Active Build","&8Start a path to enable cancellation"));
        inv.setItem(49,item(Material.BARRIER,"&c&lClose"));
        player.openInventory(inv);
    }

    private ItemStack item(Material material,String name,String... lore){
        ItemStack stack=new ItemStack(material); ItemMeta meta=stack.getItemMeta();
        meta.setDisplayName(plugin.color(name));
        if(lore.length>0) meta.setLore(List.of(lore).stream().map(plugin::color).toList());
        stack.setItemMeta(meta); return stack;
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event){
        if(!TITLE.equals(event.getView().getTitle()))return;
        event.setCancelled(true);
        if(!(event.getWhoClicked() instanceof Player p)||event.getClickedInventory()==null||event.getClickedInventory()!=event.getView().getTopInventory())return;
        if(!plugin.allowed(p,"waymaker.use"))return;
        switch(event.getSlot()){
            case 10 -> {p.getInventory().addItem(plugin.createWand());plugin.send(p,"wand-given");}
            case 12 -> paths.preview(p);
            case 14 -> paths.cycleMaterial(p);
            case 16 -> {if(!plugin.allowed(p,"waymaker.build"))return;paths.build(p);}
            case 19 -> {if(event.isRightClick())paths.changeWidth(p,1);else paths.changeWidth(p,-1);}
            case 21 -> paths.cycleCurve(p);
            case 23 -> paths.toggleDecor(p);
            case 25 -> paths.toggleLights(p);
            case 28 -> paths.toggleBridge(p);
            case 30 -> paths.toggleAvoidTrees(p);
            case 32 -> paths.toggleShuffle(p);
            case 34 -> paths.cycleShape(p);
            case 37 -> paths.applyPreset(p);
            case 39 -> paths.saveDesign(p);
            case 41 -> paths.loadDesign(p);
            case 43 -> paths.toggleBorders(p);
            case 45 -> paths.cycleMaterialPattern(p);
            case 46 -> paths.cycleDecorationStyle(p);
            case 47 -> paths.cycleBridgeStyle(p);\n            case 48 -> {if(!plugin.allowed(p,"waymaker.cancel"))return;if(paths.isBuilding(p))paths.cancelBuild(p);else plugin.send(p,"no-active-build");}
            case 49 -> {p.closeInventory();return;}
            default -> {return;}
        }
        open(p);
    }
}
