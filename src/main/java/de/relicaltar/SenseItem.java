package de.relicaltar;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/** The Scythe: sword damage + axe shield breaking + mace smash. Base: netherite sword, durability like the mace. */
final class SenseItem {

    private final RelicAltarPlugin plugin;
    private final NamespacedKey idKey;

    SenseItem(RelicAltarPlugin plugin) {
        this.plugin = plugin;
        this.idKey = new NamespacedKey(plugin, "sense");
    }

    ItemStack create() {
        ItemStack item = new ItemStack(Material.NETHERITE_SWORD);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Ui.c("&5&lScythe"));
        meta.lore(Ui.lore(
                "&7Sword, axe and mace in one weapon.",
                "",
                "&8- &fNormal sword damage",
                "&8- &fBreaks shields (axe effect)",
                "&8- &fMore damage the further you fall (mace)",
                "&8- &fShockwave on smash",
                "&8- &fAccepts sword, axe and mace enchantments (anvil)"));
        meta.getPersistentDataContainer().set(idKey, PersistentDataType.BYTE, (byte) 1);
        meta.setEnchantmentGlintOverride(true);
        if (meta instanceof Damageable d) d.setMaxDamage(Math.max(1, plugin.getConfig().getInt("sense.durability", 500)));
        if (plugin.getConfig().getBoolean("sense.use-custom-model", true)) {
            meta.setItemModel(NamespacedKey.fromString("sensepack:sense"));
        }
        item.setItemMeta(meta);
        return item;
    }

    boolean isSense(ItemStack stack) {
        if (stack == null || stack.getType() != Material.NETHERITE_SWORD || !stack.hasItemMeta()) return false;
        return stack.getItemMeta().getPersistentDataContainer().has(idKey, PersistentDataType.BYTE);
    }
}
