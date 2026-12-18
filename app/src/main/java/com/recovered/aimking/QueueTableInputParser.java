package com.recovered.aimking;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Parses user-entered table rows for the offline AutoQueue preview. */
public final class QueueTableInputParser {
    private static final int MAX_TABLES = 30;
    private static final int MAX_NAME_LENGTH = 40;

    private QueueTableInputParser() { }

    /**
     * Parses one table per line in the form: name,entry coins,unlocked.
     * No game account or live balance is read by this parser.
     */
    public static List<QueueSelectionPlanner.TableOption> parse(String input) {
        if (input == null || input.trim().isEmpty()) {
            throw new IllegalArgumentException("Enter at least one table row.");
        }

        List<QueueSelectionPlanner.TableOption> tables = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        String[] rows = input.split("\\r?\\n");
        for (String row : rows) {
            String line = row.trim();
            if (line.isEmpty()) continue;

            String[] fields = line.split(",", -1);
            if (fields.length != 3) {
                throw new IllegalArgumentException("Each row must be name,entry coins,unlocked.");
            }

            String id = fields[0].trim();
            if (id.isEmpty() || id.length() > MAX_NAME_LENGTH) {
                throw new IllegalArgumentException("Table names must contain 1–40 characters.");
            }
            if (!ids.add(id)) {
                throw new IllegalArgumentException("Duplicate table name: " + id);
            }

            long entryCoins;
            try {
                entryCoins = Long.parseLong(fields[1].trim());
            } catch (NumberFormatException invalidCoins) {
                throw new IllegalArgumentException("Invalid entry coin amount for " + id + ".");
            }

            String unlockedText = fields[2].trim();
            if (!"true".equalsIgnoreCase(unlockedText)
                    && !"false".equalsIgnoreCase(unlockedText)) {
                throw new IllegalArgumentException("Unlocked must be true or false for " + id + ".");
            }

            tables.add(new QueueSelectionPlanner.TableOption(
                    id, entryCoins, Boolean.parseBoolean(unlockedText)));
            if (tables.size() > MAX_TABLES) {
                throw new IllegalArgumentException("Enter no more than 30 tables at a time.");
            }
        }

        if (tables.isEmpty()) {
            throw new IllegalArgumentException("Enter at least one table row.");
        }
        return tables;
    }
}
