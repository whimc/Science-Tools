package edu.whimc.sciencetools.gui;

import edu.whimc.sciencetools.ScienceTools;
import edu.whimc.sciencetools.models.sciencetool.NumericScienceTool;
import edu.whimc.sciencetools.models.sciencetool.PlayerToolState;
import edu.whimc.sciencetools.models.sciencetool.RecentReading;
import edu.whimc.sciencetools.models.sciencetool.ScienceTool;
import edu.whimc.sciencetools.utils.Utils;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

/**
 * Tricorder-activated chest GUI for running science tools at the player's location.
 */
public class ScienceToolGui implements Listener {

    private static final String PERMISSION = "sciencetools.user";
    private static final Material DEFAULT_ICON = Material.STONE;
    private static final int TOOLS_PER_PAGE = 18;
    private static final int PREVIOUS_SLOT = 45;
    private static final int NEXT_SLOT = 53;
    private static final int HISTORY_SLOT = 0;
    private static final int BACK_SLOT = 18;
    private static final int FIRST_READING_SLOT = 11;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MMM d, HH:mm:ss z", Locale.ENGLISH)
            .withZone(ZoneId.systemDefault());

    private static final Map<String, Material> DEFAULT_ITEMS = new HashMap<>();
    private static final Map<String, String> DEFAULT_LORE = new HashMap<>();

    static {
        DEFAULT_ITEMS.put("ALTITUDE", Material.LADDER);
        DEFAULT_ITEMS.put("AIRFLOW", materialOr("WIND_CHARGE", Material.WHITE_WOOL));
        DEFAULT_ITEMS.put("ATMOSPHERE", Material.GLASS);
        DEFAULT_ITEMS.put("GRAVITY", Material.ANVIL);
        DEFAULT_ITEMS.put("HUMIDITY", Material.SPONGE);
        DEFAULT_ITEMS.put("MAGNETIC_FIELD", Material.COMPASS);
        DEFAULT_ITEMS.put("OXYGEN", Material.TURTLE_HELMET);
        DEFAULT_ITEMS.put("PRESSURE", Material.PISTON);
        DEFAULT_ITEMS.put("RADIATION", Material.GLOWSTONE);
        DEFAULT_ITEMS.put("COSMICRAYS", Material.NETHER_STAR);
        DEFAULT_ITEMS.put("RADIUS", Material.ENDER_PEARL);
        DEFAULT_ITEMS.put("ROTATIONAL_PERIOD", Material.CLOCK);
        DEFAULT_ITEMS.put("TECTONIC", Material.MAGMA_BLOCK);
        DEFAULT_ITEMS.put("TEMPERATURE", Material.BLAZE_POWDER);
        DEFAULT_ITEMS.put("TIDES", Material.PRISMARINE);
        DEFAULT_ITEMS.put("TILT", Material.LEVER);
        DEFAULT_ITEMS.put("YEAR", Material.SUNFLOWER);
        DEFAULT_ITEMS.put("SCALE", materialOr("CARTOGRAPHY_TABLE", Material.MAP));

        DEFAULT_LORE.put("ALTITUDE", "How high up you are");
        DEFAULT_LORE.put("AIRFLOW", "How fast the wind is blowing");
        DEFAULT_LORE.put("ATMOSPHERE", "What gases are in the air");
        DEFAULT_LORE.put("GRAVITY", "How hard things get pulled down");
        DEFAULT_LORE.put("HUMIDITY", "How much water is in the air");
        DEFAULT_LORE.put("MAGNETIC_FIELD", "How strong magnets work here");
        DEFAULT_LORE.put("OXYGEN", "How much oxygen you can breathe");
        DEFAULT_LORE.put("PRESSURE", "How hard the air is pushing");
        DEFAULT_LORE.put("RADIATION", "How much harmful energy is here");
        DEFAULT_LORE.put("COSMICRAYS", "Tiny space particles hitting here");
        DEFAULT_LORE.put("RADIUS", "How big this world is");
        DEFAULT_LORE.put("ROTATIONAL_PERIOD", "How long a day lasts here");
        DEFAULT_LORE.put("TECTONIC", "How much the ground shakes");
        DEFAULT_LORE.put("TEMPERATURE", "How hot or cold it is");
        DEFAULT_LORE.put("TIDES", "How much water rises and falls");
        DEFAULT_LORE.put("TILT", "How tipped this world is");
        DEFAULT_LORE.put("YEAR", "How long a year lasts here");
        DEFAULT_LORE.put("SCALE", "How big or small things are here");
    }

