package edu.whimc.sciencetools.models.sciencetool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.bukkit.Location;
import org.junit.jupiter.api.Test;

class PlayerToolStateTest {

    private final PlayerToolState state = new PlayerToolState();
    private final UUID participant = UUID.randomUUID();
    private final Location location = new Location(null, 10.5, 72, -12.5);

    @Test
    void keepsTheLastFiveSuccessfulEventsAcrossToolsInArrivalOrder() {
        UUID other = UUID.randomUUID();
        assertTrue(state.recentReadings(participant).isEmpty());
        for (int i = 1; i <= 6; i++) {
            String key = i % 2 == 0 ? "ALTITUDE" : "HUMIDITY";
            String value = i % 2 == 0 ? i + " feet" : i + "%";
            state.remember(participant, new RecentReading(key, key, value, Instant.EPOCH, "Mars", location));
        }
        assertTrue(state.recentReadings(other).isEmpty());
        state.remember(other, new RecentReading("ATMOSPHERE", "Air", "None", Instant.EPOCH, "Moon", location));

        List<RecentReading> readings = state.recentReadings(participant);
        assertEquals(List.of("6 feet", "5%", "4 feet", "3%", "2 feet"),
                readings.stream().map(RecentReading::getValue).collect(Collectors.toList()));
        assertEquals("None", state.recentReadings(other).get(0).getValue());
        assertThrows(UnsupportedOperationException.class, readings::clear);
    }

    @Test
    void movingAndTakingAnotherReadingDoesNotChangeAnOpenHistory() {
        String mixture = "78% nitrogen, 21% oxygen, 0.9% argon, 0.04% carbon dioxide";
        state.remember(participant, new RecentReading("ATMOSPHERE", "Air", mixture, Instant.EPOCH, "Moon", location));
        List<RecentReading> snapshot = state.recentReadings(participant);
        location.setY(80);
        state.remember(participant, new RecentReading("ALTITUDE", "Height", "18 meters", Instant.now(), "Hub", location));

        assertEquals(1, snapshot.size());
        RecentReading reading = snapshot.get(0);
        assertEquals("Moon", reading.getWorld());
        assertEquals(String.format("%.1f, %.1f, %.1f", 10.5, 72.0, -12.5), reading.getCoordinates());
        assertEquals("Air", reading.getName());
        assertEquals(mixture, reading.getValue());
        assertEquals(Instant.EPOCH, reading.getTime());
    }

    @Test
    void numericValuesKeepPrecisionAndSingleUnitSymbols() {
        assertEquals("100% of Earth", NumericScienceTool.withUnit("100", "% of Earth"));
        assertEquals("32.8 feet", NumericScienceTool.withUnit("32.8", " feet"));
        assertEquals("10 meters", NumericScienceTool.withUnit("10", "meters"));
        assertEquals("-2.0°C", NumericScienceTool.withUnit("-2.0", "°C"));
        assertEquals("4.0", NumericScienceTool.withUnit("4.0", ""));
    }
}
