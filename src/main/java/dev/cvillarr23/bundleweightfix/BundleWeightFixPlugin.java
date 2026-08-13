package dev.cvillarr23.bundleweightfix;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.EnumSet;
import java.util.Set;

public final class BundleWeightFixPlugin extends JavaPlugin {

    private Set<Material> exemptMaterials;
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

        exemptMaterials = EnumSet.noneOf(Material.class);
        for (String name : getConfig().getStringList("exempt-items")) {
            Material material = Material.matchMaterial(name);
            if (material == null) {
                getLogger().warning("Unknown material in config exempt-items: " + name);
                continue;
            }
            exemptMaterials.add(material);
        }
        getLogger().info("Loaded " + exemptMaterials.size() + " exempt bundle item type(s), weight=" + exemptWeight);
    }

    public Set<Material> getExemptMaterials() {
        return exemptMaterials;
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
        if (exemptMaterials.contains(item.getType())) {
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
