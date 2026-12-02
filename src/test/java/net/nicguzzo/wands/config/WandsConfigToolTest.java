package net.nicguzzo.wands.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WandsConfigToolTest {

    @Test
    void shearsAllowedDefaultsToShearsListAndPoweredDefaultsAreSet() {
        WandsConfig cfg = new WandsConfig();
        assertArrayEquals(WandsConfig.default_shears_allowed, cfg.str_shears_allowed);
        assertEquals(0, cfg.str_shears_allowed.length);
        assertTrue(cfg.enable_powered_tools);
        assertEquals(400, cfg.powered_tool_energy_per_block);
    }

    @Test
    void extraToolsAndTagEntriesRoundTripThroughJson() {
        String json = """
                {
                  "enable_powered_tools": false,
                  "powered_tool_energy_per_block": 750,
                  "extra_pickaxes": [
                    { "item": "mod:obsidian_drill", "can_break": false },
                    { "item": "#c:tools/paxel", "can_break": true }
                  ],
                  "extra_shears": [
                    { "item": "#c:tools/shear", "can_break": false }
                  ]
                }
                """;
        Gson gson = new GsonBuilder().create();
        WandsConfig parsed = gson.fromJson(json, WandsConfig.class);
        assertNotNull(parsed);
        assertFalse(parsed.enable_powered_tools);
        assertEquals(750, parsed.powered_tool_energy_per_block);
        assertEquals(2, parsed.extra_pickaxes.length);
        assertEquals("mod:obsidian_drill", parsed.extra_pickaxes[0].item);
        assertFalse(parsed.extra_pickaxes[0].can_break);
        assertEquals("#c:tools/paxel", parsed.extra_pickaxes[1].item);
        assertTrue(parsed.extra_pickaxes[1].can_break);
        assertEquals(1, parsed.extra_shears.length);
        assertEquals("#c:tools/shear", parsed.extra_shears[0].item);

        String reserialized = gson.toJson(parsed);
        WandsConfig roundTrip = gson.fromJson(reserialized, WandsConfig.class);
        assertEquals(2, roundTrip.extra_pickaxes.length);
        assertEquals("#c:tools/paxel", roundTrip.extra_pickaxes[1].item);
        assertTrue(roundTrip.extra_pickaxes[1].can_break);
    }

    @Test
    void extraToolDefConstructorsAndDefaultsWork() {
        WandsConfig.ExtraTool_def defDefault = new WandsConfig.ExtraTool_def();
        assertNull(defDefault.item);
        assertFalse(defDefault.can_break);

        WandsConfig.ExtraTool_def defCustom = new WandsConfig.ExtraTool_def("mod:hammer", true);
        assertEquals("mod:hammer", defCustom.item);
        assertTrue(defCustom.can_break);

        WandsConfig.ExtraTool entry = new WandsConfig.ExtraTool();
        assertFalse(entry.can_break);
    }
}
