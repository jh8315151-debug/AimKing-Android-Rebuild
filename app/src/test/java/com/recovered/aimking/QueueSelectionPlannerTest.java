package com.recovered.aimking;

import static org.junit.Assert.*;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import org.junit.Test;

public class QueueSelectionPlannerTest {
    private List<QueueSelectionPlanner.TableOption> tables() {
        return Arrays.asList(
                new QueueSelectionPlanner.TableOption("lowest", 100, true),
                new QueueSelectionPlanner.TableOption("mid-a", 500, true),
                new QueueSelectionPlanner.TableOption("mid-b", 500, true),
                new QueueSelectionPlanner.TableOption("high", 1000, true),
                new QueueSelectionPlanner.TableOption("locked", 200, false),
                new QueueSelectionPlanner.TableOption("too-expensive", 2000, true)
        );
    }

    @Test
    public void highestThenLowerRespectsBalanceAndCoinLimit() {
        List<QueueSelectionPlanner.TableOption> result = QueueSelectionPlanner.select(
                tables(), 1500, 100, 0,
                QueueSelectionPlanner.Mode.HIGHEST_THEN_LOWER, 0,
                Collections.<String>emptySet(), 7L);

        assertEquals(1, result.size());
        assertEquals("high", result.get(0).id);
    }

    @Test
    public void highestThenLowerIncludesOnlyRequestedLowerFeeTiers() {
        List<QueueSelectionPlanner.TableOption> result = QueueSelectionPlanner.select(
                tables(), 1500, 100, 0,
                QueueSelectionPlanner.Mode.HIGHEST_THEN_LOWER, 1,
                Collections.<String>emptySet(), 7L);

        assertEquals(3, result.size());
        assertEquals("high", result.get(0).id);
        assertEquals(500, result.get(1).entryCoins);
        assertEquals(500, result.get(2).entryCoins);
    }

    @Test
    public void maximumTableCeilingAndPercentLimitAreBothApplied() {
        List<QueueSelectionPlanner.TableOption> result = QueueSelectionPlanner.select(
                tables(), 1000, 60, 550,
                QueueSelectionPlanner.Mode.HIGHEST_THEN_LOWER, 10,
                Collections.<String>emptySet(), 7L);

        assertEquals(3, result.size());
        assertEquals(500, result.get(0).entryCoins);
    }

    @Test
    public void randomModeUsesOnlySelectedUnlockedAffordableTables() {
        List<QueueSelectionPlanner.TableOption> result = QueueSelectionPlanner.select(
                tables(), 1500, 100, 0,
                QueueSelectionPlanner.Mode.RANDOM_SELECTED, 0,
                new HashSet<>(Arrays.asList("lowest", "locked", "high", "too-expensive")), 123L);

        assertEquals(2, result.size());
        for (QueueSelectionPlanner.TableOption option : result) {
            assertTrue(option.id.equals("lowest") || option.id.equals("high"));
        }
    }

    @Test
    public void zeroPercentLimitOnlyAllowsFreeTables() {
        List<QueueSelectionPlanner.TableOption> result = QueueSelectionPlanner.select(
                Arrays.asList(
                        new QueueSelectionPlanner.TableOption("free", 0, true),
                        new QueueSelectionPlanner.TableOption("paid", 1, true)
                ),
                1000, 0, 0,
                QueueSelectionPlanner.Mode.HIGHEST_THEN_LOWER, 0,
                Collections.<String>emptySet(), 7L);

        assertEquals(1, result.size());
        assertEquals("free", result.get(0).id);
    }

    @Test
    public void rejectsInvalidPolicyInputs() {
        try {
            QueueSelectionPlanner.select(tables(), -1, 100, 0,
                    QueueSelectionPlanner.Mode.HIGHEST_THEN_LOWER, 0,
                    Collections.<String>emptySet(), 0L);
            fail("Negative balance should be rejected");
        } catch (IllegalArgumentException expected) {
            // expected
        }

        try {
            QueueSelectionPlanner.select(tables(), 100, 101, 0,
                    QueueSelectionPlanner.Mode.HIGHEST_THEN_LOWER, 0,
                    Collections.<String>emptySet(), 0L);
            fail("Coin limit over 100% should be rejected");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }
}