    private final TricorderManager tricorderManager;

    /**
     * Constructs the GUI listener.
     *
     * @param tricorderManager Identifies the Tricorder used to open this GUI.
     */
    public ScienceToolGui(TricorderManager tricorderManager) {
        this.tricorderManager = tricorderManager;
    }

    /**
     * Open the science tools GUI for a player.
     *
     * @param player The player who will see the GUI.
     */
    public void open(Player player) {
        openTools(player, 0);
    }

    private void openTools(Player player, int requestedPage) {
        FileConfiguration config = ScienceTools.getInstance().getConfig();
        if (!player.hasPermission(PERMISSION) || !config.getBoolean("gui.enabled", true)) {
            return;
        }
        List<ScienceTool> tools = GuiVisibility.visibleTools(player);
        int lastPage = Math.max(0, tools.size() - 1) / TOOLS_PER_PAGE;
        int page = Math.max(0, Math.min(requestedPage, lastPage));
        int start = page * TOOLS_PER_PAGE;
        int count = Math.min(TOOLS_PER_PAGE, tools.size() - start);
        int size = tools.size() > TOOLS_PER_PAGE ? 54 : Math.max(9, ((count + 2) / 3) * 9);
        String title = Utils.colored(config.getString("gui.title", "Science Tools"));

        Holder holder = new Holder(false, page);
        Inventory inventory = holder.create(size, title);
        inventory.setItem(HISTORY_SLOT, historyBook(recent(player), false));
        if (tools.isEmpty()) {
            inventory.setItem(4, item(Material.PAPER, "&7No tools available here",
                    List.of("&fOpen the book to see past readings.")));
        }

        if (page > 0) {
            inventory.setItem(PREVIOUS_SLOT, item(Material.ARROW, "&aPrevious tools", List.of()));
        }
        if (start + count < tools.size()) {
            inventory.setItem(NEXT_SLOT, item(Material.ARROW, "&aMore tools", List.of()));
        }

        for (int i = 0; i < count; i++) {
            int slot = toolSlot(i);
            ScienceTool tool = tools.get(start + i);
            inventory.setItem(slot, iconFor(tool, player));
            holder.toolsBySlot.put(slot, tool);
        }

        player.openInventory(inventory);
    }

    /**
     * Opens the GUI when a player right-clicks the configured trigger item.
     *
     * @param event The interact event.
     */
    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();
        if (!this.tricorderManager.isTricorder(item)) {
            return;
        }

