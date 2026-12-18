package com.recovered.aimking;

/** Strict allow-list for values imported from a local settings backup. */
final class SettingsBackupRules {
    private SettingsBackupRules() {}

    static boolean accepts(String key, Object value) {
        if (key == null) return false;
        if ("shot_extra_count".equals(key)) return isIntInRange(value, 0, 8);
        if (key.startsWith("shot_extra_")) {
            String[] parts = key.split("_");
            if (parts.length == 4 && ("x".equals(parts[3]) || "y".equals(parts[3]))) {
                try {
                    int index = Integer.parseInt(parts[2]);
                    return index >= 1 && index <= 8
                            && isIntInRange(value, 20, "x".equals(parts[3]) ? 980 : 480);
                } catch (NumberFormatException ignored) {
                    return false;
                }
            }
            return false;
        }
        switch (key) {
            case "lines_enabled":
            case "lines_keep":
            case "lines_tracker":
            case "lines_hide_stream":
            case "lines_hide_record":
            case "autoplay_enabled":
            case "autoplay_pocket":
            case "autoplay_fast":
            case "autoplay_global":
            case "break_enabled":
            case "break_random_mode":
            case "autoqueue_enabled":
            case "queue_stop_target":
            case "queue_new_account":
            case "queue_victory_box":
            case "speed_enabled":
                return value instanceof Boolean;

            case "lines_width":
                return isIntInRange(value, 1, 10);
            case "lines_transparency":
            case "autoplay_spin":
            case "break_chance":
            case "queue_coin_limit":
            case "queue_max_coins":
                return isIntInRange(value, 0, 100);
            case "break_games":
                return isIntInRange(value, 1, 5);
            case "queue_limit":
                return isIntInRange(value, 1, 1000);
            case "queue_tables_below_highest":
                return isIntInRange(value, 0, 10);
            case "line_start_x":
            case "line_start_y":
            case "line_end_x":
            case "line_end_y":
                return isIntInRange(value, 0, 10000);
            case "shot_cue_x":
            case "shot_object_x":
                return isIntInRange(value, 20, 980);
            case "shot_cue_y":
            case "shot_object_y":
                return isIntInRange(value, 20, 480);

            case "queue_game":
                return oneOf(value, "8 Ball", "9 Ball", "Event Table");
            case "queue_table_rule":
                return oneOf(value, "Highest Table", "Random Tables", "Maximum Table", "No Limit");
            case "queue_limit_unit":
                return oneOf(value, "M", "B");
            case "queue_selection_mode":
                return oneOf(value, "Highest Table", "Random Tables");
            case "break_how_often":
                return oneOf(value, "By Game Count", "Chance (%)");
            case "break_shot_style":
                return oneOf(value, "Classic Soft Legacy", "Random (Multiple Styles)");
            case "queue_selection_rule":
                return oneOf(value, "Highest, then lower");
            case "queue_selected_tables":
                return oneOf(value, "All", "Clear");
            default:
                return false;
        }
    }

    private static boolean isIntInRange(Object value, int min, int max) {
        if (!(value instanceof Integer)) return false;
        int number = (Integer) value;
        return number >= min && number <= max;
    }

    private static boolean oneOf(Object value, String... allowed) {
        if (!(value instanceof String)) return false;
        String candidate = (String) value;
        for (String item : allowed) {
            if (item.equals(candidate)) return true;
        }
        return false;
    }
}
