package edu.whimc.sciencetools.models.sciencetool;

import edu.whimc.sciencetools.ScienceTools;
import edu.whimc.sciencetools.javascript.JSContext;
import edu.whimc.sciencetools.javascript.JSNumericExpression;
import edu.whimc.sciencetools.models.conversion.Conversion;
import edu.whimc.sciencetools.utils.Utils;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * A ScienceTool that only uses numeric values. Measurements from this type of tool can be validated.
 */
public class NumericScienceTool extends ScienceTool {

    /* The tool's main unit of measurement. */
    private final String unit;
    /* The decimal precision of the tool. */
    private final int precision;
    /* The accepted unit conversions of the tool. */
    private final List<Conversion> conversions;

    /**
     * Constructs a NumericScienceTool.
     *
     * @param toolKey            The key for this tool in the config.
     * @param displayName        The name to be displayed in-game for this tool.
     * @param aliases            Alternate names for the tool.
     * @param defaultMeasurement The default measurement used when no region or world value is found.
     * @param worldMeasurements  The world-specific global measurements, keyed by world name.
     * @param regionMeasurements The region-specific measurements, keyed by world name.
     * @param disabledWorlds     World names where the tool cannot be measured.
     * @param unit               The unit of measurement.
     * @param precision          The decimal precision.
     * @param conversions        The accepted unit conversions.
     */
    public NumericScienceTool(String toolKey,
                              String displayName,
                              List<String> aliases,
                              String defaultMeasurement,
                              Map<String, String> worldMeasurements,
                              Map<String, Map<String, String>> regionMeasurements,
                              Set<String> disabledWorlds,
                              String unit,
                              int precision,
                              List<Conversion> conversions) {
        super(toolKey, displayName, aliases, defaultMeasurement, worldMeasurements, regionMeasurements, disabledWorlds);
        this.unit = unit;
        this.precision = precision;
        this.conversions = conversions;
    }

    /**
     * Display the measured number to the player based off their current location.
     *
     * @param player The target player.
     * @return The measurement
     */
    @Override
    public @Nullable String displayMeasurement(Player player) {
        if (isDisabledWorld(player.getWorld())) {
            Utils.msg(player, Message.DISABLED_IN_WORLD.format(this, player));
            return null;
        }

        double data = getData(player.getLocation());
        PlayerToolState state = ScienceTools.getInstance().getPlayerToolState();
        Conversion selected = state.selectedConversion(player, this);
        Double value = selected == null ? Double.valueOf(data) : selected.convert(data);
        if (!Double.isFinite(data) || value == null || !Double.isFinite(value)) {
            Utils.msg(player, "&cThis tool could not take a reading here.");
            return null;
        }
        String primaryValue = Utils.trimDecimals(value, selected == null ? this.precision : selected.getPrecision());
        String primaryUnit = selected == null ? this.unit : selected.getUnit();

        if (state.showInChat()) {
            String message = Message.NUMERIC_MEASURE.format(this, player, primaryValue, primaryUnit);
            if (selected != null) {
                message += " (" + withUnit(Utils.trimDecimals(data, this.precision), this.unit) + ")";
            }
            for (Conversion conversion : this.conversions) {
                if (conversion != selected) {
                    Double other = conversion.convert(data);
                    if (other != null && Double.isFinite(other)) {
                        String converted = Utils.trimDecimals(other, conversion.getPrecision());
                        message += " (" + withUnit(converted, conversion.getUnit()) + ")";
                    }
                }
            }
            Utils.msg(player, message);
        }
        return withUnit(primaryValue, primaryUnit);
    }

    static String withUnit(String value, String unit) {
        String label = unit == null ? "" : unit.trim();
        if (label.isEmpty() || label.startsWith("%") || label.startsWith("°")) {
            return value + label;
        }
        return value + " " + label;
    }

    /**
     * Gets the measurement data at a specified location.
     *
     * @param loc The location to get the measurement data from.
     * @return The measurement data at the specified location.
     */
    public double getData(Location loc) {
        JSNumericExpression expression = new JSNumericExpression(super.getMeasurement(loc));
        Double data = expression.evaluate(JSContext.create(loc));
        return data == null ? Double.NaN : data;
    }

    public String getMainUnit() {
        return this.unit;
    }

    /**
     * Unit conversions players can cycle through in the GUI.
     *
     * @return The conversions for this tool.
     */
    public List<Conversion> getConversions() {
        return Collections.unmodifiableList(this.conversions);
    }

    /**
     * The number of decimals the numeric measurement will have.
     */
    public int getPrecision() {
        return this.precision;
    }
}
