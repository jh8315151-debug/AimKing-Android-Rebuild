package com.recovered.aimking;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Independent AutoQueue table-selection policy.
 *
 * Callers must provide current unlocked-table and coin data from an authorized
 * game-state source. This class does not obtain game data or start matches.
 */
public final class QueueSelectionPlanner {
    public enum Mode { HIGHEST_THEN_LOWER, RANDOM_SELECTED }

    public static final class TableOption {
        public final String id;
        public final long entryCoins;
        public final boolean unlocked;

        public TableOption(String id, long entryCoins, boolean unlocked) {
            if (id == null || id.trim().isEmpty()) throw new IllegalArgumentException("Table id is required");
            if (entryCoins < 0) throw new IllegalArgumentException("Entry coins cannot be negative");
            this.id = id;
            this.entryCoins = entryCoins;
            this.unlocked = unlocked;
        }
    }

    private QueueSelectionPlanner() { }

    /**
     * Returns eligible tables in queue order. A zero maximumEntryCoins means
     * no additional maximum-table ceiling.
     *
     * For HIGHEST_THEN_LOWER, tables are selected by distinct entry-fee tiers:
     * the highest eligible tier plus up to tablesBelowHighest lower tiers.
     * For RANDOM_SELECTED, only IDs in selectedTableIds are considered.
     */
    public static List<TableOption> select(
            List<TableOption> availableTables,
            long currentBalance,
            int coinLimitPercent,
            long maximumEntryCoins,
            Mode mode,
            int tablesBelowHighest,
            Set<String> selectedTableIds,
            long randomSeed) {

        if (availableTables == null) throw new IllegalArgumentException("Available tables are required");
        if (currentBalance < 0) throw new IllegalArgumentException("Balance cannot be negative");
        if (coinLimitPercent < 0 || coinLimitPercent > 100) throw new IllegalArgumentException("Coin limit must be 0–100%");
        if (maximumEntryCoins < 0) throw new IllegalArgumentException("Maximum entry coins cannot be negative");
        if (mode == null) throw new IllegalArgumentException("Selection mode is required");
        if (tablesBelowHighest < 0 || tablesBelowHighest > 100) {
            throw new IllegalArgumentException("Tables below highest must be 0–100");
        }

        long balanceLimit = percentageFloor(currentBalance, coinLimitPercent);
        long effectiveLimit = maximumEntryCoins == 0 ? balanceLimit : Math.min(balanceLimit, maximumEntryCoins);

        List<TableOption> eligible = new ArrayList<>();
        for (TableOption option : availableTables) {
            if (option != null && option.unlocked && option.entryCoins <= effectiveLimit) {
                eligible.add(option);
            }
        }

        if (mode == Mode.RANDOM_SELECTED) {
            Set<String> selected = selectedTableIds == null
                    ? Collections.<String>emptySet()
                    : new HashSet<>(selectedTableIds);
            Iterator<TableOption> iterator = eligible.iterator();
            while (iterator.hasNext()) {
                if (!selected.contains(iterator.next().id)) iterator.remove();
            }
            Collections.sort(eligible, byFeeThenId());
            Collections.shuffle(eligible, new Random(randomSeed));
            return Collections.unmodifiableList(eligible);
        }

        if (eligible.isEmpty()) return Collections.emptyList();

        Collections.sort(eligible, byFeeThenId());
        Set<Long> allowedFeeTiers = new HashSet<>();
        int tiersToInclude = tablesBelowHighest + 1;
        for (TableOption option : eligible) {
            if (!allowedFeeTiers.contains(option.entryCoins)) {
                if (allowedFeeTiers.size() >= tiersToInclude) break;
                allowedFeeTiers.add(option.entryCoins);
            }
        }

        List<TableOption> result = new ArrayList<>();
        for (TableOption option : eligible) {
            if (allowedFeeTiers.contains(option.entryCoins)) result.add(option);
        }
        return Collections.unmodifiableList(result);
    }

    private static long percentageFloor(long amount, int percent) {
        return (amount / 100L) * percent + ((amount % 100L) * percent) / 100L;
    }

    private static Comparator<TableOption> byFeeThenId() {
        return new Comparator<TableOption>() {
            @Override public int compare(TableOption first, TableOption second) {
                int feeOrder = Long.compare(second.entryCoins, first.entryCoins);
                return feeOrder != 0 ? feeOrder : first.id.compareTo(second.id);
            }
        };
    }
}
