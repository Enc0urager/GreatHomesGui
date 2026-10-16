package dev.enco.greatessentialsgui.menus;

import com.earth2me.essentials.Essentials;
import com.earth2me.essentials.Warps;
import com.earth2me.essentials.commands.WarpNotFoundException;
import dev.enco.greatessentialsgui.Main;
import dev.enco.greatessentialsgui.builder.DefaultGuiBuilder;
import dev.enco.greatessentialsgui.objects.MenuContext;
import dev.enco.greatessentialsgui.objects.MenuItem;
import dev.enco.greatessentialsgui.utils.Config;
import dev.enco.greatessentialsgui.utils.Placeholders;
import dev.enco.greatessentialsgui.utils.logger.Logger;
import dev.triumphteam.gui.builder.item.ItemBuilder;
import dev.triumphteam.gui.guis.GuiItem;
import dev.triumphteam.gui.guis.PaginatedGui;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.ObjectSet;
import lombok.Setter;
import net.ess3.api.InvalidWorldException;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class WarpsMenu {
    private final Config config;
    private final Essentials essentials = Main.getInstance().getEss();
    @Setter
    private MenuContext warpsGui;

    public WarpsMenu(Config config) {
        this.config = config;
        this.warpsGui = config.getWarpsGui();
        setGui();
    }

    private PaginatedGui cachedGui;

    public PaginatedGui get() {
        return cachedGui;
    }

    public void update() {
        HumanEntity[] viewers = cachedGui.getInventory().getViewers().toArray(new HumanEntity[0]);
        for (HumanEntity v : viewers) v.closeInventory();
        setGui();
        for (HumanEntity v : viewers) cachedGui.open(v);
    }

    public void setGui() {
        cachedGui = DefaultGuiBuilder.buildDefault(warpsGui, "");
        cachedGui.setId("warps");
        setWarps(cachedGui);
        DefaultGuiBuilder.updateTitle(warpsGui, cachedGui, "");
    }

    private void setWarps(PaginatedGui gui) {
        MenuItem warpMenuItem = warpsGui.extraItem();
        Warps warps = essentials.getWarps();
        ObjectSet<String> blacklist = config.getBlacklistWarps();
        Object2ObjectMap<String, String> translations = config.getWorldsTranslations();

        int[] index = {0};

        warps.getList().stream()
                .filter(key -> !blacklist.contains(key))
                .forEach(key -> {
                    index[0]++;

                    try {
                        Location location = warps.getWarp(key);
                        ItemStack item = new ItemStack(warpMenuItem.itemStack());
                        ItemMeta meta = item.getItemMeta();

                        String owner = getWarpOwner(key, warps);
                        String worldName = location.getWorld().getName();
                        String world = translations.getOrDefault(worldName, worldName);

                        String[] replacement = {String.valueOf(index[0]), key, world, owner, Placeholders.format(location.getX()),
                                Placeholders.format(location.getY()), Placeholders.format(location.getZ())};
                        meta.setDisplayName(Placeholders.replaceInMessage(null, meta.getDisplayName(), replacement));
                        meta.setLore(meta.getLore().stream()
                                .map(str -> Placeholders.replaceInMessage(null, str, replacement))
                                .toList()
                        );
                        item.setItemMeta(meta);

                        GuiItem guiItem = ItemBuilder.from(item).asGuiItem(e -> {
                            Player player = (Player) e.getWhoClicked();
                            if (e.isLeftClick()) {
                                warpMenuItem.leftClickActions().execute(player, gui, key);
                            } else if (e.isRightClick()) {
                                warpMenuItem.rightClickActions().execute(player, gui, key);
                            }
                        });
                        gui.addItem(guiItem);
                    } catch (Exception e) {
                        if (!(e instanceof WarpNotFoundException) && !(e instanceof InvalidWorldException)) {
                            throw (RuntimeException) e;
                        }
                        Logger.warn("An error occurred while gets warp location " + e);
                    }
                });
        if (index[0] == 0) {
            MenuItem emptyItem = warpsGui.emptyItem();
            GuiItem guiItem = ItemBuilder.from(emptyItem.itemStack()).asGuiItem(e -> {
                Player player = (Player) e.getWhoClicked();
                if (e.isLeftClick()) {
                    emptyItem.leftClickActions().execute(player, gui);
                } else if (e.isRightClick()) {
                    emptyItem.rightClickActions().execute(player, gui);
                }
            });
            for (int slot : emptyItem.slots()) gui.setItem(slot, guiItem);
        }
    }

    private String getWarpOwner(String key, Warps warps) {
        try {
            return Bukkit.getOfflinePlayer(warps.getLastOwner(key)).getName();
        } catch (Exception e) {
            Logger.warn("Warning! Your warp " + key + " was created by a non-existent player.");
            Logger.warn("This usually happens after a server wipe when you clean the map with player UUIDs.");
            Logger.warn("Please reassign this warp to an existing account.");
            return config.getIncorrectUUID();
        }
    }
}