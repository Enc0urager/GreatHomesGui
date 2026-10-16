package dev.enco.greatessentialsgui.builder;

import dev.enco.greatessentialsgui.objects.MenuContext;
import dev.enco.greatessentialsgui.objects.MenuItem;
import dev.triumphteam.gui.builder.item.ItemBuilder;
import dev.triumphteam.gui.guis.Gui;
import dev.triumphteam.gui.guis.GuiItem;
import dev.triumphteam.gui.guis.PaginatedGui;
import lombok.experimental.UtilityClass;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.text.MessageFormat;

@UtilityClass
public class DefaultGuiBuilder {
    public PaginatedGui buildDefault(MenuContext context, String... replacement) {
        PaginatedGui gui = Gui.paginated().title(Component.text(context.title()))
                .rows(context.rows()).pageSize(context.maxPageItems()).disableAllInteractions().create();
        if (context.menuItems() != null && !context.menuItems().isEmpty()) {
            for (MenuItem menuItem : context.menuItems()) {
                GuiItem guiItem = ItemBuilder.from(menuItem.itemStack()).asGuiItem(e -> {
                    Player pl = (Player) e.getWhoClicked();
                    if (e.isLeftClick()) {
                        menuItem.leftClickActions().execute(pl, gui, replacement);
                    } else if (e.isRightClick()) {
                        menuItem.rightClickActions().execute(pl, gui, replacement);
                    }
                });
                for (int slot : menuItem.slots()) {
                    gui.setItem(slot, guiItem);
                }
            }
        }
        for (int slot : context.border()) {
            gui.setItem(slot, ItemBuilder.from(Material.AIR).asGuiItem());
        }
        return gui;
    }

    public void updateTitle(MenuContext context, PaginatedGui gui, String kitName) {
        gui.updateTitle(MessageFormat.format(context.title(),
                String.valueOf(gui.getCurrentPageNum()), String.valueOf(gui.getPagesNum()), kitName));
        gui.update();
    }
}
