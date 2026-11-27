package de.relicaltar;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * A token is the unique item id used in recipes and limits:
 * "mc:MATERIAL", "mc:POTION#minecraft:strong_healing" (potions keep their type), "aci:id",
 * "relic:sense", "relic:altar".
 */
final class Tokens {
    static final String SENSE = "relic:sense";
    static final String ALTAR = "relic:altar";

    private static final Set<Material> POTIONISH = EnumSet.of(
            Material.POTION, Material.SPLASH_POTION, Material.LINGERING_POTION, Material.TIPPED_ARROW);

    private final RelicAltarPlugin plugin;

    Tokens(RelicAltarPlugin plugin) {
        this.plugin = plugin;
    }

    String tokenOf(ItemStack st) {
        if (st == null || st.getType().isAir()) return null;
        if (plugin.sense().isSense(st)) return SENSE;
        if (plugin.altars().isAltarItem(st)) return ALTAR;
        String id = plugin.aci().idOf(st);
        if (id != null) return "aci:" + id;
        if (POTIONISH.contains(st.getType()) && st.hasItemMeta() && st.getItemMeta() instanceof PotionMeta pm) {
            PotionType pt = pm.getBasePotionType();
            if (pt != null) return "mc:" + st.getType().name() + "#" + pt.getKey();
        }
        return "mc:" + st.getType().name();
    }

    /** Material part of an "mc:" token (without the potion type). */
    private static String materialPart(String token) {
        String body = token.startsWith("mc:") ? token.substring(3) : token;
        int h = body.indexOf('#');
        return h < 0 ? body : body.substring(0, h);
    }

    private static String extraPart(String token) {
        int h = token.indexOf('#');
        return h < 0 ? null : token.substring(h + 1);
    }

    ItemStack create(String token, int amount) {
        if (token == null) return new ItemStack(Material.AIR);
        int a = Math.max(1, amount);
        if (token.equals(SENSE)) return plugin.sense().create();
        if (token.equals(ALTAR)) return plugin.altars().createAltarItem(a);
        if (token.startsWith("aci:")) return plugin.aci().create(token.substring(4), a);
        Material m = Material.matchMaterial(materialPart(token));
        if (m == null || !m.isItem()) return Ui.button(Material.BARRIER, "&cInvalid: " + token);
        ItemStack st = new ItemStack(m, Math.min(a, m.getMaxStackSize()));
        String extra = extraPart(token);
        if (extra != null && POTIONISH.contains(m)) {
            NamespacedKey key = NamespacedKey.fromString(extra);
            PotionType pt = key == null ? null : Registry.POTION.get(key);
            if (pt != null && st.getItemMeta() instanceof PotionMeta pm) {
                pm.setBasePotionType(pt);
                st.setItemMeta(pm);
            }
        }
        return st;
    }

    String plainName(String token) {
        if (token == null) return "-";
        if (token.equals(SENSE)) return "Scythe";
        if (token.equals(ALTAR)) return "Altar";
        if (token.startsWith("aci:")) return plugin.aci().plainName(token.substring(4));
        String name = Ui.pretty(materialPart(token));
        String extra = extraPart(token);
        if (extra != null) {
            int c = extra.indexOf(':');
            name += " (" + Ui.pretty(c < 0 ? extra : extra.substring(c + 1)) + ")";
        }
        return name;
    }

    boolean valid(String token) {
        if (token == null) return false;
        if (token.equals(SENSE) || token.equals(ALTAR)) return true;
        if (token.startsWith("aci:")) return plugin.aci().exists(token.substring(4));
        Material m = Material.matchMaterial(materialPart(token));
        if (m == null || !m.isItem()) return false;
        String extra = extraPart(token);
        if (extra != null) {
            NamespacedKey key = NamespacedKey.fromString(extra);
            return key != null && Registry.POTION.get(key) != null;
        }
        return true;
    }

    /** Custom item = Scythe, Altar, ACI or any item with its own data / its own item_model. */
    boolean isCustom(ItemStack st) {
        if (st == null || st.getType().isAir()) return false;
        String t = tokenOf(st);
        if (t != null && !t.startsWith("mc:")) return true;
        ItemMeta meta = st.getItemMeta();
        if (meta == null) return false;
        return !meta.getPersistentDataContainer().isEmpty() || meta.hasItemModel();
    }

    /** All selectable custom tokens (for the result picker). */
    List<String> customTokens() {
        List<String> out = new ArrayList<>();
        out.add(SENSE);
        out.add(ALTAR);
        for (String id : plugin.aci().ids()) out.add("aci:" + id);
        return out;
    }
}
