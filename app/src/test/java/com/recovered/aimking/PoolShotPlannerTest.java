package com.recovered.aimking;

import static org.junit.Assert.*;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class PoolShotPlannerTest {
    private PoolShotPlanner.Table straightTable() {
        return new PoolShotPlanner.Table(100, 50, 2,
                Collections.singletonList(new PoolShotPlanner.Pocket(
                        "right-middle", new PoolShotPlanner.Point(98, 25), 3.5)));
    }

    @Test
    public void computesGhostBallPositionForStraightShot() {
        PoolShotPlanner.Table table = straightTable();
        PoolShotPlanner.Ball cue = new PoolShotPlanner.Ball("cue", new PoolShotPlanner.Point(40, 25));
        PoolShotPlanner.Ball object = new PoolShotPlanner.Ball("eight", new PoolShotPlanner.Point(60, 25));

        List<PoolShotPlanner.ShotCandidate> shots =
                PoolShotPlanner.findDirectShots(table, cue, Collections.singletonList(object));

        assertEquals(1, shots.size());
        assertEquals(56.0, shots.get(0).cueAimPoint.x, 1.0e-6);
        assertEquals(25.0, shots.get(0).cueAimPoint.y, 1.0e-6);
        assertEquals(0.0, shots.get(0).cutAngleRadians, 1.0e-6);
        assertEquals("eight", shots.get(0).objectBallId);
        assertEquals("right-middle", shots.get(0).pocketId);
    }

    @Test
    public void rejectsCuePathBlockedByAnotherBall() {
        PoolShotPlanner.Table table = straightTable();
        PoolShotPlanner.Ball cue = new PoolShotPlanner.Ball("cue", new PoolShotPlanner.Point(40, 25));
        PoolShotPlanner.Ball object = new PoolShotPlanner.Ball("eight", new PoolShotPlanner.Point(60, 25));
        PoolShotPlanner.Ball blocker = new PoolShotPlanner.Ball("blocker", new PoolShotPlanner.Point(50, 25));

        List<PoolShotPlanner.ShotCandidate> shots =
                PoolShotPlanner.findDirectShots(table, cue, Arrays.asList(object, blocker));

        assertTrue(shots.isEmpty());
    }

    @Test
    public void rejectsObjectPathBlockedByAnotherBall() {
        PoolShotPlanner.Table table = straightTable();
        PoolShotPlanner.Ball cue = new PoolShotPlanner.Ball("cue", new PoolShotPlanner.Point(40, 25));
        PoolShotPlanner.Ball object = new PoolShotPlanner.Ball("eight", new PoolShotPlanner.Point(60, 25));
        PoolShotPlanner.Ball blocker = new PoolShotPlanner.Ball("blocker", new PoolShotPlanner.Point(80, 25));

        List<PoolShotPlanner.ShotCandidate> shots =
                PoolShotPlanner.findDirectShots(table, cue, Arrays.asList(object, blocker));

        assertTrue(shots.isEmpty());
    }

    @Test
    public void rejectsGhostBallOutsidePlayingSurface() {
        PoolShotPlanner.Table table = straightTable();
        PoolShotPlanner.Ball cue = new PoolShotPlanner.Ball("cue", new PoolShotPlanner.Point(10, 25));
        PoolShotPlanner.Ball object = new PoolShotPlanner.Ball("eight", new PoolShotPlanner.Point(3, 25));

        assertTrue(PoolShotPlanner.findDirectShots(table, cue, Collections.singletonList(object)).isEmpty());
    }

    @Test
    public void evaluatesMultipleObjectBallsAndRanksAllTargets() {
        PoolShotPlanner.Table table = straightTable();
        PoolShotPlanner.Ball cue = new PoolShotPlanner.Ball("cue",
                new PoolShotPlanner.Point(40, 25));
        PoolShotPlanner.Ball first = new PoolShotPlanner.Ball("eight",
                new PoolShotPlanner.Point(60, 25));
        PoolShotPlanner.Ball second = new PoolShotPlanner.Ball("nine",
                new PoolShotPlanner.Point(60, 12));

        List<PoolShotPlanner.ShotCandidate> shots =
                PoolShotPlanner.findDirectShots(table, cue, Arrays.asList(first, second));

        assertEquals(2, shots.size());
        assertEquals("eight", shots.get(0).objectBallId);
        assertEquals("nine", shots.get(1).objectBallId);
        assertTrue(shots.get(0).score <= shots.get(1).score);
    }

    @Test
    public void rejectsNonFiniteCoordinates() {
        try {
            new PoolShotPlanner.Point(Double.NaN, 10);
            fail("Expected NaN coordinates to be rejected");
        } catch (IllegalArgumentException expected) {
            // expected
        }
        try {
            new PoolShotPlanner.Point(10, Double.POSITIVE_INFINITY);
            fail("Expected infinite coordinates to be rejected");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void rejectsDuplicateBallIds() {
        PoolShotPlanner.Table table = straightTable();
        PoolShotPlanner.Ball cue = new PoolShotPlanner.Ball("cue",
                new PoolShotPlanner.Point(40, 25));
        PoolShotPlanner.Ball first = new PoolShotPlanner.Ball("eight",
                new PoolShotPlanner.Point(60, 25));
        PoolShotPlanner.Ball duplicate = new PoolShotPlanner.Ball("eight",
                new PoolShotPlanner.Point(70, 25));
        try {
            PoolShotPlanner.findDirectShots(table, cue, Arrays.asList(first, duplicate));
            fail("Expected duplicate ball IDs to be rejected");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void validatesTableAndPocketInputs() {
        try {
            new PoolShotPlanner.Table(0, 50, 2,
                    Collections.singletonList(new PoolShotPlanner.Pocket(
                            "p", new PoolShotPlanner.Point(0, 0), 3)));
            fail("Expected invalid table dimensions to be rejected");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }
}
