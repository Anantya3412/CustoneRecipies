package com.cloversmp.customrecipes;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class CustomRecipesPlugin extends JavaPlugin implements Listener {
    private static final String GREEN = "§a";
    private static final String DARK = "§2";
    private static final String WHITE = "§f";
    private static final int[] GRID = {10, 11, 12, 19, 20, 21, 28, 29, 30};
    private static final int RESULT = 24;
    private static final int SAVE = 47, CLEAR = 49, CANCEL = 51;
    private static final String BROWSER_TITLE = "§2§lCustomRecipies";
    private static final String EDITOR_TITLE = "§2§lCustomRecipies §8| §aCreate Recipe";
    private final Map<UUID, Editor> editors = new HashMap<>();
    private final Map<UUID, Integer> browserPages = new HashMap<>();
    private final Map<UUID, String> viewingRecipe = new HashMap<>();
    private File recipesFile;
    private YamlConfiguration recipes;

    @Override public void onEnable() {
        recipesFile = new File(getDataFolder(), "recipes.yml");
        if (!getDataFolder().exists()) getDataFolder().mkdirs();
        loadRecipes();
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("CloverSMP CustomRecipes enabled. Loaded " + recipes.getKeys(false).size() + " recipe entries.");
    }

    @Override public void onDisable() { editors.clear(); }

    private void loadRecipes() {
        if (!recipesFile.exists()) {
            try { recipesFile.createNewFile(); } catch (IOException e) { getLogger().severe("Could not create recipes.yml: " + e.getMessage()); }
        }
        recipes = YamlConfiguration.loadConfiguration(recipesFile);
        // Install the screenshot recipe pack automatically on first run (or an empty file).
        if (recipes.getKeys(false).isEmpty()) {
            createDefaultRecipes();
            try { recipes.save(recipesFile); }
            catch (IOException e) { getLogger().severe("Could not save default recipes: " + e.getMessage()); }
        }
        // Keep vanilla recipes intact; register only recipes owned by this plugin.
        for (String id : recipes.getKeys(false)) registerRecipe(id);
    }


    private void createDefaultRecipes() {
        // Ingredients are vanilla items. Layouts are read left-to-right, top-to-bottom.
        addDefault("string_64", Material.STRING, 64, new String[]{
                "AIR","AIR","AIR", "AIR","STRING","AIR", "AIR","AIR","AIR"});
        addDefault("golden_apple", Material.GOLDEN_APPLE, 1, new String[]{
                "AIR","AIR","AIR", "GOLD_INGOT","APPLE","GOLD_INGOT", "AIR","AIR","AIR"});
        addDefault("cobweb_2", Material.COBWEB, 2, new String[]{
                "STRING","AIR","STRING", "AIR","STRING","AIR", "STRING","AIR","STRING"});
        addDefault("anvil", Material.ANVIL, 1, new String[]{
                "IRON_INGOT","IRON_INGOT","IRON_INGOT", "AIR","IRON_INGOT","AIR", "IRON_INGOT","IRON_INGOT","IRON_INGOT"});
        addDefault("ender_chest", Material.ENDER_CHEST, 1, new String[]{
                "AIR","ENDER_CHEST","AIR", "ENDER_EYE","CHEST","ENDER_EYE", "AIR","ENDER_CHEST","AIR"});
        addDefault("black_shulker_box", Material.BLACK_SHULKER_BOX, 1, new String[]{
                "ENDER_PEARL","ENDER_PEARL","ENDER_PEARL", "ENDER_PEARL","ENDER_CHEST","ENDER_PEARL", "ENDER_PEARL","ENDER_PEARL","ENDER_PEARL"});
        addDefault("gunpowder_2", Material.GUNPOWDER, 2, new String[]{
                "AIR","AIR","AIR", "REDSTONE","FIRE_CHARGE","REDSTONE", "AIR","AIR","AIR"});
        addDefault("villager_spawn_egg", Material.VILLAGER_SPAWN_EGG, 1, new String[]{
                "AIR","BREAD","AIR", "BREAD","IRON_INGOT","BREAD", "AIR","BREAD","AIR"});
        addDefault("blaze_rod_2", Material.BLAZE_ROD, 2, new String[]{
                "AIR","BLAZE_ROD","AIR", "GOLD_INGOT","BLAZE_ROD","GOLD_INGOT", "AIR","BLAZE_ROD","AIR"});
        addDefault("nether_wart_2", Material.NETHER_WART, 2, new String[]{
                "AIR","BONE_MEAL","RED_MUSHROOM", "AIR","AIR","AIR", "AIR","AIR","AIR"});
        addDefault("chorus_fruit", Material.CHORUS_FRUIT, 1, new String[]{
                "AIR","AIR","AIR", "AIR","ENDER_PEARL","AIR", "AIR","AIR","AIR"});
        addDefault("breeze_rod_2", Material.BREEZE_ROD, 2, new String[]{
                "AIR","BREEZE_ROD","AIR", "AIR","COPPER_INGOT","AIR", "AIR","BREEZE_ROD","AIR"});
        addDefault("honey_block_4", Material.HONEY_BLOCK, 4, new String[]{
                "AIR","HONEY_BOTTLE","AIR", "HONEY_BOTTLE","GLASS_BOTTLE","HONEY_BOTTLE", "AIR","HONEY_BOTTLE","AIR"});
        addDefault("piston_4", Material.PISTON, 4, new String[]{
                "AIR","OAK_PLANKS","AIR", "AIR","IRON_INGOT","AIR", "AIR","REDSTONE","AIR"});
        addDefault("wither_skeleton_skull", Material.WITHER_SKELETON_SKULL, 1, new String[]{
                "WITHER_SKELETON_SKULL","COAL_BLOCK","WITHER_SKELETON_SKULL", "COAL_BLOCK","IRON_INGOT","COAL_BLOCK", "WITHER_SKELETON_SKULL","COAL_BLOCK","WITHER_SKELETON_SKULL"});
    }

    private void addDefault(String id, Material output, int amount, String[] ingredientNames) {
        List<ItemStack> ingredients = new ArrayList<>(9);
        for (String name : ingredientNames) {
            Material material = Material.matchMaterial(name);
            ingredients.add(material == null || material.isAir() ? new ItemStack(Material.AIR) : new ItemStack(material));
        }
        recipes.set(id + ".result", new ItemStack(output, amount));
        recipes.set(id + ".ingredients", ingredients);
    }

    private void registerRecipe(String id) {
        ConfigurationSection section = recipes.getConfigurationSection(id);
        if (section == null) return;
        ItemStack output = section.getItemStack("result");
        if (output == null || output.getType().isAir()) return;
        List<?> raw = section.getList("ingredients");
        if (raw == null || raw.size() != 9) return;
        ItemStack[] ingredients = new ItemStack[9];
        for (int i = 0; i < 9; i++) if (raw.get(i) instanceof ItemStack item && !item.getType().isAir()) ingredients[i] = item.clone();
        String[] rows = new String[3];
        for (int row = 0; row < 3; row++) {
            StringBuilder line = new StringBuilder();
            for (int col = 0; col < 3; col++) line.append(ingredients[row * 3 + col] == null ? ' ' : (char) ('A' + row * 3 + col));
            rows[row] = line.toString();
        }
        // Bukkit requires a non-empty, trimmed shaped pattern.
        int top = 0, bottom = 2, left = 0, right = 2;
        while (top <= bottom && rows[top].isBlank()) top++;
        while (bottom >= top && rows[bottom].isBlank()) bottom--;
        while (left <= right && columnBlank(rows, left, top, bottom)) left++;
        while (right >= left && columnBlank(rows, right, top, bottom)) right--;
        if (top > bottom || left > right) return;
        String[] shape = new String[bottom - top + 1];
        for (int r = top; r <= bottom; r++) shape[r - top] = rows[r].substring(left, right + 1);
        ShapedRecipe recipe = new ShapedRecipe(new NamespacedKey(this, safeKey(id)), output.clone());
        recipe.shape(shape);
        for (int r = top; r <= bottom; r++) for (int c = left; c <= right; c++) { int i = r * 3 + c; if (ingredients[i] != null) recipe.setIngredient((char) ('A' + i), ingredients[i].getType()); }
        try { Bukkit.addRecipe(recipe); } catch (IllegalArgumentException ex) { getLogger().warning("Could not register recipe " + id + ": " + ex.getMessage()); }
    }

    private boolean columnBlank(String[] rows, int col, int top, int bottom) {
        for (int r = top; r <= bottom; r++) if (rows[r].charAt(col) != ' ') return false;
        return true;
    }

    private String safeKey(String id) { return id.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9/._-]", "_"); }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase(Locale.ROOT);
        if (cmd.equals("recipes")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
            openBrowser(p, 0); return true;
        }
        if (cmd.equals("recipycreate")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
            if (!p.hasPermission("cloverrecipes.create")) { p.sendMessage("§cYou do not have permission."); return true; }
            openEditor(p); return true;
        }
        if (cmd.equals("customrecipes")) {
            if (!sender.hasPermission("cloverrecipes.admin")) { sender.sendMessage("§cNo permission."); return true; }
            if (args.length == 0) { sender.sendMessage("§a/customrecipes reload §7| §a/customrecipes list"); return true; }
            if (args[0].equalsIgnoreCase("reload")) { loadRecipes(); sender.sendMessage("§aCloverSMP recipes reloaded."); return true; }
            if (args[0].equalsIgnoreCase("list")) { sender.sendMessage("§aCustom recipes: §f" + String.join(", ", recipes.getKeys(false))); return true; }
        }
        return true;
    }

    private void openBrowser(Player p, int page) {
        // Preserve the order in recipes.yml: String, Golden Apple, Cobwebs, etc.
        List<String> ids = new ArrayList<>(recipes.getKeys(false));
        int maxPage = Math.max(0, (ids.size() - 1) / 45);
        page = Math.max(0, Math.min(page, maxPage));
        browserPages.put(p.getUniqueId(), page);
        Inventory inv = Bukkit.createInventory(null, 54, BROWSER_TITLE);
        // Dark-green frame with a clean 7-column recipe display.
        for (int i = 0; i < 54; i++) inv.setItem(i, button(
                (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) ? Material.GREEN_STAINED_GLASS_PANE : Material.BLACK_STAINED_GLASS_PANE,
                "§r"));
        int[] displaySlots = {10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34,37,38,39,40,41,42,43};
        for (int i = 0; i < displaySlots.length; i++) {
            int index = page * displaySlots.length + i;
            if (index >= ids.size()) break;
            String id = ids.get(index);
            ItemStack result = recipes.getItemStack(id + ".result");
            if (result == null || result.getType().isAir()) continue;
            ItemStack icon = result.clone();
            ItemMeta meta = icon.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("§a§l" + niceName(id));
                meta.setLore(List.of("§8✦ §7Custom crafting recipe", "", "§eClick to view ingredients", "§2CloverSMP"));
                icon.setItemMeta(meta);
            }
            inv.setItem(displaySlots[i], icon);
        }
        inv.setItem(4, button(Material.LIME_DYE, "§a§lCustomRecipies", "§7Browse all custom crafting recipes", "§8Recipes: §f" + ids.size()));
        inv.setItem(45, button(Material.ARROW, "§aPrevious Page"));
        inv.setItem(49, button(Material.BARRIER, "§cClose Menu"));
        inv.setItem(53, button(Material.ARROW, "§aNext Page"));
        p.openInventory(inv);
    }

    private void openRecipeView(Player p, String id) {
        Inventory inv = Bukkit.createInventory(null, 45, "§2§lCustomRecipies §8| §a" + niceName(id));
        List<?> raw = recipes.getList(id + ".ingredients");
        if (raw != null && raw.size() == 9) for (int i = 0; i < 9; i++) if (raw.get(i) instanceof ItemStack item && !item.getType().isAir()) inv.setItem(new int[]{10,11,12,19,20,21,28,29,30}[i], item.clone());
        inv.setItem(24, recipes.getItemStack(id + ".result"));
        inv.setItem(40, button(Material.ARROW, "§aBack to Recipes"));
        fillExcept(inv, Set.of(10,11,12,19,20,21,28,29,30,24,40));
        viewingRecipe.put(p.getUniqueId(), id);
        p.openInventory(inv);
    }

    private void openEditor(Player p) {
        Inventory inv = Bukkit.createInventory(null, 54, EDITOR_TITLE);
        fill(inv, 0, 54);
        for (int slot : GRID) inv.setItem(slot, null);
        inv.setItem(RESULT, null);
        inv.setItem(46, button(Material.PAPER, "§eRecipe Editor", "§7Place ingredients in the 3x3 grid.", "§7Place the output in the result slot."));
        inv.setItem(SAVE, button(Material.LIME_DYE, "§a§lSave Recipe", "§7Save and register this recipe"));
        inv.setItem(CLEAR, button(Material.BARRIER, "§cClear Grid"));
        inv.setItem(CANCEL, button(Material.RED_DYE, "§cCancel"));
        editors.put(p.getUniqueId(), new Editor());
        p.openInventory(inv);
    }

    @EventHandler public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        String title = e.getView().getTitle();
        if (title.equals(BROWSER_TITLE)) {
            e.setCancelled(true);
            if (e.getClickedInventory() != e.getView().getTopInventory()) return;
            int slot = e.getRawSlot();
            if (slot == 49) { p.closeInventory(); return; }
            if (slot == 45) { openBrowser(p, browserPages.getOrDefault(p.getUniqueId(), 0) - 1); return; }
            if (slot == 53) { openBrowser(p, browserPages.getOrDefault(p.getUniqueId(), 0) + 1); return; }
            int[] displaySlots = {10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34,37,38,39,40,41,42,43};
            for (int i = 0; i < displaySlots.length; i++) if (slot == displaySlots[i]) {
                List<String> ids = new ArrayList<>(recipes.getKeys(false));
                int index = browserPages.getOrDefault(p.getUniqueId(), 0) * displaySlots.length + i;
                if (index < ids.size()) openRecipeView(p, ids.get(index));
                break;
            }
            return;
        }
        if (title.startsWith("§2§lCustomRecipies §8| §a") && !title.equals(EDITOR_TITLE)) {
            e.setCancelled(true);
            if (e.getRawSlot() == 40) openBrowser(p, browserPages.getOrDefault(p.getUniqueId(), 0));
            return;
        }
        if (title.equals(EDITOR_TITLE)) {
            int raw = e.getRawSlot();
            if (e.getClickedInventory() != e.getView().getTopInventory()) { return; }
            e.setCancelled(true);
            if (raw == SAVE) { saveEditor(p, e.getView().getTopInventory()); return; }
            if (raw == CLEAR) { for (int slot : GRID) e.getView().getTopInventory().setItem(slot, null); e.getView().getTopInventory().setItem(RESULT, null); return; }
            if (raw == CANCEL) { editors.remove(p.getUniqueId()); p.closeInventory(); return; }
            if (isEditable(raw)) {
                ItemStack cursor = e.getCursor();
                ItemStack current = e.getView().getTopInventory().getItem(raw);
                e.getView().getTopInventory().setItem(raw, cursor == null || cursor.getType().isAir() ? null : cursor.clone());
                e.getView().setCursor(current == null ? null : current.clone());
            }
        }
    }

    @EventHandler public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTitle().equals(EDITOR_TITLE)) {
            for (int slot : e.getRawSlots()) if (slot < 54 && !isEditable(slot)) { e.setCancelled(true); return; }
        }
    }

    @EventHandler public void onClose(InventoryCloseEvent e) {
        String title = e.getView().getTitle();
        if (title.equals(EDITOR_TITLE)) editors.remove(e.getPlayer().getUniqueId());
    }

    private boolean isEditable(int slot) { for (int s : GRID) if (s == slot) return true; return slot == RESULT; }

    private void saveEditor(Player p, Inventory inv) {
        ItemStack result = inv.getItem(RESULT);
        if (result == null || result.getType().isAir()) { p.sendMessage("§cPut an output item in the result slot first."); return; }
        List<ItemStack> ingredients = new ArrayList<>(9);
        boolean any = false;
        for (int slot : GRID) { ItemStack item = inv.getItem(slot); if (item == null || item.getType().isAir()) ingredients.add(new ItemStack(Material.AIR)); else { ingredients.add(item.clone()); any = true; } }
        if (!any) { p.sendMessage("§cAdd at least one ingredient."); return; }
        String id = safeKey(result.getType().name().toLowerCase(Locale.ROOT) + "_" + (System.currentTimeMillis() % 100000));
        recipes.set(id + ".result", result.clone());
        recipes.set(id + ".ingredients", ingredients);
        try { recipes.save(recipesFile); } catch (IOException ex) { p.sendMessage("§cCould not save recipe: " + ex.getMessage()); return; }
        registerRecipe(id);
        editors.remove(p.getUniqueId());
        p.closeInventory();
        p.sendMessage("§aRecipe saved and registered: §f" + niceName(id));
    }

    private ItemStack button(Material type, String name, String... lore) {
        ItemStack item = new ItemStack(type); ItemMeta meta = item.getItemMeta();
        if (meta != null) { meta.setDisplayName(name); if (lore.length > 0) meta.setLore(Arrays.asList(lore)); item.setItemMeta(meta); }
        return item;
    }
    private void fill(Inventory inv, int from, int to) { for (int i = from; i < to; i++) if (inv.getItem(i) == null) inv.setItem(i, button(Material.GRAY_STAINED_GLASS_PANE, "§8")); }
    private void fillExcept(Inventory inv, Set<Integer> keep) { for (int i = 0; i < inv.getSize(); i++) if (!keep.contains(i)) inv.setItem(i, button(Material.GRAY_STAINED_GLASS_PANE, "§8")); }
    private String niceName(String id) { String s = id.replace('_', ' '); return s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1); }
    private static final class Editor { }
}
