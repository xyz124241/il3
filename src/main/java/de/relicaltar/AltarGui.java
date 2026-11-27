package de.relicaltar;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * The altar GUI. It is a real crafting-table layout (InventoryType.WORKBENCH):
 * exactly 10 slots - slot 0 = result, slots 1-9 = the 3x3 grid. No extra empty slots.
 */
final class AltarGui implements InventoryHolder {

    static final int RESULT = 0;
    static final int[] CRAFT = {1, 2, 3, 4, 5, 6, 7, 8, 9};
    static final int SIZE = 10;

    private final RelicAltarPlugin plugin;
    private final AltarManager.Altar altar;
    private final Player player;
    private Inventory inv;

    AltarGui(RelicAltarPlugin plugin, AltarManager.Altar altar, Player player) {
        this.plugin = plugin;
        this.altar = altar;
        this.player = player;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inv;
    }

    static boolean isCraftSlot(int s) {
        return s >= 1 && s <= 9;
    }

    void open() {
        Component title;
        if (plugin.getConfig().getBoolean("altar.gui-texture", true)) {
            title = Component.text("\uF81D\uE000", NamedTextColor.WHITE).font(Key.key("relic", "altar"));
        } else {
            title = Component.text("Altar");
        }
        inv = Bukkit.createInventory(this, InventoryType.WORKBENCH, title);
        refresh();
        player.openInventory(inv);
        player.playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.8f, 0.8f);
    }

    private String[] cells() {
        String[] t = new String[9];
        for (int i = 0; i < 9; i++) t[i] = plugin.tokens().tokenOf(inv.getItem(CRAFT[i]));
        return t;
    }

    /** Recalculate the result preview. */
    void refresh() {
        if (altar.busy()) {
            long s = Math.max(0, (altar.endAt - System.currentTimeMillis()) / 1000);
            inv.setItem(RESULT, Ui.button(Material.BARRIER, "&cThe altar is busy",
                    "&7Forging: &f" + plugin.tokens().plainName(altar.busyToken),
                    "&7Time left: &f" + (s / 60) + "m " + (s % 60) + "s"));
            return;
        }
        AltarManager.Recipe r = plugin.altars().match(cells());
        if (r == null) {
            inv.setItem(RESULT, null);
            return;
        }
        int left = plugin.altars().left(r.result);
        if (left == 0) {
            inv.setItem(RESULT, Ui.button(Material.BARRIER, "&cLimit reached",
                    "&7" + plugin.tokens().plainName(r.result) + " can not be", "&7crafted any more."));
            return;
        }
        boolean mythic = plugin.altars().isMythic(r.result);
        ItemStack res = plugin.tokens().create(r.result, r.amount);
        res.setAmount(Math.max(1, Math.min(r.amount, res.getMaxStackSize())));
        ItemMeta meta = res.getItemMeta();
        List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
        lore.add(Component.empty());
        if (mythic) lore.add(Ui.c("&6&l✦ MYTHIC RELIC"));
        lore.add(Ui.c("&5&lClick to forge"));
        lore.add(Ui.c(left < 0 ? "&7Craft limit: &funlimited" : "&7Can be crafted &f" + left + " &7more time(s)"));
        lore.add(Ui.c(mythic
                ? "&8Spins " + (plugin.altars().delayMillis(true) / 60000L) + " min on the altar - coordinates are announced."
                : "&8Spins a few seconds on the altar, then drops."));
        meta.lore(lore);
        res.setItemMeta(meta);
        inv.setItem(RESULT, res);
    }

    void click(InventoryClickEvent e) {
        int raw = e.getRawSlot();
        boolean top = e.getClickedInventory() != null && e.getClickedInventory().equals(e.getView().getTopInventory());

        if (e.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
            e.setCancelled(true);
            return;
        }

        if (!top) {
            // click in the player's own inventory
            if (e.isShiftClick()) {
                e.setCancelled(true);
                ItemStack cur = e.getCurrentItem();
                if (cur == null || cur.getType().isAir()) return;
                for (int s : CRAFT) {
                    ItemStack in = inv.getItem(s);
                    if (in == null || in.getType().isAir()) {
                        ItemStack one = cur.clone();
                        one.setAmount(1);
                        inv.setItem(s, one);
                        cur.setAmount(cur.getAmount() - 1);
                        e.setCurrentItem(cur.getAmount() <= 0 ? null : cur);
                        break;
                    }
                }
                schedule();
            }
            return;
        }

        if (raw == RESULT) {
            e.setCancelled(true);
            craft();
            return;
        }
        if (!isCraftSlot(raw)) {
            e.setCancelled(true);
            return;
        }
        schedule();
    }

    void schedule() {
        Bukkit.getScheduler().runTask(plugin, this::refresh);
    }

    private void craft() {
        if (altar.busy()) {
            player.sendMessage(Ui.c("&8[&5Altar&8] &cThe altar is busy right now."));
            return;
        }
        AltarManager.Recipe r = plugin.altars().match(cells());
        if (r == null) return;
        if (plugin.altars().left(r.result) == 0) {
            player.sendMessage(Ui.c("&8[&5Altar&8] &cThis relic can not be crafted any more."));
            return;
        }
        for (int s : CRAFT) {
            ItemStack in = inv.getItem(s);
            if (in == null || in.getType().isAir()) continue;
            if (in.getAmount() <= 1) inv.setItem(s, null);
            else {
                in.setAmount(in.getAmount() - 1);
                inv.setItem(s, in);
            }
        }
        plugin.altars().startCraft(altar, player, r);
        player.closeInventory();
    }

    /** On close, give every grid item back. */
    void returnItems() {
        for (int s : CRAFT) {
            ItemStack in = inv.getItem(s);
            if (in == null || in.getType().isAir()) continue;
            inv.setItem(s, null);
            for (ItemStack rest : player.getInventory().addItem(in).values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), rest);
            }
        }
    }
}
