package fr.biomegems;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

/** Creation et lecture des objets "gemme" (donnees stockees dans le PersistentDataContainer). */
public final class GemItems {
    public static final int MAX_ENERGY = 5;

    public static final String KIND_ENERGY = "energy";
    public static final String KIND_REROLL = "reroll";

    private final JavaPlugin plugin;
    private final NamespacedKey typeKey;
    private final NamespacedKey energyKey;
    private final NamespacedKey kindKey;

    public GemItems(JavaPlugin plugin) {
        this.plugin = plugin;
        this.typeKey = new NamespacedKey(plugin, "gem_type");
        this.energyKey = new NamespacedKey(plugin, "gem_energy");
        this.kindKey = new NamespacedKey(plugin, "item_kind");
    }

    // ------------------------------------------------ objets utilitaires (orbes)

    public ItemStack createEnergyOrb(int amount) {
        return createUtility(KIND_ENERGY, Material.ECHO_SHARD, amount, "Orbe d'énergie", NamedTextColor.YELLOW,
                List.of("Clic droit : +" + plugin.getConfig().getInt("energy-per-orb", 1)
                                + " d'énergie pour ta gemme",
                        "Inutilisable si ta gemme est déjà pleine."));
    }

    public ItemStack createRerollOrb(int amount) {
        return createUtility(KIND_REROLL, Material.NETHER_STAR, amount, "Orbe de reroll", NamedTextColor.LIGHT_PURPLE,
                List.of("Clic droit : change ta gemme contre une autre au hasard",
                        "Nécessite d'avoir une gemme."));
    }

    private ItemStack createUtility(String kind, Material base, int amount, String name, NamedTextColor color,
                                    List<String> loreLines) {
        ItemStack item = new ItemStack(base, Math.max(1, amount));
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(kindKey, PersistentDataType.STRING, kind);
        meta.setMaxStackSize(16);
        if (plugin.getConfig().getBoolean("custom-models", false)) {
            meta.setItemModel(NamespacedKey.fromString("biomegems:" + kind));
        }
        meta.displayName(line(name, color));
        List<Component> lore = new ArrayList<>();
        for (String l : loreLines) lore.add(line(l, NamedTextColor.GRAY));
        meta.lore(lore);
        meta.setEnchantmentGlintOverride(true);
        item.setItemMeta(meta);
        return item;
    }

    public String getKind(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(kindKey, PersistentDataType.STRING);
    }

    public boolean isEnergyOrb(ItemStack item) {
        return KIND_ENERGY.equals(getKind(item));
    }

    public boolean isRerollOrb(ItemStack item) {
        return KIND_REROLL.equals(getKind(item));
    }

    public boolean isUtility(ItemStack item) {
        return getKind(item) != null;
    }

    public ItemStack create(GemType type, int energy) {
        ItemStack item = new ItemStack(Material.AMETHYST_SHARD);
        write(item, type, energy);
        return item;
    }

    public boolean isGem(ItemStack item) {
        return item != null && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(typeKey, PersistentDataType.STRING);
    }

    public GemType getType(ItemStack item) {
        String s = item.getItemMeta().getPersistentDataContainer().get(typeKey, PersistentDataType.STRING);
        return GemType.from(s);
    }

    public int getEnergy(ItemStack item) {
        Integer v = item.getItemMeta().getPersistentDataContainer().get(energyKey, PersistentDataType.INTEGER);
        return v == null ? 0 : v;
    }

    public void setEnergy(ItemStack item, int energy) {
        write(item, getType(item), energy);
    }

    private void write(ItemStack item, GemType type, int energy) {
        int e = Math.max(0, Math.min(MAX_ENERGY, energy));
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(typeKey, PersistentDataType.STRING, type.name());
        meta.getPersistentDataContainer().set(energyKey, PersistentDataType.INTEGER, e);
        meta.setMaxStackSize(1);
        // Modele du resource pack BiomeGems (assets/biomegems/items/<nom>.json)
        meta.setItemModel(NamespacedKey.fromString("biomegems:"
                + (e <= 0 ? "broken" : type.name().toLowerCase(java.util.Locale.ROOT))));

        String state = e <= 0 ? "Brisée" : (e >= MAX_ENERGY ? "Pristine" : "Énergie " + e);
        meta.displayName(line(type.display + " (" + state + ")", type.color));

        List<Component> lore = new ArrayList<>();
        lore.add(line("Énergie : " + "■".repeat(e) + "□".repeat(MAX_ENERGY - e), NamedTextColor.GRAY));
        lore.add(line("Biomes : " + type.biomeLabel, NamedTextColor.DARK_GRAY));
        lore.add(Component.empty());
        lore.add(line("Passif (main secondaire) : " + type.passive, NamedTextColor.YELLOW));
        lore.add(line("Clic droit : " + type.ability1, NamedTextColor.WHITE));
        lore.add(line("Sneak + clic droit : " + type.ability2, NamedTextColor.WHITE));
        lore.add(Component.empty());
        lore.add(line("Dans son biome : bonus passif + recharge -30 %", NamedTextColor.GREEN));
        lore.add(line("Énergie max : pouvoirs renforcés", NamedTextColor.GREEN));
        meta.lore(lore);
        meta.setEnchantmentGlintOverride(e >= MAX_ENERGY);
        item.setItemMeta(meta);
    }

    private static Component line(String text, TextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }
}
