package dev.cvillarr23.bundleweightfix;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.EnumSet;
import java.util.Set;

public final class BundleWeightFixPlugin extends JavaPlugin {

    private Set<Material> exemptMaterials;
    private boolean exemptAllSingleStackItems;
    private double exemptWeight;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadConfig();
        getServer().getPluginManager().registerEvents(new BundleClickListener(this), this);
    }

    public void reloadPluginConfig() {
        reloadConfig();
        loadConfig();
    }

    private void loadConfig() {
        exemptWeight = getConfig().getDouble("exempt-weight", 4.0);
        exemptAllSingleStackItems = getConfig().getBoolean("exempt-all-single-stack-items", true);

        exemptMaterials = EnumSet.noneOf(Material.class);
        for (String name : getConfig().getStringList("exempt-items")) {
            Material material = Material.matchMaterial(name);
            if (material == null) {
                getLogger().warning("Unknown material in config exempt-items: " + name);
                continue;
            }
            exemptMaterials.add(material);
        }
        getLogger().info("Loaded " + exemptMaterials.size() + " explicit exempt item type(s), weight=" + exemptWeight
                + ", exempt-all-single-stack-items=" + exemptAllSingleStackItems);
    }

    /**
     * Whether {@code material} should use {@link #getExemptWeight()} instead of vanilla's
     * 64/max-stack-size weight. True for anything in the explicit {@code exempt-items} list, plus
     * -- when {@code exempt-all-single-stack-items} is enabled -- any item with a vanilla max
     * stack size of 1 (potions, discs, enchanted books, saddles, etc.), EXCLUDING bundles and
     * shulker boxes, which vanilla refuses to nest inside a bundle regardless of weight; letting
     * those through here would silently bypass that hard rule instead of just the weight cap.
     */
    public boolean isExemptType(Material material) {
        if (exemptMaterials.contains(material)) {
            return true;
        }
        if (!exemptAllSingleStackItems) {
            return false;
        }
        if (material.getMaxStackSize() != 1) {
            return false;
        }
        return !isBundleOrShulkerBox(material);
    }

    private boolean isBundleOrShulkerBox(Material material) {
        String name = material.name();
        return name.equals("BUNDLE") || name.endsWith("_BUNDLE") || name.endsWith("SHULKER_BOX");
    }

    public double getExemptWeight() {
        return exemptWeight;
    }

    /**
     * Vanilla's own bundle weight for an item type: 64 / max-stack-size (max-stack-1 items,
     * like potions and discs, therefore weigh 64 -- filling the whole bundle in one item).
     * Exempt materials use the configured override instead.
     */
    public double weightOf(ItemStack item) {
        if (isExemptType(item.getType())) {
            return exemptWeight;
        }
        return 64.0 / item.getType().getMaxStackSize();
    }

    public double currentWeight(BundleMeta meta) {
        double total = 0;
        for (ItemStack item : meta.getItems()) {
            total += weightOf(item) * item.getAmount();
        }
        return total;
    }
}