        event.setCancelled(true);
        open(player);
    }

    /**
     * Left-click measures. Shift-click cycles units. Items cannot be taken.
     *
     * @param event The inventory click event.
     */
    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof Holder)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        Inventory top = event.getInventory();
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= top.getSize()) {
            return;
        }

        Holder holder = (Holder) top.getHolder();
        Player player = (Player) event.getWhoClicked();
        if (!player.hasPermission(PERMISSION)) {
            return;
        }
        if (holder.history) {
            if (slot == BACK_SLOT && event.getClick() == ClickType.LEFT && top.getItem(slot) != null) {
                afterClick(holder, player, () -> openTools(player, holder.page));
            }
            return;
        }
        if (event.getClick() == ClickType.LEFT && top.getItem(slot) != null) {
            if (slot == HISTORY_SLOT) {
                afterClick(holder, player, () -> openHistory(player, holder.page));
                return;
            }
            if (slot == PREVIOUS_SLOT || slot == NEXT_SLOT) {
                int page = holder.page + (slot == PREVIOUS_SLOT ? -1 : 1);
                afterClick(holder, player, () -> openTools(player, page));
                return;
            }
        }

        ScienceTool tool = holder.toolsBySlot.get(slot);
        if (tool == null) {
            return;
        }
        if (event.isShiftClick()) {
            cycleUnit(player, top, slot, tool);
        } else if (event.getClick() == ClickType.LEFT) {
            afterClick(holder, player, () -> {
                // Recheck after a possible config reload or change of world while the menu was open.
                if (ScienceTools.getInstance().getToolManager().getTool(tool.getToolKey()) != tool
                        || GuiVisibility.isHidden(tool.getToolKey(), player.getWorld().getName())
                        || !ScienceTools.getInstance().getConfig().getBoolean("gui.enabled", true)) {
                    player.closeInventory();
                    openTools(player, holder.page);
                    return;
                }
                player.closeInventory();
                tool.measure(player);
            });
        }
    }

    // Bukkit requires opening or closing inventories outside InventoryClickEvent.
    private void afterClick(Holder holder, Player player, Runnable action) {
        Bukkit.getScheduler().runTask(ScienceTools.getInstance(), () -> {
            if (!holder.closed && player.isOnline() && player.hasPermission(PERMISSION)) {
                action.run();
            }
        });
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof Holder) {
            ((Holder) event.getInventory().getHolder()).closed = true;
        }
    }

    private void cycleUnit(Player player, Inventory top, int slot, ScienceTool tool) {
        if (!(tool instanceof NumericScienceTool)
                || ((NumericScienceTool) tool).getConversions().isEmpty()) {
            Utils.msg(player, "&7This tool has only one unit.");
            return;
        }
        NumericScienceTool numeric = (NumericScienceTool) tool;
        String unit = ScienceTools.getInstance().getPlayerToolState().cycleUnit(player, numeric);
        top.setItem(slot, iconFor(numeric, player));
        player.updateInventory();
        Utils.msg(player, "&7Unit set to &b" + unit);
    }

    /**
     * Prevents dragging items out of the GUI.
     *
     * @param event The inventory drag event.
     */
    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof Holder) {
            event.setCancelled(true);
        }
    }

    // Six rows of three tools in columns 2, 4 and 6, leaving the corners for navigation.
    static int toolSlot(int index) {
        return (index / 3) * 9 + 2 + (index % 3) * 2;
    }

    private static Material materialOr(String name, Material fallback) {
        Material material = Material.matchMaterial(name);
        return material == null ? fallback : material;
    }

    private ItemStack iconFor(ScienceTool tool, Player player) {
        List<String> lore = new ArrayList<>();
        lore.add("&7" + loreFor(tool));
        if (tool instanceof NumericScienceTool) {
            NumericScienceTool numeric = (NumericScienceTool) tool;
            PlayerToolState state = ScienceTools.getInstance().getPlayerToolState();
            lore.add("&eUnit: " + state.unitLabel(player, numeric));
            if (!numeric.getConversions().isEmpty()) {
                lore.add("&7Shift-click to change unit");
            }
        }
        lore.add("&aLeft-click to measure");
        lore.add("&8/" + tool.getToolKey().toLowerCase(Locale.ROOT));
        return item(materialFor(tool.getToolKey()), "&b" + tool.getDisplayName(), lore);
    }

    private static ItemStack item(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(Utils.colored(name));
            List<String> lines = new ArrayList<>();
            for (String line : lore) {
                lines.add(Utils.colored(line));
            }
            meta.setLore(lines);
            item.setItemMeta(meta);
        }
        return item;
    }

    private List<RecentReading> recent(Player player) {
        return ScienceTools.getInstance().getPlayerToolState().recentReadings(player.getUniqueId());
    }

    private ItemStack historyBook(List<RecentReading> recent, boolean inHistory) {
        List<String> lore = new ArrayList<>();
        if (recent.isEmpty()) {
            lore.add("&7No measurements yet");
        } else {
            for (RecentReading reading : recent) {
                String value = ChatColor.stripColor(Utils.colored(reading.getValue())).replaceAll("\\s+", " ");
                if (value.length() > 36) {
                    value = value.substring(0, 35) + "…";
                }
                if (reading.getName().length() + value.length() > 34) {
                    lore.add("&b" + reading.getName());
                    lore.add("  &f" + value);
                } else {
                    lore.add("&b" + reading.getName() + "  &f" + value);
                }
            }
        }
        lore.add(inHistory ? "&aHover an icon below for details" : "&aLeft-click for details");
        return item(Material.BOOK, "&bMy last 5 measurements", lore);
    }

    /**
     * Shows the participant's own readings. No live tool is bound to a history icon.
     *
     * @param player The participant viewing the history.
     */
    public void openHistory(Player player) {
        openHistory(player, 0);
    }

    private void openHistory(Player player, int returnPage) {
        if (!player.hasPermission(PERMISSION)) {
            return;
        }
        List<RecentReading> readings = recent(player);
        Inventory inventory = new Holder(true, returnPage).create(27, "Last 5 readings - newest first");
        if (readings.isEmpty()) {
            inventory.setItem(13, item(Material.PAPER, "&eNo measurements yet",
                    List.of("&7Use a science tool to save", "&7your first reading here.")));
        } else {
            inventory.setItem(4, historyBook(readings, true));
            for (int i = 0; i < readings.size(); i++) {
                RecentReading reading = readings.get(i);
                List<String> lore = new ArrayList<>();
                for (String line : wrapReading(ChatColor.stripColor(Utils.colored(reading.getValue())))) {
                    lore.add("&f" + line);
                }
                lore.add("");
                lore.add("&7World  &e" + reading.getWorld());
                lore.add("&7XYZ  &f" + reading.getCoordinates());
                lore.add("&7" + TIME.format(reading.getTime()));
                String name = "&b" + (i + 1) + ". " + reading.getName() + (i == 0 ? " &a(newest)" : "");
                inventory.setItem(FIRST_READING_SLOT + i, item(materialFor(reading.getToolKey()), name, lore));
            }
        }
        if (ScienceTools.getInstance().getConfig().getBoolean("gui.enabled", true)) {
            inventory.setItem(BACK_SLOT, item(Material.ARROW, "&aBack to Science Tools", List.of()));
        }
        player.openInventory(inventory);
    }

    // Minecraft tooltips do not wrap long atmospheric reports.
    static List<String> wrapReading(String value) {
        List<String> lines = new ArrayList<>();
        String remaining = value.replaceAll("\\s+", " ").trim();
        while (remaining.length() > 36) {
            int end = remaining.lastIndexOf(' ', 36);
            if (end <= 0) {
                end = 36;
            }
            lines.add(remaining.substring(0, end));
            remaining = remaining.substring(end).trim();
        }
        lines.add(remaining);
        return lines;
    }

    private String loreFor(ScienceTool tool) {
        FileConfiguration config = ScienceTools.getInstance().getConfig();
        ConfigurationSection lore = config.getConfigurationSection("gui.lore");
        String configured = null;
        if (lore != null) {
            configured = lore.getString(tool.getToolKey());
            if (configured == null) {
                configured = lore.getString(tool.getToolKey().toLowerCase(Locale.ROOT));
            }
        }
        if (configured != null && !configured.isEmpty()) {
            return configured;
        }
        return DEFAULT_LORE.getOrDefault(tool.getToolKey().toUpperCase(Locale.ROOT), "See this measurement");
    }

    private Material materialFor(String toolKey) {
        FileConfiguration config = ScienceTools.getInstance().getConfig();
        ConfigurationSection items = config.getConfigurationSection("gui.items");
        String configured = null;
        if (items != null) {
            configured = items.getString(toolKey);
            if (configured == null) {
                configured = items.getString(toolKey.toLowerCase(Locale.ROOT));
            }
        }

        Material material = configured == null ? null : Material.matchMaterial(configured);
        if (material == null || !material.isItem() || material == Material.AIR) {
            material = DEFAULT_ITEMS.getOrDefault(toolKey.toUpperCase(Locale.ROOT), DEFAULT_ICON);
        }
        return material;
    }

    /**
     * Marks an inventory as the science tools GUI and maps slots to tools.
     */
    static class Holder implements InventoryHolder {

        private final Map<Integer, ScienceTool> toolsBySlot = new HashMap<>();
        private final boolean history;
        private final int page;
        private Inventory inventory;
        private boolean closed;

        private Holder(boolean history, int page) {
            this.page = page;
            this.history = history;
        }

        private Inventory create(int size, String title) {
            this.inventory = Bukkit.createInventory(this, size, title);
            return this.inventory;
        }

        @Override
        public @NotNull Inventory getInventory() {
            return this.inventory;
        }
    }
}
