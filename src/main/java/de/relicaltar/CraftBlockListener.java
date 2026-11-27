package de.relicaltar;

import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRecipeDiscoverEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * ACI items and relics can ONLY be forged on the altar:
 * their normal crafting-table recipes are disabled and hidden from the recipe book.
 */
final class CraftBlockListener implements Listener {

    private final RelicAltarPlugin plugin;

    CraftBlockListener(RelicAltarPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean enabled() {
        return plugin.getConfig().getBoolean("block-aci-crafting", true);
    }

    private boolean relicOrAci(ItemStack s) {
        return s != null && !s.getType().isAir() && (plugin.aci().idOf(s) != null || plugin.sense().isSense(s));
    }

    /** The altar's own crafting recipe (namespace of this plugin) stays allowed. */
    private boolean ours(Recipe r) {
        return r instanceof Keyed k && k.getKey().getNamespace().equals(plugin.getName().toLowerCase());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepare(PrepareItemCraftEvent e) {
        if (!enabled()) return;
        Recipe r = e.getRecipe();
        if (r == null || ours(r)) return;
        if (relicOrAci(r.getResult())) e.getInventory().setResult(null);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCraft(CraftItemEvent e) {
        if (!enabled()) return;
        Recipe r = e.getRecipe();
        if (!ours(r) && relicOrAci(r.getResult())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDiscover(PlayerRecipeDiscoverEvent e) {
        if (!enabled()) return;
        Recipe r = Bukkit.getRecipe(e.getRecipe());
        if (r != null && !ours(r) && relicOrAci(r.getResult())) e.setCancelled(true);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> hideFor(e.getPlayer()), 20L);
    }

    /** Remove already discovered ACI/relic recipes from the recipe book. */
    void hideFor(Player p) {
        if (!enabled() || !p.isOnline()) return;
        List<NamespacedKey> keys = new ArrayList<>();
        Iterator<Recipe> it = Bukkit.recipeIterator();
        while (it.hasNext()) {
            Recipe r = it.next();
            if (r instanceof Keyed k && !ours(r) && relicOrAci(r.getResult())) keys.add(k.getKey());
        }
        if (!keys.isEmpty()) p.undiscoverRecipes(keys);
    }

    void hideForAll() {
        for (Player p : Bukkit.getOnlinePlayers()) hideFor(p);
    }
}
