package com.recovered.aimking;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

/**
 * Independent direct-shot geometry for a standard pocket billiards table.
 *
 * This class consumes coordinates supplied by a future, authorized game-state
 * reader. It does not capture the screen, inspect another app, draw overlays,
 * or send game input.
 */
public final class PoolShotPlanner {
    private static final double EPSILON = 1.0e-8;

    private PoolShotPlanner() { }

    public static final class Point {
        public final double x;
        public final double y;

        public Point(double x, double y) {
            if (Double.isNaN(x) || Double.isInfinite(x)
                    || Double.isNaN(y) || Double.isInfinite(y)) {
                throw new IllegalArgumentException("Point coordinates must be finite");
            }
            this.x = x;
            this.y = y;
        }

        public double distanceTo(Point other) {
            return Math.hypot(other.x - x, other.y - y);
        }
    }

    public static final class Ball {
        public final String id;
        public final Point center;

        public Ball(String id, Point center) {
            if (id == null || id.trim().isEmpty()) throw new IllegalArgumentException("Ball id is required");
            if (center == null) throw new IllegalArgumentException("Ball center is required");
            this.id = id;
            this.center = center;
        }
    }

    public static final class Pocket {
        public final String id;
        public final Point center;
        public final double captureRadius;

        public Pocket(String id, Point center, double captureRadius) {
            if (id == null || id.trim().isEmpty()) throw new IllegalArgumentException("Pocket id is required");
            if (center == null) throw new IllegalArgumentException("Pocket center is required");
            if ((Double.isNaN(captureRadius) || Double.isInfinite(captureRadius)) || captureRadius <= 0) {
                throw new IllegalArgumentException("Pocket capture radius must be positive");
            }
            this.id = id;
            this.center = center;
            this.captureRadius = captureRadius;
        }
    }

    public static final class Table {
        public final double width;
        public final double height;
        public final double ballRadius;
        public final List<Pocket> pockets;

        public Table(double width, double height, double ballRadius, List<Pocket> pockets) {
            if (Double.isNaN(width) || Double.isInfinite(width) || Double.isNaN(height) || Double.isInfinite(height) ||
                    Double.isNaN(ballRadius) || Double.isInfinite(ballRadius) || width <= 0 || height <= 0 || ballRadius <= 0) {
                throw new IllegalArgumentException("Table dimensions and ball radius must be positive");
            }
            if (pockets == null || pockets.isEmpty()) {
                throw new IllegalArgumentException("At least one pocket is required");
            }
            this.width = width;
            this.height = height;
            this.ballRadius = ballRadius;
            this.pockets = Collections.unmodifiableList(new ArrayList<>(pockets));
        }

        public boolean containsBallCenter(Point point) {
            return point.x >= ballRadius && point.x <= width - ballRadius
                    && point.y >= ballRadius && point.y <= height - ballRadius;
        }
    }

    public static final class ShotCandidate {
        public final String objectBallId;
        public final String pocketId;
        public final Point cueAimPoint;
        public final Point objectBallTarget;
        public final double cueTravel;
        public final double objectTravel;
        public final double cutAngleRadians;
        public final double score;

        private ShotCandidate(String objectBallId, String pocketId, Point cueAimPoint,
                              Point objectBallTarget, double cueTravel, double objectTravel,
                              double cutAngleRadians, double score) {
            this.objectBallId = objectBallId;
            this.pocketId = pocketId;
            this.cueAimPoint = cueAimPoint;
            this.objectBallTarget = objectBallTarget;
            this.cueTravel = cueTravel;
            this.objectTravel = objectTravel;
            this.cutAngleRadians = cutAngleRadians;
            this.score = score;
        }
    }

    /**
     * Finds unobstructed, straight-line cue-ball/object-ball/pocket candidates.
     * Cushion banks, spin, ball physics, pocket jaw geometry, and game rules
     * are deliberately outside this first geometry layer.
     */
    public static List<ShotCandidate> findDirectShots(Table table, Ball cueBall, List<Ball> balls) {
        if (table == null || cueBall == null || balls == null) {
            throw new IllegalArgumentException("Table, cue ball, and ball list are required");
        }
        if (!table.containsBallCenter(cueBall.center)) return Collections.emptyList();

        List<Ball> all = new ArrayList<>();
        Set<String> ballIds = new HashSet<>();
        for (Ball ball : balls) {
            if (ball == null) continue;
            if (!ballIds.add(ball.id)) {
                throw new IllegalArgumentException("Ball IDs must be unique");
            }
            if (!ball.id.equals(cueBall.id)) all.add(ball);
        }

        List<ShotCandidate> candidates = new ArrayList<>();
        double diameter = table.ballRadius * 2.0;

        for (Ball objectBall : all) {
            if (!table.containsBallCenter(objectBall.center)) continue;
            for (Pocket pocket : table.pockets) {
                double objectToPocket = objectBall.center.distanceTo(pocket.center);
                if (objectToPocket <= EPSILON) continue;

                double objectDx = (pocket.center.x - objectBall.center.x) / objectToPocket;
                double objectDy = (pocket.center.y - objectBall.center.y) / objectToPocket;
                Point ghostBall = new Point(
                        objectBall.center.x - objectDx * diameter,
                        objectBall.center.y - objectDy * diameter
                );
                if (!table.containsBallCenter(ghostBall)) continue;

                double cueToGhost = cueBall.center.distanceTo(ghostBall);
                if (cueToGhost <= EPSILON) continue;

                double cueDx = (ghostBall.x - cueBall.center.x) / cueToGhost;
                double cueDy = (ghostBall.y - cueBall.center.y) / cueToGhost;
                double dot = clamp(cueDx * objectDx + cueDy * objectDy, -1.0, 1.0);
                double cutAngle = Math.acos(dot);

                List<Ball> blockers = new ArrayList<>();
                for (Ball possibleBlocker : all) {
                    if (!possibleBlocker.id.equals(objectBall.id)) blockers.add(possibleBlocker);
                }

                if (isBlocked(cueBall.center, ghostBall, blockers, diameter)) continue;
                if (isBlocked(objectBall.center, pocket.center, blockers, diameter)) continue;

                // Lower score favours shorter travel and smaller cut angles.
                double score = cueToGhost + objectToPocket + (cutAngle * diameter);
                candidates.add(new ShotCandidate(objectBall.id, pocket.id, ghostBall,
                        pocket.center, cueToGhost, objectToPocket, cutAngle, score));
            }
        }

        Collections.sort(candidates, new java.util.Comparator<ShotCandidate>() {
            @Override public int compare(ShotCandidate first, ShotCandidate second) {
                return Double.compare(first.score, second.score);
            }
        });
        return Collections.unmodifiableList(candidates);
    }

    private static boolean isBlocked(Point start, Point end, List<Ball> blockers, double clearance) {
        for (Ball blocker : blockers) {
            if (distanceToSegment(blocker.center, start, end) < clearance - EPSILON) return true;
        }
        return false;
    }

    static double distanceToSegment(Point point, Point start, Point end) {
        double dx = end.x - start.x;
        double dy = end.y - start.y;
        double lengthSquared = dx * dx + dy * dy;
        if (lengthSquared <= EPSILON) return point.distanceTo(start);
        double projection = ((point.x - start.x) * dx + (point.y - start.y) * dy) / lengthSquared;
        double t = clamp(projection, 0.0, 1.0);
        Point closest = new Point(start.x + t * dx, start.y + t * dy);
        return point.distanceTo(closest);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
