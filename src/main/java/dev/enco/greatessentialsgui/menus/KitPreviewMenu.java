package dev.enco.greatessentialsgui.menus;

import com.earth2me.essentials.Essentials;
import com.earth2me.essentials.Kit;
import com.earth2me.essentials.MetaItemStack;
import com.earth2me.essentials.libs.snakeyaml.external.biz.base64Coder.Base64Coder;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import dev.enco.greatessentialsgui.Main;
import dev.enco.greatessentialsgui.builder.DefaultGuiBuilder;
import dev.enco.greatessentialsgui.objects.MenuContext;
import dev.enco.greatessentialsgui.utils.Config;
import dev.enco.greatessentialsgui.utils.logger.Logger;
import dev.triumphteam.gui.builder.item.ItemBuilder;
import dev.triumphteam.gui.guis.PaginatedGui;
import lombok.Setter;
import lombok.SneakyThrows;
import net.ess3.provider.SerializationProvider;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public class KitPreviewMenu {
    private final Essentials essentials = Main.getInstance().getEss();
    private final SerializationProvider serializationProvider;
    private final Config config;
    @Setter
    private MenuContext context;

    public KitPreviewMenu(Config config) throws InvocationTargetException, NoSuchMethodException, IllegalAccessException {
        this.config = config;
        this.context = config.getKitPreviewGui();
        this.serializationProvider = init();
    }

    private SerializationProvider init() throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
        try {
            return (SerializationProvider) essentials.getClass().getMethod("getSerializationProvider").invoke(essentials);
        } catch (NoSuchMethodException e) {
            Logger.info("Обнаружен dev билд");
            Method method = essentials.getClass().getMethod("getProviders");
            Object providers = method.invoke(essentials);
            Method getMethod = providers.getClass().getMethod("get", Class.class);
            return (SerializationProvider) getMethod.invoke(providers, SerializationProvider.class);
        }
    }

    private final LoadingCache<String, PaginatedGui> cachedGuis = Caffeine.newBuilder().build(this::create);

    public PaginatedGui get(String kitName) throws Exception {
        return cachedGuis.get(kitName);
    }

    @SneakyThrows
    private PaginatedGui create(String kitName) {
        PaginatedGui gui = DefaultGuiBuilder.buildDefault(context, kitName);
        gui.setId("kit " + kitName);
        setKitItems(gui, kitName);
        DefaultGuiBuilder.updateTitle(context, gui, config.getKitName(kitName));
        return gui;
    }

    private void setKitItems(PaginatedGui gui, String kitName) throws Exception {
        for (ItemStack item : getKitItems(kitName)) gui.addItem(ItemBuilder.from(item).asGuiItem());
    }

    private List<ItemStack> getKitItems(String kitName) throws Exception {
        Kit kit = new Kit(kitName, essentials);
        List<String> kitItems = kit.getItems();
        List<ItemStack> items = new ArrayList<>();

        String currencySymbol = essentials.getSettings().getCurrencySymbol();

        for (String item : kitItems) {
            if (item.startsWith(currencySymbol) || item.startsWith("/")) continue;

            if (item.startsWith("slot:")) {
                int spaceIndex = item.indexOf(' ');
                if (spaceIndex != -1) {
                    item = item.substring(spaceIndex + 1);
                }
            }

            final ItemStack stack;

            if (item.startsWith("@")) {
                stack = serializationProvider.deserializeItem(
                        Base64Coder.decodeLines(item.substring(1))
                );
            } else {
                String[] parts = item.split(" +");
                ItemStack base = essentials.getItemDb().get(
                        parts[0],
                        parts.length > 1 ? Integer.parseInt(parts[1]) : 1
                );

                if (base.getType() == Material.AIR) continue;

                MetaItemStack metaStack = new MetaItemStack(base);
                if (parts.length > 2)
                    metaStack.parseStringMeta(null, true, parts, 2, essentials);

                stack = metaStack.getItemStack();
            }

            items.add(stack);
        }
        return items;
    }
}
