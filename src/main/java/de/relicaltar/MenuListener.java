package de.relicaltar;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;

final class MenuListener implements Listener {

    /**
     * Only the menu itself is locked. Clicking in your OWN inventory works normally
     * (so you can pick items up and put them on the cursor); shift-click and double-click are
     * cancelled because they would move items into / out of the menu.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Menu menu)) return;
        Inventory top = e.getView().getTopInventory();
        boolean topClick = e.getClickedInventory() != null && e.getClickedInventory().equals(top);
        InventoryAction a = e.getAction();
        if (topClick || e.isShiftClick() || a == InventoryAction.COLLECT_TO_CURSOR
                || a == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
            e.setCancelled(true);
        }
        menu.click(e);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrag(InventoryDragEvent e) {
        if (!(e.getInventory().getHolder() instanceof Menu)) return;
        int size = e.getView().getTopInventory().getSize();
        for (int raw : e.getRawSlots()) {
            if (raw < size) {
                e.setCancelled(true);
                return;
            }
        }
    }
}
