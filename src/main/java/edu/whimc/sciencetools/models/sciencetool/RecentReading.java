package edu.whimc.sciencetools.models.sciencetool;

import edu.whimc.sciencetools.ScienceTools;
import edu.whimc.sciencetools.models.Measurement;
import java.sql.Timestamp;
import java.time.Instant;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * A snapshot of a successful measurement. History must not keep players, worlds or old tool configs alive.
 */
public final class RecentReading {

    private final String toolKey;
    private final String name;
    private final String value;
    private final Instant time;
    private final String world;
    private final double positionX;
    private final double positionY;
    private final double positionZ;

    RecentReading(Measurement measurement) {
        this(measurement.getTool().getToolKey(), measurement.getTool().getDisplayName(), measurement.getMeasurement(),
                measurement.getTimestamp().toInstant(), measurement.getLocation().getWorld().getName(),
                measurement.getLocation());
    }

    RecentReading(String toolKey, String name, String value, Instant time, String world, Location location) {
        this.toolKey = toolKey;
        this.name = name;
        this.value = value;
        this.time = time;
        this.world = world;
        this.positionX = location.getX();
        this.positionY = location.getY();
        this.positionZ = location.getZ();
    }

    public String getToolKey() {
        return this.toolKey;
    }

    public String getName() {
        return this.name;
    }

    public String getValue() {
        return this.value;
    }

    public Instant getTime() {
        return this.time;
    }

    public String getWorld() {
        return this.world;
    }

    public String getCoordinates() {
        return String.format("%.1f, %.1f, %.1f", this.positionX, this.positionY, this.positionZ);
    }

    // Compatibility for callers of PlayerToolState.recent(Player). The GUI can display unloaded worlds too.
    @Nullable Measurement toMeasurement(Player player) {
        World loaded = Bukkit.getWorld(this.world);
        ScienceTool tool = ScienceTools.getInstance().getToolManager().getTool(this.toolKey);
        if (loaded == null || tool == null) {
            return null;
        }
        Location location = new Location(loaded, this.positionX, this.positionY, this.positionZ);
        return new Measurement(Timestamp.from(this.time), player, location, tool, this.value);
    }
}
