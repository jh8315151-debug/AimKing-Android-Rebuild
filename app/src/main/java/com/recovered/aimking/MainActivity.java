package com.recovered.aimking;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.content.SharedPreferences;
import android.content.Intent;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Build;
import java.util.UUID;
import java.util.Map;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONArray;
import android.net.Uri;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

public class MainActivity extends Activity {
    private LinearLayout content;
    private SharedPreferences prefs;
    private final int bg = Color.rgb(15, 13, 24);
    private final int panel = Color.rgb(31, 27, 45);
    private final int accent = Color.rgb(177, 92, 255);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("aimking_settings", MODE_PRIVATE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg);
        TextView header = new TextView(this);
        header.setText("AIMKING 3.6.8  •  RECONSTRUCTION");
        header.setTextColor(Color.WHITE);
        header.setTextSize(18);
        header.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        header.setPadding(20, 24, 20, 18);
        root.addView(header);
        LinearLayout tabs = new LinearLayout(this);
        tabs.setPadding(8, 0, 8, 8);
        for (String tab : new String[]{"Home", "Lines", "AutoPlay", "AutoQueue", "Account"}) {
            Button b = new Button(this);
            b.setText(tab);
            b.setTextSize(10);
            b.setOnClickListener(v -> show(tab));
            tabs.addView(b, new LinearLayout.LayoutParams(0, 48, 1));
        }
        root.addView(tabs);
        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(16, 8, 16, 24);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        show("Home");
    }

    private TextView text(String value, int size, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextColor(Color.WHITE); t.setTextSize(size);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setPadding(4, 12, 4, 8);
        return t;
    }
    private void section(String title) {
        TextView t = text(title, 17, true);
        t.setTextColor(accent); content.addView(t);
    }
    private void note(String value) {
        TextView t = text(value, 13, false);
        t.setBackgroundColor(panel); t.setPadding(14, 14, 14, 14);
        content.addView(t);
    }
    private void toggle(String key, String label, boolean defaultValue) {
        Switch s = new Switch(this); s.setText(label); s.setTextColor(Color.WHITE);
        s.setPadding(12, 12, 12, 12);
        s.setChecked(prefs.getBoolean(key, defaultValue));
        s.setOnCheckedChangeListener((button, checked) -> prefs.edit().putBoolean(key, checked).apply());
        content.addView(s);
    }
    private void choice(String key, String label, String[] values, String fallback) {
        section(label + "  •  " + prefs.getString(key, fallback));
        LinearLayout row = new LinearLayout(this);
        for (String value : values) {
            Button b = new Button(this); b.setText(value); b.setTextSize(10);
            b.setOnClickListener(v -> { prefs.edit().putString(key, value).apply(); show(currentTab); });
            row.addView(b, new LinearLayout.LayoutParams(0, 48, 1));
        }
        content.addView(row);
    }
    private String linesSubTab = "Display";
    private String autoPlaySubTab = "General";
    private String currentTab = "Home";
    private void subTabs(String page, String active, String[] labels) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (String label : labels) {
            Button button = new Button(this);
            button.setText(label);
            button.setAllCaps(false);
            button.setAlpha(label.equals(active) ? 1.0f : 0.65f);
            button.setOnClickListener(v -> {
                if ("Lines".equals(page)) linesSubTab = label;
                if ("AutoPlay".equals(page)) autoPlaySubTab = label;
                show(page);
            });
            row.addView(button, new LinearLayout.LayoutParams(0, 48, 1));
        }
        content.addView(row);
    }

    private void buildAimLines() {
        section("Aim Lines");
        subTabs("Lines", linesSubTab, new String[]{"Display", "Privacy"});
        if ("Display".equals(linesSubTab)) {
            toggle("lines_enabled", "Enable Aim Lines", false);
            toggle("lines_keep", "Keep Line", false);
            toggle("lines_tracker", "Shot Tracker", false);
            slider("lines_width", "Line Width (px)", 1, 10, 5);
            slider("lines_transparency", "Line Transparency (%)", 0, 100, 0);
        } else {
            toggle("lines_hide_stream", "Hide Stream", false);
            note("Hide overlays from screen capture.");
            toggle("lines_hide_record", "Show HideRecord", false);
            note("Show the recording privacy control.");
        }
        note("These are saved local preferences only. No game-state tracking or aim-line overlay is connected.");
    }

    private void buildAutoPlay() {
        section("AutoPlay");
        subTabs("AutoPlay", autoPlaySubTab, new String[]{"General", "Break Shot"});
        if ("General".equals(autoPlaySubTab)) {
            toggle("autoplay_enabled", "Enable AutoPlay", false);
            note("Use the floating button to run or pause (game integration is not connected).");
            toggle("autoplay_pocket", "Pocket More Balls / Open Table", false);
            toggle("autoplay_fast", "Fast Mode", false);
            toggle("autoplay_global", "Enable Global Mode (Real Gesture)", false);
            slider("autoplay_spin", "Random Spin (%)", 0, 100, 20);
        } else {
            toggle("break_enabled", "Enable First Snooker Shot", false);
            note("Applies only when you break.");
            choice("break_how_often", "How Often", new String[]{"By Game Count", "Chance (%)"}, "By Game Count");
            if ("By Game Count".equals(prefs.getString("break_how_often", "By Game Count"))) {
                slider("break_games", "Games between uses (1–5)", 1, 5, 2);
            } else {
                slider("break_chance", "Chance per Break (%)", 0, 100, 50);
            }
            toggle("break_random_mode", "Random Mode", false);
            choice("break_shot_style", "Shot Style", new String[]{"Classic Soft Legacy", "Random (Multiple Styles)"}, "Classic Soft Legacy");
            note("These settings are stored locally. The protected shot planner and game input are not implemented.");
        }
    }

    private void buildAutoQueue() {
        section("AutoQueue");
        toggle("autoqueue_enabled", "Enable AutoQueue", false);
        choice("queue_game", "Game Type", new String[]{"8 Ball", "9 Ball", "Event Table"}, "8 Ball");
        slider("queue_coin_limit", "Coin Limit", 0, 100, 100);
        section("Table Choice / Rewards");
        slider("queue_max_coins", "Max Coins per Match (%)", 0, 100, 100);
        toggle("queue_stop_target", "Stop at Coin Target", false);
        note("Finish the current match, then stop queueing.");
        slider("queue_limit", "Queue Limit", 1, 100, 10);
        choice("queue_table_rule", "Table Choice", new String[]{"Highest Table", "Random Tables", "Maximum Table", "No Limit"}, "Highest Table");
        slider("queue_tables_below_highest", "Tables Below Highest", 0, 10, 0);
        toggle("queue_new_account", "New Account", false);
        section("Selection Rule");
        choice("queue_selection_rule", "Selection Rule", new String[]{"Highest, then lower"}, "Highest, then lower");
        note("Start from the highest unlocked table within your Coin Limit. Only available tables count; never goes below the lowest.");
        section("Selected Tables");
        Button allTables = new Button(this);
        allTables.setText("All");
        allTables.setOnClickListener(v -> {
            prefs.edit().putString("queue_selected_tables", "All").apply();
            show("AutoQueue");
        });
        Button clearTables = new Button(this);
        clearTables.setText("Clear");
        clearTables.setOnClickListener(v -> {
            prefs.edit().putString("queue_selected_tables", "Clear").apply();
            show("AutoQueue");
        });
        LinearLayout tableActions = new LinearLayout(this);
        tableActions.addView(allTables, new LinearLayout.LayoutParams(0, 48, 1));
        tableActions.addView(clearTables, new LinearLayout.LayoutParams(0, 48, 1));
        content.addView(tableActions);
        note("Current local selection: " + prefs.getString("queue_selected_tables", "All"));
        toggle("queue_victory_box", "Auto Open Victory Box", false);
        note("Costs cash. Queue selection and game automation are not connected to the game.");
    }

    private void show(String tab) {
        currentTab = tab; content.removeAllViews();
        switch (tab) {
            case "Home":
                section("Workspace");
                note("This is the Android reconstruction foundation. Settings are saved locally. Game-engine and original service connections are not yet integrated.");
                menuButton("Speed Mode", "Speed");
                menuButton("Device Manager", "Devices");
                menuButton("Data Manager", "Data");
                menuButton("Premium / Reseller", "Premium");
                section("Recovered feature areas");
                note("Speed Mode • Aim Lines • AutoPlay • AutoQueue • Device Manager • Data Manager • Premium / Reseller");
                break;
            case "Lines":
                buildAimLines();
                break;
            case "AutoPlay":
                buildAutoPlay();
                break;
            case "AutoQueue":
                buildAutoQueue();
                break;
            case "Speed":
                section("Speed Mode");
                toggle("speed_enabled", "Enable Speed Mode", false);
                note("The original Speed Mode communicates with the protected AimLine client engine. This switch currently stores a local preference only and does not change game speed.");
                break;
            case "Devices":
                section("Device Manager");
                String deviceId = prefs.getString("installation_id", null);
                if (deviceId == null) {
                    deviceId = UUID.randomUUID().toString();
                    prefs.edit().putString("installation_id", deviceId).apply();
                }
                final String localDeviceId = deviceId;
                note("This installation\n" + Build.MANUFACTURER + " " + Build.MODEL + "\nAndroid " + Build.VERSION.RELEASE + "\nLocal installation ID: " + localDeviceId);
                Button copyDevice = new Button(this);
                copyDevice.setText("Copy Installation ID");
                copyDevice.setOnClickListener(v -> {
                    ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    clipboard.setPrimaryClip(ClipData.newPlainText("Installation ID", localDeviceId));
                });
                content.addView(copyDevice);
                note("The original multi-device licensing service is not connected. This screen identifies this installation locally; it cannot register, revoke, or remotely manage devices.");
                break;
            case "Data":
                section("Data Manager");
                note("Local settings backup");
                Button export = new Button(this);
                export.setText("Save Settings Backup");
                export.setOnClickListener(v -> {
                    Intent create = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                    create.addCategory(Intent.CATEGORY_OPENABLE);
                    create.setType("application/json");
                    create.putExtra(Intent.EXTRA_TITLE, "aimking-settings-backup.json");
                    startActivityForResult(create, REQUEST_EXPORT_SETTINGS);
                });
                content.addView(export);
                Button restore = new Button(this);
                restore.setText("Restore Settings Backup");
                restore.setOnClickListener(v -> {
                    Intent open = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    open.addCategory(Intent.CATEGORY_OPENABLE);
                    open.setType("application/json");
                    startActivityForResult(open, REQUEST_RESTORE_SETTINGS);
                });
                content.addView(restore);
                note("This exports this reconstruction's local preferences only. It does not access or edit the original AimKing MainData / RPData records.");
                break;
            case "Premium":
                section("Premium / Reseller");
                note("Recovered original pricing labels: $45 / 3 months and $120 / year. Original payment processing and reseller application service are not connected.");
                note("No payment will be taken from this screen. Contact the original service provider for account or purchase support.");
                break;
            case "Account":
                section("Account & Device");
                note("The original PAL account service and device-binding backend are not connected in this reconstruction.");
                note("Do not enter original AimKing credentials here. No login or licensing endpoint is configured.");
                break;
        }
    }
    private static final int REQUEST_EXPORT_SETTINGS = 4500;
    private static final int REQUEST_RESTORE_SETTINGS = 4501;

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        if (requestCode == REQUEST_EXPORT_SETTINGS) {
            exportSettings(data.getData());
        } else if (requestCode == REQUEST_RESTORE_SETTINGS) {
            restoreSettings(data.getData());
        }
    }

    private void exportSettings(Uri uri) {
        try (OutputStream output = getContentResolver().openOutputStream(uri)) {
            if (output == null) throw new IllegalStateException("Unable to create selected backup");
            JSONObject json = new JSONObject();
            json.put("_app", "AimKing reconstruction");
            json.put("_backup_version", 1);
            for (Map.Entry<String, ?> entry : prefs.getAll().entrySet()) {
                json.put(entry.getKey(), entry.getValue());
            }
            output.write(json.toString(2).getBytes(StandardCharsets.UTF_8));
            output.flush();
            Toast.makeText(this, "Settings backup saved", Toast.LENGTH_LONG).show();
        } catch (Exception error) {
            Toast.makeText(this, "Backup failed: " + error.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void restoreSettings(Uri uri) {
        try (InputStream input = getContentResolver().openInputStream(uri);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (input == null) throw new IllegalStateException("Unable to open selected backup");
            byte[] buffer = new byte[4096];
            int count;
            while ((count = input.read(buffer)) != -1) {
                if (output.size() + count > 512 * 1024) throw new IllegalArgumentException("Backup file is too large");
                output.write(buffer, 0, count);
            }
            JSONObject json = new JSONObject(new String(output.toByteArray(), StandardCharsets.UTF_8));
            if (!"AimKing reconstruction".equals(json.optString("_app")) ||
                    json.optInt("_backup_version", -1) != 1) {
                throw new IllegalArgumentException("This is not a supported AimKing settings backup");
            }
            SharedPreferences.Editor editor = prefs.edit();
            int restoredCount = 0;
            Iterator<String> keys = json.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                Object value = json.get(key);
                if (applyBackupValue(editor, key, value)) restoredCount++;
            }
            editor.apply();
            Toast.makeText(this, "Restored " + restoredCount + " settings", Toast.LENGTH_LONG).show();
            show("Data");
        } catch (Exception error) {
            Toast.makeText(this, "Restore failed: " + error.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private boolean applyBackupValue(SharedPreferences.Editor editor, String key, Object value) {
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
                if (!(value instanceof Boolean)) return false;
                editor.putBoolean(key, (Boolean) value);
                return true;
            case "lines_width":
                return putIntInRange(editor, key, value, 1, 10);
            case "lines_transparency":
            case "autoplay_spin":
            case "break_chance":
            case "queue_coin_limit":
            case "queue_max_coins":
                return putIntInRange(editor, key, value, 0, 100);
            case "break_games":
                return putIntInRange(editor, key, value, 1, 5);
            case "queue_limit":
                return putIntInRange(editor, key, value, 1, 100);
            case "queue_tables_below_highest":
                return putIntInRange(editor, key, value, 0, 10);
            case "queue_game":
                if (!(value instanceof String)) return false;
                String game = (String) value;
                if (!("8 Ball".equals(game) || "9 Ball".equals(game) || "Event Table".equals(game))) return false;
                editor.putString(key, game);
                return true;
            case "queue_table_rule":
                if (!(value instanceof String)) return false;
                String rule = (String) value;
                if (!("Highest Table".equals(rule) || "Random Tables".equals(rule) ||
                        "Maximum Table".equals(rule) || "No Limit".equals(rule))) return false;
                editor.putString(key, rule);
                return true;
            case "break_how_often":
                if (!(value instanceof String)) return false;
                String frequency = (String) value;
                if (!("By Game Count".equals(frequency) || "Chance (%)".equals(frequency))) return false;
                editor.putString(key, frequency);
                return true;
            case "break_shot_style":
                if (!(value instanceof String)) return false;
                String style = (String) value;
                if (!("Classic Soft Legacy".equals(style) || "Random (Multiple Styles)".equals(style))) return false;
                editor.putString(key, style);
                return true;
            case "queue_selection_rule":
                if (!"Highest, then lower".equals(value)) return false;
                editor.putString(key, (String) value);
                return true;
            case "queue_selected_tables":
                if (!(value instanceof String)) return false;
                String selected = (String) value;
                if (!("All".equals(selected) || "Clear".equals(selected))) return false;
                editor.putString(key, selected);
                return true;
            default:
                return false;
        }
    }

    private boolean putIntInRange(SharedPreferences.Editor editor, String key, Object value, int min, int max) {
        if (!(value instanceof Integer)) return false;
        int number = (Integer) value;
        if (number < min || number > max) return false;
        editor.putInt(key, number);
        return true;
    }

    private void menuButton(String label, String tab) {
        Button b = new Button(this);
        b.setText(label);
        b.setOnClickListener(v -> show(tab));
        content.addView(b);
    }
    private void slider(String key, String label, int min, int max, int fallback) {
        TextView title = text(label + ": " + prefs.getInt(key, fallback), 14, false);
        content.addView(title);
        SeekBar bar = new SeekBar(this); bar.setMax(max - min);
        bar.setProgress(prefs.getInt(key, fallback) - min);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b, int p, boolean user) {
                int value = p + min; title.setText(label + ": " + value);
                if (user) prefs.edit().putInt(key, value).apply();
            }
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) {}
        });
        content.addView(bar);
    }
}
