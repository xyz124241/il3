package de.relicaltar;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Recipe editor.
 * - Pick up an item in your own inventory and click a grid slot (the item is NOT used up), or
 * - shift-click an item in your own inventory: it goes into the next free grid slot.
 * Empty hand + click on a grid slot clears it. Only ACI items (and allowed vanilla items such as potions)
 * can be ingredients.
 */
final class RecipeEditMenu extends Menu {

    private static final int[] GRID = {10, 11, 12, 19, 20, 21, 28, 29, 30};
    private static final int RESULT = 24;

    private final RelicAltarPlugin plugin;
    private final Player player;
    private final AltarManager.Recipe recipe;
    private boolean confirmDelete = false;

    RecipeEditMenu(RelicAltarPlugin plugin, Player player, AltarManager.Recipe recipe) {
        this.plugin = plugin;
        this.player = player;
        this.recipe = recipe;
    }

    void open() {
        inv = Bukkit.createInventory(this, 54, Component.text("Recipe: " + recipe.id));
        render();
        player.openInventory(inv);
    }

    private void render() {
        inv.clear();
        ItemStack fill = Ui.button(Material.BLACK_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 54; i++) inv.setItem(i, fill);

        for (int i = 0; i < 9; i++) {
            String t = recipe.grid[i];
            if (t == null) inv.setItem(GRID[i], Ui.button(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "&7Empty",
                    "&8Pick up an item in your inventory", "&8and click here (or shift-click it)"));
            else if (!plugin.tokens().valid(t)) inv.setItem(GRID[i], Ui.button(Material.BARRIER, "&cInvalid: " + t));
            else if (!plugin.altars().allowedIngredient(t)) inv.setItem(GRID[i], Ui.button(Material.BARRIER, "&cNot allowed: " + plugin.tokens().plainName(t),
                    "&7Only ACI items and potions are allowed.", "&7Click with an empty hand to clear."));
            else inv.setItem(GRID[i], plugin.tokens().create(t, 1));
        }
        inv.setItem(23, Ui.button(Material.ARROW, "&7=>"));

        if (recipe.result != null && plugin.tokens().valid(recipe.result)) {
            ItemStack res = plugin.tokens().create(recipe.result, recipe.amount);
            res.setAmount(Math.max(1, Math.min(recipe.amount, res.getMaxStackSize())));
            inv.setItem(RESULT, res);
        } else {
            inv.setItem(RESULT, Ui.button(Material.STRUCTURE_VOID, "&eChoose result",
                    "&7Item on the cursor + click", "&7or empty hand + click for the list"));
        }
        inv.setItem(25, Ui.button(Material.BOOK, "&bResult from list", "&7Scythe, Altar and all ACI items"));
        inv.setItem(34, Ui.button(Material.GOLD_NUGGET, "&6Amount: &f" + recipe.amount,
                "&7Left click +1, right click -1", "&7Shift: +/-8"));

        if (recipe.result != null && plugin.tokens().valid(recipe.result)) {
            AltarManager.Limit l = plugin.altars().limit(recipe.result);
            inv.setItem(37, Ui.button(Material.CLOCK, "&dMax crafts: &f" + (l.max < 0 ? "unlimited" : String.valueOf(l.max)),
                    "&7Already crafted: &f" + l.crafted,
                    "&7Applies to &f" + plugin.tokens().plainName(recipe.result) + " &7(all recipes)",
                    "&7Left click +1, right click -1 (below 0 = unlimited)", "&7Shift: +/-10"));
            inv.setItem(38, Ui.button(Material.SPONGE, "&eReset counter", "&7Crafted: " + l.crafted + " -> 0"));
            inv.setItem(39, Ui.button(l.mythic ? Material.NETHER_STAR : Material.GRAY_DYE,
                    l.mythic ? "&6&l✦ MYTHIC &a(on)" : "&7Mythic &c(off)",
                    "&7Mythic relics spin for " + (plugin.altars().delayMillis(true) / 60000L) + " minutes",
                    "&7and the coordinates are announced to everyone.",
                    "&7Normal relics drop after a few seconds.", "&eClick to toggle"));
        } else {
            inv.setItem(37, Ui.button(Material.CLOCK, "&8Max crafts", "&7Choose a result first."));
        }
        inv.setItem(43, Ui.button(confirmDelete ? Material.TNT : Material.RED_CONCRETE,
                confirmDelete ? "&4&lREALLY DELETE?" : "&cDelete recipe", confirmDelete ? "&7Click again" : "&7With confirmation"));
        inv.setItem(45, Ui.button(Material.ARROW, "&e<< Back to list"));
    }

