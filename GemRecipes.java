package fr.biomegems;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Recettes de craft des orbes (lues dans config.yml, section "recipes"). */
public final class GemRecipes {
    private final JavaPlugin plugin;
    private final GemItems items;
    private final List<NamespacedKey> keys = new ArrayList<>();

    public GemRecipes(JavaPlugin plugin, GemItems items) {
        this.plugin = plugin;
        this.items = items;
    }

    public void register() {
        add(GemItems.KIND_ENERGY, items.createEnergyOrb(1));
        add(GemItems.KIND_REROLL, items.createRerollOrb(1));
    }

    public void unregister() {
        for (NamespacedKey k : keys) Bukkit.removeRecipe(k);
        keys.clear();
    }

    public List<NamespacedKey> keys() {
        return keys;
    }

    private void add(String id, ItemStack base) {
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("recipes." + id);
        if (sec == null || !sec.getBoolean("enabled", true)) return;
        try {
            List<String> shape = sec.getStringList("shape");
            ConfigurationSection ing = sec.getConfigurationSection("ingredients");
            if (shape.isEmpty() || shape.size() > 3 || ing == null) {
                throw new IllegalArgumentException("shape (1-3 lignes) ou ingredients manquant");
            }
            ItemStack result = base.clone();
            result.setAmount(Math.max(1, Math.min(16, sec.getInt("amount", 1))));
            NamespacedKey key = new NamespacedKey(plugin, id + "_orb");
            ShapedRecipe recipe = new ShapedRecipe(key, result);
            recipe.shape(shape.toArray(new String[0]));
            for (String k : ing.getKeys(false)) {
                Material m = Material.matchMaterial(ing.getString(k, ""));
                if (k.length() != 1 || m == null || !m.isItem()) {
                    throw new IllegalArgumentException("ingredient invalide : " + k + " = " + ing.getString(k));
                }
                recipe.setIngredient(k.charAt(0), new RecipeChoice.MaterialChoice(m));
            }
            Bukkit.removeRecipe(key);
            Bukkit.addRecipe(recipe);
            keys.add(key);
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().warning("Recette '" + id + "' ignoree : " + ex.getMessage());
        }
    }

    /** Description lisible d'une recette (pour /gem recipes). */
    public String describe(String id) {
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("recipes." + id);
        if (sec == null || !sec.getBoolean("enabled", true)) return "désactivée";
        ConfigurationSection ing = sec.getConfigurationSection("ingredients");
        if (ing == null) return "?";
        Map<Character, Integer> count = new LinkedHashMap<>();
        for (String row : sec.getStringList("shape")) {
            for (char c : row.toCharArray()) {
                if (c != ' ') count.merge(c, 1, Integer::sum);
            }
        }
        List<String> parts = new ArrayList<>();
        for (Map.Entry<Character, Integer> e : count.entrySet()) {
            String mat = ing.getString(String.valueOf(e.getKey()), "?");
            parts.add(e.getValue() + "x " + mat.toLowerCase(Locale.ROOT).replace('_', ' '));
        }
        return String.join(", ", parts);
    }
}
