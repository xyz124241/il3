package de.relicaltar;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/** /relics - shows every relic that can be forged at an altar, with the recipe and what you already carry. */
final class RelicBookMenu extends Menu {

    private static final int PER_PAGE = 45;
    private static final int[] GRID = {10, 11, 12, 19, 20, 21, 28, 29, 30};

    private final RelicAltarPlugin plugin;
    private final Player player;
    private int page = 0;
    private boolean onlyReady = false;
    private AltarManager.Recipe detail = null;
    private List<AltarManager.Recipe> shown = new ArrayList<>();

    RelicBookMenu(RelicAltarPlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
    }

    void open() {
        if (detail != null) buildDetail(); else buildList();
        player.openInventory(inv);
    }

    private boolean ready(AltarManager.Recipe r) {
        return plugin.altars().left(r.result) != 0 && plugin.altars().hasIngredients(player, r);
    }

    private void buildList() {
        inv = Bukkit.createInventory(this, 54, Component.text("Relics you can forge"));
        List<AltarManager.Recipe> list = new ArrayList<>();
        for (AltarManager.Recipe r : plugin.altars().recipes()) {
            if (r.result == null || !plugin.tokens().valid(r.result)) continue;
            if (onlyReady && !ready(r)) continue;
            list.add(r);
        }
        shown = list;
        int pages = Math.max(1, (int) Math.ceil(list.size() / (double) PER_PAGE));
        page = Math.max(0, Math.min(page, pages - 1));

        for (int i = 0; i < PER_PAGE; i++) {
            int idx = page * PER_PAGE + i;
            if (idx >= list.size()) break;
            AltarManager.Recipe r = list.get(idx);
            ItemStack it = plugin.tokens().create(r.result, r.amount);
            it.setAmount(Math.max(1, Math.min(r.amount, it.getMaxStackSize())));
            ItemMeta meta = it.getItemMeta();
            int left = plugin.altars().left(r.result);
            boolean mythic = plugin.altars().isMythic(r.result);
            boolean has = plugin.altars().hasIngredients(player, r);
            List<Component> lore = new ArrayList<>();
            if (meta.lore() != null) lore.addAll(meta.lore());
            lore.add(Component.empty());
            if (mythic) lore.add(Ui.c("&6&l✦ MYTHIC RELIC"));
            if (left == 0) lore.add(Ui.c("&c&lSOLD OUT &7- can not be crafted any more"));
            else lore.add(Ui.c(left < 0 ? "&7Can be crafted: &funlimited" : "&7Can still be crafted: &f" + left + "x"));
            lore.add(Ui.c(has ? "&a✔ You have all ingredients" : "&c✘ You are missing ingredients"));
            lore.add(Ui.c("&eClick to see the recipe"));
            meta.lore(lore);
            it.setItemMeta(meta);
            inv.setItem(i, it);
        }
        inv.setItem(45, Ui.button(Material.ARROW, "&e<< Previous"));
        inv.setItem(49, Ui.button(Material.PAPER, "&fPage " + (page + 1) + " / " + pages, "&7" + list.size() + " relic(s)"));
        inv.setItem(50, Ui.button(onlyReady ? Material.LIME_DYE : Material.GRAY_DYE,
                onlyReady ? "&aShowing: only what you can craft now" : "&7Showing: all relics",
                "&eClick to toggle"));
        inv.setItem(53, Ui.button(Material.ARROW, "&eNext >>"));
    }

    private void buildDetail() {
        AltarManager.Recipe r = detail;
        inv = Bukkit.createInventory(this, 45, Component.text("Recipe: " + plugin.tokens().plainName(r.result)));
        ItemStack fill = Ui.filler();
        for (int i = 0; i < 45; i++) inv.setItem(i, fill);
        for (int i = 0; i < 9; i++) {
            String t = r.grid[i];
            if (t == null) continue;
            ItemStack it = plugin.tokens().create(t, 1);
            ItemMeta meta = it.getItemMeta();
            List<Component> lore = new ArrayList<>();
            if (meta.lore() != null) lore.addAll(meta.lore());
            int have = plugin.altars().countOf(player, t);
            lore.add(Component.empty());
            lore.add(Ui.c(have > 0 ? "&aYou carry: &f" + have : "&cYou carry: &f0"));
            meta.lore(lore);
            it.setItemMeta(meta);
            inv.setItem(GRID[i], it);
        }
        inv.setItem(23, Ui.button(Material.ARROW, "&7Forge on an altar"));
        ItemStack res = plugin.tokens().create(r.result, r.amount);
        res.setAmount(Math.max(1, Math.min(r.amount, res.getMaxStackSize())));
        inv.setItem(24, res);
        inv.setItem(40, Ui.button(Material.ARROW, "&e<< Back"));
    }

    @Override
    void click(InventoryClickEvent e) {
        if (e.getClickedInventory() != inv) return;
        int slot = e.getRawSlot();
        if (detail != null) {
            if (slot == 40) {
                detail = null;
                open();
            }
            return;
        }
        if (slot < PER_PAGE) {
            int idx = page * PER_PAGE + slot;
            if (idx < shown.size()) {
                detail = shown.get(idx);
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
                open();
            }
            return;
        }
        switch (slot) {
            case 45 -> { page--; open(); }
            case 53 -> { page++; open(); }
            case 50 -> { onlyReady = !onlyReady; page = 0; open(); }
            default -> { }
        }
    }
}
