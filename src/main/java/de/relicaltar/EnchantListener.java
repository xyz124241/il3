package de.relicaltar;

import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;

import java.util.Map;
import java.util.Set;

/**
 * Lets the Scythe take ALL sword, axe and mace enchantments in the anvil
 * (a netherite sword alone only accepts sword enchantments in vanilla).
 * Enchanting-table enchants and enchanted books both work; vanilla conflict rules apply
 * unless sense.ignore-enchant-conflicts is true.
 */
final class EnchantListener implements Listener {

    private static final Set<Enchantment> ALLOWED = Set.of(
            // sword
            Enchantment.SHARPNESS, Enchantment.SMITE, Enchantment.BANE_OF_ARTHROPODS, Enchantment.KNOCKBACK,
            Enchantment.FIRE_ASPECT, Enchantment.LOOTING, Enchantment.SWEEPING_EDGE,
            // axe
            Enchantment.EFFICIENCY, Enchantment.SILK_TOUCH, Enchantment.FORTUNE,
            // mace
            Enchantment.DENSITY, Enchantment.BREACH, Enchantment.WIND_BURST,
            // general
            Enchantment.UNBREAKING, Enchantment.MENDING);

    private final RelicAltarPlugin plugin;
    private final SenseItem sense;

    EnchantListener(RelicAltarPlugin plugin, SenseItem sense) {
        this.plugin = plugin;
        this.sense = sense;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onAnvil(PrepareAnvilEvent e) {
        AnvilInventory ai = e.getInventory();
        ItemStack first = ai.getFirstItem();
        ItemStack second = ai.getSecondItem();
        if (first == null || second == null || !sense.isSense(first)) return;

        Map<Enchantment, Integer> add;
        if (second.hasItemMeta() && second.getItemMeta() instanceof EnchantmentStorageMeta bm) add = bm.getStoredEnchants();
        else if (sense.isSense(second)) add = second.getEnchantments();
        else return;

        boolean ignoreConflicts = plugin.getConfig().getBoolean("sense.ignore-enchant-conflicts", false);
        ItemStack result = first.clone();
        boolean changed = false;
        int cost = 0;
        for (Map.Entry<Enchantment, Integer> en : add.entrySet()) {
            Enchantment ench = en.getKey();
            if (!ALLOWED.contains(ench)) continue;
            int lvl = en.getValue();
            int cur = result.getEnchantmentLevel(ench);
            int target = cur == lvl ? Math.min(lvl + 1, ench.getMaxLevel()) : Math.max(cur, lvl);
            if (target <= cur) continue;
            if (!ignoreConflicts) {
                boolean conflict = false;
                for (Enchantment ex : result.getEnchantments().keySet()) {
                    if (!ex.equals(ench) && ench.conflictsWith(ex)) { conflict = true; break; }
                }
                if (conflict) continue;
            }
            result.addUnsafeEnchantment(ench, target);
            cost += target;
            changed = true;
        }
        if (!changed) return;
        e.setResult(result);
        e.getView().setRepairCost(Math.max(1, Math.min(39, cost * 2)));
    }
}
