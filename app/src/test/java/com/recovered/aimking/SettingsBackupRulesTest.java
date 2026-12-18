package com.recovered.aimking;

import static org.junit.Assert.*;
import org.junit.Test;

public class SettingsBackupRulesTest {
    @Test public void acceptsKnownBooleanPreferences() {
        assertTrue(SettingsBackupRules.accepts("lines_enabled", true));
        assertTrue(SettingsBackupRules.accepts("queue_new_account", false));
        assertFalse(SettingsBackupRules.accepts("lines_enabled", "true"));
    }

    @Test public void enforcesNumericRangesAndIntegerTypes() {
        assertTrue(SettingsBackupRules.accepts("lines_width", 5));
        assertTrue(SettingsBackupRules.accepts("break_games", 1));
        assertTrue(SettingsBackupRules.accepts("queue_tables_below_highest", 10));
        assertTrue(SettingsBackupRules.accepts("queue_limit", 1000));
        assertTrue(SettingsBackupRules.accepts("queue_limit_unit", "B"));
        assertTrue(SettingsBackupRules.accepts("queue_selection_mode", "Random Tables"));
        assertTrue(SettingsBackupRules.accepts("shot_cue_x", 20));
        assertTrue(SettingsBackupRules.accepts("shot_object_x", 980));
        assertTrue(SettingsBackupRules.accepts("shot_cue_y", 250));
        assertTrue(SettingsBackupRules.accepts("shot_object_y", 480));
        assertTrue(SettingsBackupRules.accepts("shot_extra_count", 0));
        assertTrue(SettingsBackupRules.accepts("shot_extra_count", 8));
        assertTrue(SettingsBackupRules.accepts("shot_extra_1_x", 390));
        assertTrue(SettingsBackupRules.accepts("shot_extra_8_y", 480));
        assertTrue(SettingsBackupRules.accepts("line_start_x", 0));
        assertTrue(SettingsBackupRules.accepts("line_end_y", 10000));
        assertFalse(SettingsBackupRules.accepts("lines_width", 0));
        assertFalse(SettingsBackupRules.accepts("lines_width", 11));
        assertFalse(SettingsBackupRules.accepts("break_games", 6));
        assertFalse(SettingsBackupRules.accepts("autoplay_spin", 20.5d));
        assertFalse(SettingsBackupRules.accepts("queue_limit", "10"));
        assertFalse(SettingsBackupRules.accepts("queue_limit", 1001));
        assertFalse(SettingsBackupRules.accepts("queue_limit_unit", "T"));
        assertFalse(SettingsBackupRules.accepts("queue_selection_mode", "Lowest Table"));
        assertFalse(SettingsBackupRules.accepts("shot_cue_x", 19));
        assertFalse(SettingsBackupRules.accepts("shot_object_x", 981));
        assertFalse(SettingsBackupRules.accepts("shot_cue_y", 481));
        assertFalse(SettingsBackupRules.accepts("shot_extra_count", 9));
        assertFalse(SettingsBackupRules.accepts("shot_extra_0_x", 390));
        assertFalse(SettingsBackupRules.accepts("shot_extra_9_y", 300));
        assertFalse(SettingsBackupRules.accepts("shot_extra_1_x", 981));
        assertFalse(SettingsBackupRules.accepts("shot_extra_1_y", 481));
        assertFalse(SettingsBackupRules.accepts("shot_extra_1_z", 300));
        assertFalse(SettingsBackupRules.accepts("line_start_x", -1));
        assertFalse(SettingsBackupRules.accepts("line_end_y", 10001));
    }

    @Test public void acceptsOnlyRecoveredChoiceValues() {
        assertTrue(SettingsBackupRules.accepts("queue_game", "Event Table"));
        assertTrue(SettingsBackupRules.accepts("queue_table_rule", "Random Tables"));
        assertTrue(SettingsBackupRules.accepts("break_how_often", "Chance (%)"));
        assertTrue(SettingsBackupRules.accepts("break_shot_style", "Classic Soft Legacy"));
        assertFalse(SettingsBackupRules.accepts("queue_game", "Unknown Table"));
        assertFalse(SettingsBackupRules.accepts("queue_table_rule", "Cheapest"));
    }

    @Test public void rejectsInstallationIdentityAndUnknownKeys() {
        assertFalse(SettingsBackupRules.accepts("installation_id", "some-device-id"));
        assertFalse(SettingsBackupRules.accepts("is_vip", true));
        assertFalse(SettingsBackupRules.accepts(null, true));
    }
}
