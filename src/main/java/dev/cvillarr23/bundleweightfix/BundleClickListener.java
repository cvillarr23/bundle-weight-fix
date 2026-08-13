package dev.cvillarr23.bundleweightfix;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BundleMeta;

/**
 * Vanilla adds an item to a bundle by clicking it while the other of
 * {cursor, clicked slot} holds the bundle -- whichever side isn't the bundle
 * is the item being inserted. Vanilla then enforces its own weight cap
 * (64 / max-stack-size per item) before allowing the insert.
 *
 * This listener only steps in when the item being inserted is one of the
 * configured "exempt" materials (potions, discs, etc. -- normally weight 64,
 * i.e. one item fills the whole bundle). For everything else, vanilla's
 * default handling is left completely alone.
 */
public final class BundleClickListener implements Listener {

    private final BundleWeightFixPlugin plugin;

    public BundleClickListener(BundleWeightFixPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        ItemStack cursor = event.getCursor();
        ItemStack current = event.getCurrentItem();

        if (isBundle(cursor) && isExempt(current)) {
            if (tryInsert(cursor, current)) {
                event.setCurrentItem(current.getAmount() <= 0 ? null : current);
                event.setCursor(cursor);
                event.setCancelled(true);
                if (event.getWhoClicked() instanceof Player player) {
                    player.updateInventory();
                }
            }
            return;
        }

        if (isBundle(current) && isExempt(cursor)) {
            if (tryInsert(current, cursor)) {
                event.setCursor(cursor.getAmount() <= 0 ? null : cursor);
                event.setCurrentItem(current);
                event.setCancelled(true);
                if (event.getWhoClicked() instanceof Player player) {
                    player.updateInventory();
                }
            }
        }
    }

    private boolean isBundle(ItemStack item) {
        return item != null && item.getType() == Material.BUNDLE;
    }

    private boolean isExempt(ItemStack item) {
        return item != null && item.getType() != Material.AIR
                && plugin.getExemptMaterials().contains(item.getType());
    }

    /**
     * Moves exactly one unit of {@code source} into {@code bundle} (both passed by reference --
     * mutates bundle's ItemMeta and decrements source's amount in place), respecting the custom
     * weight cap. Returns false (no-op) if the bundle is already full.
     */
    private boolean tryInsert(ItemStack bundle, ItemStack source) {
        if (!(bundle.getItemMeta() instanceof BundleMeta meta)) {
            return false;
        }

        double weight = plugin.weightOf(source);
        if (plugin.currentWeight(meta) + weight > 64.0) {
            return false;
        }

        ItemStack single = source.clone();
        single.setAmount(1);
        meta.addItem(single);
        bundle.setItemMeta(meta);

        source.setAmount(source.getAmount() - 1);
        return true;
    }
}