    private boolean tryPlace(int i, String token) {
        if (!plugin.altars().allowedIngredient(token)) {
            player.sendMessage(Ui.c("&8[&5Relic&8] &cOnly ACI items (and potions) can be used as ingredients."));
            return false;
        }
        recipe.grid[i] = token;
        return true;
    }

    @Override
    void click(InventoryClickEvent e) {
        // ---- clicks in the player's own inventory: shift-click = put into the next free grid slot
        if (e.getClickedInventory() != inv) {
            if (!e.isShiftClick()) return;
            ItemStack cur = e.getCurrentItem();
            if (cur == null || cur.getType().isAir()) return;
            String token = plugin.tokens().tokenOf(cur);
            for (int i = 0; i < 9; i++) {
                if (recipe.grid[i] == null) {
                    if (tryPlace(i, token)) saved();
                    return;
                }
            }
            player.sendMessage(Ui.c("&8[&5Relic&8] &cThe grid is full. Clear a slot first."));
            return;
        }

        int slot = e.getRawSlot();
        ItemStack cursor = e.getCursor();
        boolean hasCursor = cursor != null && !cursor.getType().isAir();

        if (slot != 43) confirmDelete = false;

        for (int i = 0; i < 9; i++) {
            if (GRID[i] != slot) continue;
            if (hasCursor) {
                if (tryPlace(i, plugin.tokens().tokenOf(cursor))) saved();
            } else {
                recipe.grid[i] = null;
                saved();
            }
            return;
        }
        switch (slot) {
            case RESULT -> {
                if (hasCursor) {
                    recipe.result = plugin.tokens().tokenOf(cursor);
                    saved();
                } else {
                    openPicker();
                }
            }
            case 25 -> openPicker();
            case 34 -> {
                int step = e.isShiftClick() ? 8 : 1;
                recipe.amount = Math.max(1, Math.min(64, recipe.amount + (e.isRightClick() ? -step : step)));
                saved();
            }
            case 37 -> {
                if (recipe.result == null) return;
                AltarManager.Limit l = plugin.altars().limit(recipe.result);
                int step = e.isShiftClick() ? 10 : 1;
                l.max = Math.max(-1, l.max + (e.isRightClick() ? -step : step));
                saved();
            }
            case 38 -> {
                if (recipe.result == null) return;
                plugin.altars().limit(recipe.result).crafted = 0;
                saved();
            }
            case 39 -> {
                if (recipe.result == null) return;
                AltarManager.Limit l = plugin.altars().limit(recipe.result);
                l.mythic = !l.mythic;
                saved();
            }
            case 43 -> {
                if (!confirmDelete) {
                    confirmDelete = true;
                    render();
                } else {
                    plugin.altars().deleteRecipe(recipe);
                    new RecipeListMenu(plugin, player).open();
                }
            }
            case 45 -> new RecipeListMenu(plugin, player).open();
            default -> { }
        }
    }

    private void saved() {
        plugin.altars().saveRecipes();
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.4f);
        render();
    }

    private void openPicker() {
        new ResultPickerMenu(plugin, player, token -> {
            recipe.result = token;
            plugin.altars().saveRecipes();
            open();
        }, this::open).open();
    }
}
