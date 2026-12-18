package com.recovered.aimking;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.text.InputType;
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
import android.provider.Settings;
import java.util.UUID;
import java.util.Map;
import java.util.Iterator;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import org.json.JSONObject;
import android.net.Uri;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private LinearLayout content;
    private SharedPreferences prefs;
    private final int bg = Color.rgb(15, 13, 24);
    private final int panel = Color.rgb(31, 27, 45);
    private final int accent = Color.rgb(177, 92, 255);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("aimking_settings", MODE_PRIVATE);
        applyScreenCapturePrivacy();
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

        // Second navigation row exposes every recovered section directly.
        LinearLayout moreTabs = new LinearLayout(this);
        moreTabs.setOrientation(LinearLayout.HORIZONTAL);
        moreTabs.setPadding(8, 0, 8, 8);
        for (String tab : new String[]{"Speed", "Devices", "Data", "Premium", "FAQ"}) {
            Button b = new Button(this);
            b.setText(tab);
            b.setAllCaps(false);
            b.setTextSize(9);
            b.setOnClickListener(v -> show(tab));
            moreTabs.addView(b, new LinearLayout.LayoutParams(0, 44, 1));
        }
        root.addView(moreTabs);

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(16, 8, 16, 24);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        show("Home");
        if (prefs.getBoolean("lines_enabled", false)) {
            if (Settings.canDrawOverlays(this)) startAimLineOverlay();
            else prefs.edit().putBoolean("lines_enabled", false).apply();
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (prefs != null && prefs.getBoolean("lines_enabled", false)
                && !Settings.canDrawOverlays(this)) {
            prefs.edit().putBoolean("lines_enabled", false)
                    .putBoolean("aim_line_overlay_running", false).apply();
            stopAimLineOverlay();
            Toast.makeText(this, "Overlay permission was removed; Aim Lines has been turned off.",
                    Toast.LENGTH_LONG).show();
        }
        if (prefs != null && "Lines".equals(currentTab)) {
            show("Lines");
        }
    }

    private TextView text(String value, int size, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextColor(Color.WHITE); t.setTextSize(size);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setPadding(4, 12, 4, 8);
        return t;
    }
    private void applyScreenCapturePrivacy() {
        if (prefs != null && prefs.getBoolean("lines_hide_stream", false)) {
            getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        } else {
            getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        }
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
        s.setOnCheckedChangeListener((button, checked) -> {
            prefs.edit().putBoolean(key, checked).apply();
            if ("lines_hide_stream".equals(key)) {
                applyScreenCapturePrivacy();
                if (prefs.getBoolean("lines_enabled", false)) refreshAimLineOverlay();
            }
            if ("lines_enabled".equals(key)) {
                if (checked) requestAimLineOverlay();
                else stopAimLineOverlay();
            }
        });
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
    private String autoQueueSubTab = "Coin Limit";
    private String currentTab = "Home";
    private ShotCanvasView shotCanvasView;
    private TextView shotResultView;
    private final Map<String, SeekBar> shotCoordinateBars = new HashMap<>();
    private final Map<String, TextView> shotCoordinateLabels = new HashMap<>();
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
            note("Hide Stream is active for this app window: Android blocks screenshots and screen recordings of this app while enabled. It does not hide a future overlay drawn over another app.");
            toggle("lines_hide_record", "Show HideRecord", false);
            note("Show the recording privacy control is saved locally; no floating recording control is connected.");
        }
        menuButton("Open Manual Shot Lab", "ShotLab");
        note("Enable Aim Lines requests Android display-over-other-apps permission and shows a manually adjustable line with two draggable handles. It does not detect balls or calculate a live game path.");
        note("The Manual Shot Lab is a separate offline calculator; it does not read the live game.");
    }

    private void buildShotLab() {
        shotCoordinateBars.clear();
        shotCoordinateLabels.clear();
        section("Manual Shot Lab");
        note("Offline billiards calculator. Drag the white cue ball or yellow object ball on the table, or use the coordinate sliders. The best unobstructed direct shot is recalculated as you move a ball.");
        coordinateSlider("shot_cue_x", "Cue Ball X", 20, 980, 180);
        coordinateSlider("shot_cue_y", "Cue Ball Y", 20, 480, 250);
        coordinateSlider("shot_object_x", "Object Ball X", 20, 980, 560);
        coordinateSlider("shot_object_y", "Object Ball Y", 20, 480, 250);

        int extraCount = prefs.getInt("shot_extra_count", 0);
        section("Additional Object Balls  •  " + extraCount + " / 8");
        LinearLayout ballActions = new LinearLayout(this);
        Button addBall = new Button(this);
        addBall.setText("Add Ball");
        addBall.setAllCaps(false);
        addBall.setEnabled(extraCount < 8);
        addBall.setOnClickListener(v -> {
            int next = prefs.getInt("shot_extra_count", 0) + 1;
            int[] startX = {390, 700, 820, 320, 640, 500, 760, 220};
            int[] startY = {360, 140, 360, 120, 400, 80, 250, 420};
            prefs.edit()
                    .putInt("shot_extra_" + next + "_x", startX[next - 1])
                    .putInt("shot_extra_" + next + "_y", startY[next - 1])
                    .putInt("shot_extra_count", next)
                    .apply();
            show("ShotLab");
        });
        Button removeBall = new Button(this);
        removeBall.setText("Remove Last");
        removeBall.setAllCaps(false);
        removeBall.setEnabled(extraCount > 0);
        removeBall.setOnClickListener(v -> {
            int count = prefs.getInt("shot_extra_count", 0);
            if (count > 0) {
                prefs.edit()
                        .remove("shot_extra_" + count + "_x")
                        .remove("shot_extra_" + count + "_y")
                        .putInt("shot_extra_count", count - 1)
                        .apply();
                show("ShotLab");
            }
        });
        ballActions.addView(addBall, new LinearLayout.LayoutParams(0, 48, 1));
        ballActions.addView(removeBall, new LinearLayout.LayoutParams(0, 48, 1));
        content.addView(ballActions);
        note("Every added ball can be dragged. The planner considers each object ball as a target and checks whether other balls block either path.");

        Button calculate = new Button(this);
        calculate.setText("Find Best Direct Shot");
        calculate.setAllCaps(false);
        calculate.setOnClickListener(v -> updateShotPreview());
        content.addView(calculate);

        shotCanvasView = new ShotCanvasView(this);
        shotCanvasView.setOnBallMovedListener((ballId, x, y) -> {
            if ("cue".equals(ballId)) {
                prefs.edit().putInt("shot_cue_x", x).putInt("shot_cue_y", y).apply();
                syncShotCoordinateSlider("shot_cue_x", x, 20);
                syncShotCoordinateSlider("shot_cue_y", y, 20);
            } else if ("object".equals(ballId)) {
                prefs.edit().putInt("shot_object_x", x).putInt("shot_object_y", y).apply();
                syncShotCoordinateSlider("shot_object_x", x, 20);
                syncShotCoordinateSlider("shot_object_y", y, 20);
            } else if (ballId.startsWith("extra-")) {
                try {
                    int index = Integer.parseInt(ballId.substring("extra-".length()));
                    if (index >= 1 && index <= 8) {
                        String prefix = "shot_extra_" + index;
                        prefs.edit().putInt(prefix + "_x", x).putInt(prefix + "_y", y).apply();
                    }
                } catch (NumberFormatException ignored) {
                    // Ignore unexpected IDs from the drawing view.
                }
            }
            updateShotPreview();
        });
        LinearLayout.LayoutParams canvasParams = new LinearLayout.LayoutParams(-1, 250);
        canvasParams.topMargin = 12;
        canvasParams.bottomMargin = 12;
        content.addView(shotCanvasView, canvasParams);
        shotResultView = text("", 14, true);
        content.addView(shotResultView);
        updateShotPreview();
    }

    private void coordinateSlider(String key, String label, int min, int max, int fallback) {
        int initial = Math.max(min, Math.min(max, prefs.getInt(key, fallback)));
        TextView title = text(label + ": " + initial, 14, false);
        content.addView(title);
        SeekBar bar = new SeekBar(this);
        bar.setMax(max - min);
        bar.setProgress(initial - min);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int value = progress + min;
                title.setText(label + ": " + value);
                if (fromUser) {
                    prefs.edit().putInt(key, value).apply();
                    updateShotPreview();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });
        content.addView(bar);
        shotCoordinateBars.put(key, bar);
        shotCoordinateLabels.put(key, title);
    }

    private void syncShotCoordinateSlider(String key, int value, int min) {
        SeekBar bar = shotCoordinateBars.get(key);
        TextView label = shotCoordinateLabels.get(key);
        if (bar != null) bar.setProgress(value - min);
        if (label != null) {
            String name = key;
            if ("shot_cue_x".equals(key)) name = "Cue Ball X";
            else if ("shot_cue_y".equals(key)) name = "Cue Ball Y";
            else if ("shot_object_x".equals(key)) name = "Object Ball X";
            else if ("shot_object_y".equals(key)) name = "Object Ball Y";
            label.setText(name + ": " + value);
        }
    }

    private void updateShotPreview() {
        if (shotCanvasView == null || shotResultView == null) return;
        List<PoolShotPlanner.Pocket> pockets = new ArrayList<>();
        pockets.add(new PoolShotPlanner.Pocket("top-left", new PoolShotPlanner.Point(0, 0), 34));
        pockets.add(new PoolShotPlanner.Pocket("top-middle", new PoolShotPlanner.Point(500, 0), 34));
        pockets.add(new PoolShotPlanner.Pocket("top-right", new PoolShotPlanner.Point(1000, 0), 34));
        pockets.add(new PoolShotPlanner.Pocket("bottom-left", new PoolShotPlanner.Point(0, 500), 34));
        pockets.add(new PoolShotPlanner.Pocket("bottom-middle", new PoolShotPlanner.Point(500, 500), 34));
        pockets.add(new PoolShotPlanner.Pocket("bottom-right", new PoolShotPlanner.Point(1000, 500), 34));
        PoolShotPlanner.Table table = new PoolShotPlanner.Table(1000, 500, 14, pockets);
        PoolShotPlanner.Ball cue = new PoolShotPlanner.Ball("cue",
                new PoolShotPlanner.Point(prefs.getInt("shot_cue_x", 180), prefs.getInt("shot_cue_y", 250)));
        PoolShotPlanner.Ball object = new PoolShotPlanner.Ball("object",
                new PoolShotPlanner.Point(prefs.getInt("shot_object_x", 560), prefs.getInt("shot_object_y", 250)));
        List<PoolShotPlanner.Ball> balls = new ArrayList<>();
        balls.add(object);
        int extraCount = Math.max(0, Math.min(8, prefs.getInt("shot_extra_count", 0)));
        for (int index = 1; index <= extraCount; index++) {
            String prefix = "shot_extra_" + index;
            PoolShotPlanner.Point center = new PoolShotPlanner.Point(
                    prefs.getInt(prefix + "_x", 390),
                    prefs.getInt(prefix + "_y", 360));
            balls.add(new PoolShotPlanner.Ball("extra-" + index, center));
        }
        List<PoolShotPlanner.ShotCandidate> candidates = PoolShotPlanner.findDirectShots(table, cue, balls);
        PoolShotPlanner.ShotCandidate best = candidates.isEmpty() ? null : candidates.get(0);
        shotCanvasView.setShot(table, cue, balls, best);
        if (best == null) {
            shotResultView.setText("No unobstructed direct shot found. Move the balls or try another setup.");
        } else {
            shotResultView.setText("Best shot: " + best.objectBallId + " → " + best.pocketId
                    + "\nCue travel: " + Math.round(best.cueTravel)
                    + "  •  Object travel: " + Math.round(best.objectTravel)
                    + "\nCut angle: " + Math.round(Math.toDegrees(best.cutAngleRadians)) + "°"
                    + "\nCandidates found: " + candidates.size());
        }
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
            note("Break-shot preferences are saved locally. Manual Shot Lab provides offline direct-shot geometry; automatic break detection, shot selection and game input are not connected.");
        }
    }

    private void buildAutoQueue() {
        section("AutoQueue");
        subTabs("AutoQueue", autoQueueSubTab, new String[]{"Coin Limit", "Table Choice", "Rewards"});
        if ("Coin Limit".equals(autoQueueSubTab)) {
            toggle("autoqueue_enabled", "Enable AutoQueue", false);
            choice("queue_game", "Game Type", new String[]{"8 Ball", "9 Ball", "Event Table"}, "8 Ball");
            slider("queue_max_coins", "Max Coins per Match (%)", 0, 100, 100);
            toggle("queue_stop_target", "Stop at Coin Target", false);
            note("Finish the current match, then stop queueing.");
            numberStepper("queue_limit", "Queue Limit", 1, 1000, 10);
            choice("queue_limit_unit", "Coin Unit", new String[]{"M", "B"}, "M");
            note("Queue target shown in the selected coin unit. It is saved locally only; no game balance is read.");
        } else if ("Table Choice".equals(autoQueueSubTab)) {
            choice("queue_selection_mode", "Table Selection", new String[]{"Highest Table", "Random Tables"}, "Highest Table");
            if ("Highest Table".equals(prefs.getString("queue_selection_mode", "Highest Table"))) {
                section("Maximum Table");
                note("No Limit — the actual maximum depends on unlocked tables reported by the game.");
                slider("queue_tables_below_highest", "Tables Below Highest", 0, 10, 0);
                toggle("queue_new_account", "New Account", false);
                section("Selection Rule");
                choice("queue_selection_rule", "Selection Rule", new String[]{"Highest, then lower"}, "Highest, then lower");
                note("Start from the highest unlocked table within your Coin Limit. Only available tables count; never goes below the lowest.");
            } else {
                section("Selected Tables");
                LinearLayout tableActions = new LinearLayout(this);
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
                tableActions.addView(allTables, new LinearLayout.LayoutParams(0, 48, 1));
                tableActions.addView(clearTables, new LinearLayout.LayoutParams(0, 48, 1));
                content.addView(tableActions);
                note("Selection: " + prefs.getString("queue_selected_tables", "All"));
                note("The independent AutoQueue selection policy is implemented and unit-tested for supplied table/balance data. The live game unlock and coin feed is not available yet, so individual table entries cannot be shown or selected.");
            }
        } else {
            toggle("queue_victory_box", "Auto Open Victory Box", false);
            note("Costs cash. This preference does not open boxes or spend currency until a supported game integration exists.");
        }
        buildQueuePlannerPreview();
        note("AutoQueue settings are stored locally. Table discovery, coin reads, matchmaking and queue execution are not connected to the game.");
    }

    private void buildQueuePlannerPreview() {
        section("Offline Table Selection Preview");
        note("Enter the table names, entry fees, and unlocked status you see in your game. This calculator only previews the selection policy; it never joins a match or reads your live balance.");

        content.addView(text("Current coin balance", 14, false));
        EditText balanceInput = new EditText(this);
        balanceInput.setContentDescription("Queue preview balance");
        balanceInput.setSingleLine(true);
        balanceInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        balanceInput.setTextColor(Color.WHITE);
        balanceInput.setHintTextColor(Color.LTGRAY);
        balanceInput.setHint("Enter current coin balance");
        content.addView(balanceInput);

        content.addView(text("Table rows: name,entry coins,unlocked", 14, false));
        EditText tableInput = new EditText(this);
        tableInput.setContentDescription("Queue preview table data");
        tableInput.setGravity(Gravity.TOP | Gravity.START);
        tableInput.setMinLines(3);
        tableInput.setMaxLines(7);
        tableInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        tableInput.setTextColor(Color.WHITE);
        tableInput.setHintTextColor(Color.LTGRAY);
        tableInput.setHint("One table per line, for example:\nLondon,1000,true\nMoscow,5000,false");
        content.addView(tableInput, new LinearLayout.LayoutParams(-1, -2));

        boolean randomModeForPreview = "Random Tables".equals(
                prefs.getString("queue_selection_mode", "Highest Table"));
        final EditText randomSelectionInput = randomModeForPreview ? new EditText(this) : null;
        if (randomModeForPreview) {
            section("Random Table Preview Selection");
            note("Type table names separated by commas. Leave blank to use the All / Clear selection above.");
            randomSelectionInput.setContentDescription("Queue preview selected table names");
            randomSelectionInput.setSingleLine(true);
            randomSelectionInput.setInputType(InputType.TYPE_CLASS_TEXT);
            randomSelectionInput.setTextColor(Color.WHITE);
            randomSelectionInput.setHintTextColor(Color.LTGRAY);
            randomSelectionInput.setHint("Example: London,Moscow");
            String savedSelection = prefs.getString("queue_selected_tables", "All");
            if (!"All".equals(savedSelection) && !"Clear".equals(savedSelection)) {
                randomSelectionInput.setText(savedSelection);
            }
            content.addView(randomSelectionInput);
        }

        TextView previewResult = text("Enter your values and tap Preview.", 14, true);
        previewResult.setContentDescription("Queue preview result");
        content.addView(previewResult);
        Button preview = new Button(this);
        preview.setText("Preview Table Selection");
        preview.setAllCaps(false);
        preview.setOnClickListener(v -> {
            try {
                String balanceText = balanceInput.getText().toString().trim();
                if (balanceText.isEmpty()) throw new IllegalArgumentException("Enter your current coin balance.");
                long balance = Long.parseLong(balanceText);
                if (balance < 0) throw new IllegalArgumentException("Coin balance cannot be negative.");

                List<QueueSelectionPlanner.TableOption> available =
                        QueueTableInputParser.parse(tableInput.getText().toString());
                Set<String> ids = new HashSet<>();
                for (QueueSelectionPlanner.TableOption table : available) {
                    ids.add(table.id);
                }

                boolean randomMode = randomModeForPreview;
                QueueSelectionPlanner.Mode mode = randomMode
                        ? QueueSelectionPlanner.Mode.RANDOM_SELECTED
                        : QueueSelectionPlanner.Mode.HIGHEST_THEN_LOWER;
                Set<String> selected = new HashSet<>();
                if (randomMode) {
                    String manualSelection = randomSelectionInput.getText().toString().trim();
                    if (!manualSelection.isEmpty()) {
                        for (String selectedId : manualSelection.split(",", -1)) {
                            String id = selectedId.trim();
                            if (id.isEmpty()) {
                                throw new IllegalArgumentException("Remove empty names from the selected-table list.");
                            }
                            if (!ids.contains(id)) {
                                throw new IllegalArgumentException("Selected table was not in the table rows: " + id);
                            }
                            if (!selected.add(id)) {
                                throw new IllegalArgumentException("Duplicate selected table: " + id);
                            }
                        }
                    } else {
                        String savedSelection = prefs.getString("queue_selected_tables", "All");
                        if ("All".equals(savedSelection)) {
                            selected.addAll(ids);
                        } else if (!"Clear".equals(savedSelection)) {
                            for (String selectedId : savedSelection.split(",")) {
                                if (!selectedId.trim().isEmpty()) selected.add(selectedId.trim());
                            }
                        }
                    }
                }

                List<QueueSelectionPlanner.TableOption> choices = QueueSelectionPlanner.select(
                        available,
                        balance,
                        prefs.getInt("queue_max_coins", 100),
                        0,
                        mode,
                        prefs.getInt("queue_tables_below_highest", 0),
                        selected,
                        System.currentTimeMillis());
                if (choices.isEmpty()) {
                    previewResult.setText("No eligible tables match this balance, unlock status, coin limit, and selection mode.");
                } else {
                    StringBuilder summary = new StringBuilder("Eligible tables (")
                            .append(choices.size()).append("):");
                    for (QueueSelectionPlanner.TableOption choice : choices) {
                        summary.append((char) 10).append("• ").append(choice.id)
                                .append(" — ").append(choice.entryCoins).append(" coins");
                    }
                    previewResult.setText(summary.toString());
                }
            } catch (IllegalArgumentException error) {
                previewResult.setText("Cannot preview: " + error.getMessage());
            }
        });
        content.addView(preview);
    }

    private void numberStepper(String key, String label, int min, int max, int fallback) {
        section(label);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        Button minus = new Button(this);
        minus.setText("−");
        TextView value = text(String.valueOf(prefs.getInt(key, fallback)), 18, true);
        value.setGravity(Gravity.CENTER);
        Button plus = new Button(this);
        plus.setText("+");
        row.addView(minus, new LinearLayout.LayoutParams(0, 48, 1));
        row.addView(value, new LinearLayout.LayoutParams(0, 48, 2));
        row.addView(plus, new LinearLayout.LayoutParams(0, 48, 1));
        minus.setOnClickListener(v -> {
            int next = Math.max(min, prefs.getInt(key, fallback) - 1);
            prefs.edit().putInt(key, next).apply();
            value.setText(String.valueOf(next));
        });
        plus.setOnClickListener(v -> {
            int next = Math.min(max, prefs.getInt(key, fallback) + 1);
            prefs.edit().putInt(key, next).apply();
            value.setText(String.valueOf(next));
        });
        content.addView(row);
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
                menuButton("FAQ / Help", "FAQ");
                section("Recovered feature areas");
                note("Speed Mode • Aim Lines • AutoPlay • AutoQueue • Device Manager • Data Manager • Premium / Reseller");
                break;
            case "Lines":
                buildAimLines();
                break;
            case "ShotLab":
                buildShotLab();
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
                Button shareDevice = new Button(this);
                shareDevice.setText("Share Device Details");
                shareDevice.setOnClickListener(v -> {
                    String details = "AimKing reconstruction device details\n"
                            + "Device: " + Build.MANUFACTURER + " " + Build.MODEL + "\n"
                            + "Android: " + Build.VERSION.RELEASE + "\n"
                            + "Local installation ID: " + localDeviceId + "\n"
                            + "Note: this is not an original AimKing FCode and does not activate a license.";
                    Intent send = new Intent(Intent.ACTION_SEND);
                    send.setType("text/plain");
                    send.putExtra(Intent.EXTRA_SUBJECT, "Device details");
                    send.putExtra(Intent.EXTRA_TEXT, details);
                    startActivity(Intent.createChooser(send, "Share device details"));
                });
                content.addView(shareDevice);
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
            case "FAQ":
                section("FAQ / Help");
                section("Google login failed?");
                note("Google sign-in is not implemented in this reconstruction. No Google Play account is read or authenticated.");
                section("How do I become VIP?");
                note("The original PAL licensing, VIP entitlement and purchase services are not connected. This app does not activate VIP or accept payments.");
                section("How do I log in with Google Play or Facebook?");
                note("Those original sign-in paths are unavailable here. Do not enter account passwords into an unconnected screen.");
                section("Do Aim Lines, AutoPlay, AutoQueue or Speed Mode run?");
                note("Live Aim Lines, AutoPlay, AutoQueue execution and Speed Mode are not connected to the game. Manual Shot Lab is available as a separate offline direct-shot calculator.");
                section("Can I restore the original Data Manager records?");
                note("No. The current Data Manager backs up this reconstruction's preferences only; it cannot read original MainData/RPData/NoRecord data.");
                section("Need account or purchase help?");
                note("Use the original service provider's official support channel. This reconstruction has no authenticated connection to that service.");
                break;
            case "Account":
                buildLocalAccount();
                break;
        }
    }
    private void buildLocalAccount() {
        LocalLicenseManager licenses = new LocalLicenseManager(
                getSharedPreferences("aimking_local_licenses", MODE_PRIVATE));
        section("Account & License");
        note(licenses.isActivated()
                ? "License status: ACTIVE on this installation"
                : "License status: NOT ACTIVATED");
        note("This is your replacement local license manager. It is separate from the original AimKing PAL account service.");

        EditText keyInput = new EditText(this);
        keyInput.setSingleLine(true);
        keyInput.setHint("License key (XXXXX-XXXXX-XXXXX)");
        keyInput.setTextColor(Color.WHITE);
        keyInput.setHintTextColor(Color.LTGRAY);
        keyInput.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        content.addView(keyInput);

        Button activate = new Button(this);
        activate.setText("ACTIVATE LICENSE");
        activate.setOnClickListener(v -> {
            if (licenses.activateLicense(keyInput.getText().toString())) {
                Toast.makeText(this, "License activated on this installation.",
                        Toast.LENGTH_LONG).show();
                show("Account");
            } else {
                Toast.makeText(this, "That key was not issued by this installation.",
                        Toast.LENGTH_LONG).show();
            }
        });
        content.addView(activate);

        section("Owner Key Management");
        EditText pinInput = new EditText(this);
        pinInput.setSingleLine(true);
        pinInput.setHint(licenses.hasOwnerPin() ? "Owner PIN (6–12 digits)" : "Create owner PIN (6–12 digits)");
        pinInput.setTextColor(Color.WHITE);
        pinInput.setHintTextColor(Color.LTGRAY);
        pinInput.setInputType(InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        content.addView(pinInput);

        if (!licenses.hasOwnerPin()) {
            Button setupPin = new Button(this);
            setupPin.setText("SET OWNER PIN");
            setupPin.setOnClickListener(v -> {
                String pin = pinInput.getText().toString();
                if (licenses.setOwnerPin(pin)) {
                    Toast.makeText(this, "Owner PIN created. Keep it private.",
                            Toast.LENGTH_LONG).show();
                    show("Account");
                } else {
                    Toast.makeText(this, "Use 6–12 digits. An owner PIN is already configured.",
                            Toast.LENGTH_LONG).show();
                }
            });
            content.addView(setupPin);
        } else {
            Button generate = new Button(this);
            generate.setText("GENERATE NEW LICENSE KEY");
            generate.setOnClickListener(v -> {
                String key = licenses.issueLicense(pinInput.getText().toString());
                if (key == null) {
                    Toast.makeText(this, "Incorrect owner PIN.", Toast.LENGTH_LONG).show();
                    return;
                }
                ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                        .setPrimaryClip(ClipData.newPlainText("New AimKing license key", key));
                note("New key: " + key + "\\nCopied to clipboard. Store it safely; it is only redeemable on this installation.");
                Toast.makeText(this, "New license key copied.", Toast.LENGTH_LONG).show();
            });
            content.addView(generate);
        }
        note("Issued keys on this installation: " + licenses.issuedCount());
        note("Local-only limitation: issued keys are stored on this phone and cannot activate another phone. Clearing app data removes this local license store. This is not a secure remote licensing service and does not unlock the original AimKing app.");
    }

    private static final int REQUEST_OVERLAY_PERMISSION = 4502;

    private void requestAimLineOverlay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Intent permission = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            try {
                startActivityForResult(permission, REQUEST_OVERLAY_PERMISSION);
                Toast.makeText(this, "Allow display over other apps to use the manual aim line.",
                        Toast.LENGTH_LONG).show();
            } catch (Exception error) {
                prefs.edit().putBoolean("lines_enabled", false).apply();
                Toast.makeText(this, "Overlay permission settings are unavailable.",
                        Toast.LENGTH_LONG).show();
                show("Lines");
            }
            return;
        }
        startAimLineOverlay();
    }

    private void startAimLineOverlay() {
        Intent service = new Intent(this, AimLineOverlayService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(service);
        } else {
            startService(service);
        }
    }

    private void stopAimLineOverlay() {
        stopService(new Intent(this, AimLineOverlayService.class));
    }

    private void refreshAimLineOverlay() {
        if (!Settings.canDrawOverlays(this)) return;
        Intent service = new Intent(this, AimLineOverlayService.class);
        service.setAction("com.recovered.aimking.REFRESH_MANUAL_AIM_LINE");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(service);
        } else {
            startService(service);
        }
    }

    private static final int REQUEST_EXPORT_SETTINGS = 4500;
    private static final int REQUEST_RESTORE_SETTINGS = 4501;

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_OVERLAY_PERMISSION) {
            if (Settings.canDrawOverlays(this) && prefs.getBoolean("lines_enabled", false)) {
                startAimLineOverlay();
            } else if (!Settings.canDrawOverlays(this)) {
                prefs.edit().putBoolean("lines_enabled", false).apply();
                Toast.makeText(this, "Overlay permission was not granted; Aim Lines remains off.",
                        Toast.LENGTH_LONG).show();
                if ("Lines".equals(currentTab)) show("Lines");
            }
            return;
        }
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
        if (!SettingsBackupRules.accepts(key, value)) return false;
        if (value instanceof Boolean) {
            editor.putBoolean(key, (Boolean) value);
        } else if (value instanceof Integer) {
            editor.putInt(key, (Integer) value);
        } else if (value instanceof String) {
            editor.putString(key, (String) value);
        } else {
            return false;
        }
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
                if (user) {
                    prefs.edit().putInt(key, value).apply();
                    if (("lines_width".equals(key) || "lines_transparency".equals(key))
                            && prefs.getBoolean("lines_enabled", false)) {
                        refreshAimLineOverlay();
                    }
                }
            }
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) {}
        });
        content.addView(bar);
    }
}
