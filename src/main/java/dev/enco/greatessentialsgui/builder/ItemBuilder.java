package dev.enco.greatessentialsgui.builder;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import dev.enco.greatessentialsgui.utils.EnumUtils;
import dev.enco.greatessentialsgui.utils.colorizer.Colorizer;
import dev.enco.greatessentialsgui.utils.logger.Logger;
import lombok.experimental.UtilityClass;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.*;

@UtilityClass
public class ItemBuilder {
    public ItemStack build(ConfigurationSection section) {
        ItemStack itemStack;
        String material = section.getString("material");
        int amount = section.getInt("amount");
        if (material.startsWith("basehead-")) {
            ItemStack head = new ItemStack(Material.PLAYER_HEAD, amount);
            String skinUrl = material.replace("basehead-", "");
            try {
                SkullMeta meta = (SkullMeta) head.getItemMeta();
                PlayerProfile profile = Bukkit.createProfile(UUID.randomUUID());
                profile.setProperty(new ProfileProperty("textures", skinUrl));
                meta.setPlayerProfile(profile);
                head.setItemMeta(meta);
            } catch (Exception e) {
                Logger.warn("Ошибка при загрузке текстуры головы " + material + " " + e);
            }
            itemStack = head;
        } else {
            itemStack = new ItemStack(Material.valueOf(material), amount);
        }
        ItemMeta meta = itemStack.getItemMeta();
        List<String> lore = new ArrayList<>();
        section.getStringList("lore").forEach(s -> lore.add(Colorizer.colorize(s)));
        meta.setLore(lore);
        meta.setDisplayName(Colorizer.colorize(section.getString("name")));
        meta.setCustomModelData(section.getInt("model-data"));
        EnumSet<ItemFlag> flags = EnumUtils.toEnumSet(section.getStringList("item-flags"),
                ItemFlag.class,
                (flag) -> Logger.warn("ItemFlag " + flag + " is not available"));
        for (ItemFlag flag : flags) {
            meta.addItemFlags(flag);
        }
        Map<Enchantment, Integer> enchants = EnchantsParser.parse(section.getStringList("enchantments"));
        enchants.forEach((enchant, level) -> meta.addEnchant(enchant, level, true));
        itemStack.setItemMeta(meta);
        return itemStack;
    }
}
