package edu.whimc.sciencetools.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ScienceToolGuiTest {

    private YamlConfiguration config() {
        return YamlConfiguration.loadConfiguration(new InputStreamReader(
                getClass().getResourceAsStream("/config.yml"), StandardCharsets.UTF_8));
    }

    @Test
    void defaultMenusUseConfiguredIconsAndWorldVisibility() {
        YamlConfiguration config = config();
        Set<String> tools = config.getConfigurationSection("tools").getKeys(false);
        assertEquals(tools, config.getConfigurationSection("gui.items").getKeys(false));
        assertEquals(tools, config.getConfigurationSection("gui.lore").getKeys(false));
        assertEquals("ENDER_PEARL", config.getString("gui.items.RADIUS"));
        assertEquals("COMPASS", config.getString("gui.items.MAGNETIC_FIELD"));
        assertEquals("locked", config.getString("gui.tricorder-mode"));
        Set<String> visible = new HashSet<>(tools);
        visible.removeAll(config.getStringList("gui.hidden.all"));
        assertEquals(15, visible.size());
        assertTrue(config.getStringList("gui.hidden.RocketLaunch").containsAll(visible));
        visible.removeAll(config.getStringList("gui.hidden.LunarCrater"));
        assertEquals(6, visible.size());
        assertTrue(visible.contains("ATMOSPHERE"));
        assertFalse(config.getStringList("tools.ATMOSPHERE.disabled-worlds").contains("LunarCrater"));
        assertEquals("No detectable atmosphere",
                config.getString("tools.ATMOSPHERE.worlds.LunarCrater.global-measurement"));
        assertTrue(config.isConfigurationSection("tools.ATMOSPHERE.worlds.LunarCrater.regions"));
    }

    @Test
    void explicitVisibilityOverridesLegacySettingsAndBundledDefaults() {
        YamlConfiguration old = new YamlConfiguration();
        old.setDefaults(config());
        old.set("gui.lore.hidden.all", List.of("RADIUS"));
        assertEquals(List.of("RADIUS"), GuiVisibility.hiddenSection(old).getStringList("all"));
        old.set("gui.hidden.all", List.of("YEAR"));
        assertEquals(List.of("YEAR"), GuiVisibility.hiddenSection(old).getStringList("all"));
        old.set("gui.hidden.all", List.of());
        assertTrue(GuiVisibility.hiddenSection(old).getStringList("all").isEmpty());
    }

    @Test
    void fullPageLeavesNavigationAndHistorySlotsFree() {
        Set<Integer> used = new HashSet<>();
        for (int i = 0; i < 18; i++) {
            int slot = ScienceToolGui.toolSlot(i);
            assertTrue(slot >= 0 && slot < 54);
            assertTrue(Set.of(2, 4, 6).contains(slot % 9));
            assertTrue(used.add(slot));
        }
        assertFalse(used.contains(0));
        assertFalse(used.contains(45));
        assertFalse(used.contains(53));
    }

    @Test
    void longReadingsFitTheTooltipWithoutLosingWords() {
        String air = config().getString("tools.ATMOSPHERE.default-measurement");
        List<String> lines = ScienceToolGui.wrapReading(air);
        assertTrue(lines.size() > 1);
        assertTrue(lines.stream().allMatch(line -> line.length() <= 36));
        assertEquals(air, String.join(" ", lines));
        String unbroken = "x".repeat(80);
        assertEquals(unbroken, String.join("", ScienceToolGui.wrapReading(unbroken)));
    }
}
