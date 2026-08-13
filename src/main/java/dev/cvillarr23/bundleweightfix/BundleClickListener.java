package dev.cvillarr23.bundleweightfix;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BundleMeta;

import java.util.List;

/**
 * v0.2.0 only cancelled+redid the click when the item being inserted was exempt, letting vanilla
 * handle everything else (including every removal). That doesn't work: vanilla always recomputes
 * a bundle's weight fresh from its contents using each item's REAL hardcoded weight -- there's no
 * lever to persist a different value anywhere vanilla reads from (confirmed against paper-api:
 * BundleContents/BundleMeta/DataComponentTypes expose no weight field at all). So the moment
 * vanilla's own click handling runs for a bundle -- even just to check "is there room" on a
 * later, unrelated click -- it silently reverts to treating every max-stack-1 item as weight 64,
 * which is exactly what was observed (an exempt item "instantly filling" a bundle).
 *
 * The only way to make an override stick is to never let vanilla's bundle logic run at all: this
 * listener now intercepts and fully re-implements EVERY click that adds to or removes from a
 * bundle (not just exempt-item inserts), computing weight itself throughout.
 *
 * Known gaps: only the single-item left/right click interaction is handled. Shift-click,
 * number-key hotbar swaps, and drag-based bundle interactions aren't covered and still fall
 * through to vanilla (which will use its own, real weight for those specific actions).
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

        boolean cursorIsBundle = isBundle(cursor);
        boolean currentIsBundle = isBundle(current);

        // Both sides a bundle (or neither): not a store/retrieve interaction, e.g. a plain
        // inventory swap of two bundles, or a normal click with no bundle involved at all.
        if (cursorIsBundle == currentIsBundle) {
            return;
        }

        if (cursorIsBundle) {
            if (isEmpty(current)) {
                // Empty-cursor click on a bundle: retrieve its last item, if it has any.
                // If it's empty, leave this click alone -- vanilla just picks the bundle up.
                if (tryRemove(cursor, event)) {
                    finish(event);
                }
                return;
            }
            if (tryInsert(cursor, current)) {
                event.setCurrentItem(current.getAmount() <= 0 ? null : current);
                event.setCursor(cursor);
                finish(event);
            }
            return;
        }

        // currentIsBundle
        if (isEmpty(cursor)) {
            if (tryRemove(current, event)) {
                finish(event);
            }
            return;
        }
        if (tryInsert(current, cursor)) {
            event.setCursor(cursor.getAmount() <= 0 ? null : cursor);
            event.setCurrentItem(current);
            finish(event);
        }
    }

    private void finish(InventoryClickEvent event) {
        event.setCancelled(true);
        if (event.getWhoClicked() instanceof Player player) {
            player.updateInventory();
        }
    }

    private boolean isBundle(ItemStack item) {
        return item != null && item.getType() == Material.BUNDLE;
    }

    private boolean isEmpty(ItemStack item) {
        return item == null || item.getType() == Material.AIR;
    }

    /**
     * Moves exactly one unit of {@code source} into {@code bundle} (both passed by reference --
     * mutates bundle's ItemMeta and decrements source's amount in place), using this plugin's own
     * weight formula throughout (never vanilla's). Returns false (no-op) if already full.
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

    /**
     * Pops the most-recently-added item out of {@code bundle} onto the clicker's cursor (both
     * passed by reference). Returns false (no-op) if the bundle has nothing in it.
     */
    private boolean tryRemove(ItemStack bundle, InventoryClickEvent event) {
        if (!(bundle.getItemMeta() instanceof BundleMeta meta) || !meta.hasItems()) {
            return false;
        }

        List<ItemStack> items = meta.getItems();
        ItemStack last = items.get(items.size() - 1).clone();

        meta.setItems(items.subList(0, items.size() - 1));
        bundle.setItemMeta(meta);

        event.setCursor(last);
        return true;
    }
}
