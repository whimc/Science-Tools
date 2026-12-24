package edu.whimc.sciencetools.models.sciencetool;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import edu.whimc.sciencetools.ScienceTools;
import edu.whimc.sciencetools.utils.Utils;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.command.SimpleCommandMap;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Super class to represent a ScienceTool. The measurement is just a string that is not evaluated.
 */
public class ScienceTool {

    /* The key for this tool within the config. */
    protected String toolKey;
    /* Displayed when referencing the tool in game. */
    protected String displayName;
    /* Aliases for the command. */
    protected List<String> aliases;
    /* Default measurement to be used when no region or world measurement is found. */
    protected String defaultMeasurement;
    /* World-specific global measurements, keyed by world name. */
    protected Map<String, String> worldMeasurements;
    /* Region-specific measurements. Each world name has separate regions. */
    protected Map<String, Map<String, String>> regionMeasurements;

    /* World names where you cannot measure the science tool. */
    protected Set<String> disabledWorlds;

    /* The root command used to measure this tool */
    protected MeasureCommand command;

    /**
     * Constructs a ScienceTool.
     *
     * @param toolKey            The tool's key within the config.
     * @param displayName        The tool's in-game name.
     * @param aliases            Alternate names for the tool.
     * @param defaultMeasurement The measurement used when no region- or world-specific measurements are found.
     * @param worldMeasurements  All world-specific global measurements, keyed by world name.
     * @param regionMeasurements All region-specific measurements, keyed by world name.
     * @param disabledWorlds     World names where the tool cannot be measured.
     */
    public ScienceTool(String toolKey,
                       String displayName,
                       List<String> aliases,
                       String defaultMeasurement,
                       Map<String, String> worldMeasurements,
                       Map<String, Map<String, String>> regionMeasurements,
                       Set<String> disabledWorlds) {
        this.toolKey = toolKey;
        this.displayName = displayName;
        this.aliases = aliases;
        this.defaultMeasurement = defaultMeasurement;
        this.worldMeasurements = worldMeasurements;
        this.regionMeasurements = regionMeasurements;
        this.disabledWorlds = disabledWorlds;
        this.command = new MeasureCommand();
    }

    /**
     * Get the measurement string for this tool based off the region the location is located in.
     *
     * @param loc The location to take the measurement.
     * @return The measurement string or null if none exists.
     */
    private @Nullable String getRegionMeasurement(Location loc) {
        if (!Utils.worldGuardEnabled()) {
            return null;
        }

        World world = loc.getWorld();
        if (world == null || !this.regionMeasurements.containsKey(world.getName())) {
            return null;
        }

        RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
        if (container == null) {
            return null;
        }

        RegionManager regionManager = container.get(BukkitAdapter.adapt(world));
        if (regionManager == null) {
            return null;
        }

        BlockVector3 bv = BlockVector3.at(loc.getX(), loc.getY(), loc.getZ());
        ApplicableRegionSet applicable = regionManager.getApplicableRegions(bv);
        Map<String, String> measurements = this.regionMeasurements.get(world.getName());

        ProtectedRegion bestRegion = null;
        String bestMeasurement = null;
        for (ProtectedRegion region : applicable) {
            String measurement = measurements.get(region.getId());
            if (measurement == null) {
                continue;
            }
            if (bestRegion == null || region.getPriority() > bestRegion.getPriority()) {
                bestRegion = region;
                bestMeasurement = measurement;
            }
        }

        return bestMeasurement;
    }

    /**
     * Get the measurement string for this tool based off the world the location is located in.
     *
     * @param loc The location to take the measurement.
     * @return The measurement string or null if none exists.
     */
    private @Nullable String getWorldMeasurement(Location loc) {
        World world = loc.getWorld();
        return world == null ? null : this.worldMeasurements.getOrDefault(world.getName(), null);
    }

    /**
     * Get the measurement string for this tool based off the given location.
     *
     * @param loc The location to take the measurement.
     * @return The measurement string.
     */
    protected String getMeasurement(Location loc) {
        String measurement = getRegionMeasurement(loc);

        if (measurement == null) {
            measurement = getWorldMeasurement(loc);
        }

        if (measurement == null) {
            measurement = this.defaultMeasurement;
        }

        return measurement;
    }

    /**
     * Display the measurement string to the player based off their current location.
     *
     * @param player The target player.
     * @return The measurement
     */
    public @Nullable String displayMeasurement(Player player) {
        if (isDisabledWorld(player.getWorld())) {
            Utils.msg(player, Message.DISABLED_IN_WORLD.format(this, player));
            return null;
        }

        String measurement = getMeasurement(player.getLocation());
        PlayerToolState state = ScienceTools.getInstance().getPlayerToolState();
        if (state.showInChat()) {
            Utils.msg(player, Message.MEASURE.format(this, player, measurement, null));
        }
        return measurement;
    }

    /**
     * Measure this tool at the player's location and fire a measure event when successful.
     *
     * @param player The player taking the measurement.
     */
    public void measure(Player player) {
        PlayerToolState state = ScienceTools.getInstance().getPlayerToolState();
        int remaining = state.cooldownRemaining(player, this);
        if (remaining > 0) {
            Utils.msg(player, "&cWait " + remaining + " second" + (remaining == 1 ? "" : "s")
                    + " to measure this again.");
            return;
        }

        String measurement = displayMeasurement(player);
        if (measurement != null) {
            state.markMeasured(player, this);
            state.playSuccess(player, this, measurement);
            Bukkit.getPluginManager().callEvent(new ScienceToolMeasureEvent(player, this, measurement));
        }
    }

    /**
     * Whether this tool is disabled in the given world.
     *
     * @param world The world to check.
     * @return True if measurements are disabled there.
     */
    public boolean isDisabledWorld(World world) {
        return world != null && this.disabledWorlds.contains(world.getName());
    }

    public String getToolKey() {
        return this.toolKey;
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public List<String> getAliases() {
        return this.aliases;
    }

    /**
     * Subclass used to register/unregister of the root command for this tool.
     */
    public class MeasureCommand extends Command {

        private static final String PREFIX = "whimc-sciencetools";

        private MeasureCommand() {
            super(ScienceTool.this.toolKey, "Measure the " + ScienceTool.this.displayName,
                    "", ScienceTool.this.aliases);

            setPermission("sciencetools.user");
            Map<String, Command> known = getKnownCommands();
            Map<String, Command> alreadyRegistered = new HashMap<>();
            if (known != null) {
                rememberExisting(known, alreadyRegistered, ScienceTool.this.toolKey);
                for (String alias : ScienceTool.this.aliases) {
                    rememberExisting(known, alreadyRegistered, alias);
                }
            }

            if (!getCommandMap().register(PREFIX, this)) {
                Utils.log("&c\t- /" + ScienceTool.this.toolKey + " already registered; using fallback prefix");
            }

            // Bukkit will overwrite another tool's alias with this tool's primary name.
            // Keep the first owner so /air and /oxygen can stay on ATMOSPHERE.
            if (known != null) {
                for (Map.Entry<String, Command> entry : alreadyRegistered.entrySet()) {
                    if (known.get(entry.getKey()) == this) {
                        known.put(entry.getKey(), entry.getValue());
                        Utils.log("&c\t- /" + entry.getKey() + " already used; not overwritten");
                    }
                }
            }
        }

        private void rememberExisting(Map<String, Command> known, Map<String, Command> alreadyRegistered, String name) {
            String key = name.toLowerCase();
            Command existing = known.get(key);
            if (existing != null) {
                alreadyRegistered.put(key, existing);
            }
        }

        private CommandMap getCommandMap() {
            try {
                final Field bukkitCommandMap = Bukkit.getServer().getClass().getDeclaredField("commandMap");

                bukkitCommandMap.setAccessible(true);
                return (CommandMap) bukkitCommandMap.get(Bukkit.getServer());
            } catch (Exception exc) {
                exc.printStackTrace();
                return null;
            }
        }

        private Map<String, Command> getKnownCommands() {
            try {
                final Field f = SimpleCommandMap.class.getDeclaredField("knownCommands");
                f.setAccessible(true);
                return (Map<String, Command>) f.get(getCommandMap());
            } catch (Exception exc) {
                exc.printStackTrace();
                return null;
            }
        }

        /**
         * Unregister this command from the command map.
         */
        public void unregister() {
            if (!super.unregister(getCommandMap())) {
                Utils.log("&c\t- Error unregistering /" + ScienceTool.this.toolKey);
            }

            Map<String, Command> known = getKnownCommands();
            if (known == null) {
                return;
            }
            // Paper's command map can report the primary name for every alias in keySet().
            removeLabels(known, ScienceTool.this.toolKey);
            for (String alias : ScienceTool.this.aliases) {
                removeLabels(known, alias);
            }
        }

        private void removeLabels(Map<String, Command> known, String name) {
            String label = name.toLowerCase(Locale.ROOT);
            if (known.get(label) == this) {
                known.remove(label);
            }
            String qualified = PREFIX + ":" + label;
            if (known.get(qualified) == this) {
                known.remove(qualified);
            }
        }

        @Override
        public boolean execute(@NotNull CommandSender sender, @NotNull String commandLabel, @NotNull String[] args) {
            if (!(sender instanceof Player)) {
                Utils.msg(sender, "&cYou must be a player to use this command!");
                return false;
            }

            if (!testPermission(sender)) {
                return false;
            }
            ScienceTool.this.measure((Player) sender);
            return true;
        }

        @NotNull
        @Override
        public List<String> tabComplete(@NotNull CommandSender sender, @NotNull String alias, @NotNull String[] args)
                throws IllegalArgumentException {
            return Collections.emptyList();
        }
    }
}
