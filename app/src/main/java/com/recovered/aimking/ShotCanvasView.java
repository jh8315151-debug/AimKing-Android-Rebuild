package com.recovered.aimking;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;
import android.view.MotionEvent;

import java.util.Collections;
import java.util.List;

/** Draws the offline manual shot calculation on a simple pool-table diagram. */
public final class ShotCanvasView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private PoolShotPlanner.Table table;
    private PoolShotPlanner.Ball cueBall;
    private List<PoolShotPlanner.Ball> balls = Collections.emptyList();
    private PoolShotPlanner.ShotCandidate candidate;
    private OnBallMovedListener moveListener;
    private String movingBallId;

    public interface OnBallMovedListener {
        void onBallMoved(String ballId, int x, int y);
    }

    public void setOnBallMovedListener(OnBallMovedListener listener) {
        moveListener = listener;
    }

    public ShotCanvasView(Context context) {
        super(context);
        setMinimumHeight(220);
        setBackgroundColor(Color.rgb(22, 20, 30));
    }

    public void setShot(PoolShotPlanner.Table table,
                        PoolShotPlanner.Ball cueBall,
                        List<PoolShotPlanner.Ball> balls,
                        PoolShotPlanner.ShotCandidate candidate) {
        this.table = table;
        this.cueBall = cueBall;
        this.balls = balls == null ? Collections.<PoolShotPlanner.Ball>emptyList() : balls;
        this.candidate = candidate;
        invalidate();
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (table == null || cueBall == null) return false;
        float padding = 28f;
        float scale = Math.min((getWidth() - padding * 2f) / (float) table.width,
                (getHeight() - padding * 2f) / (float) table.height);
        if (scale <= 0) return false;
        float left = (getWidth() - (float) table.width * scale) / 2f;
        float top = (getHeight() - (float) table.height * scale) / 2f;
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            float[] cue = map(cueBall.center, left, top, scale);
            float radius = Math.max((float) table.ballRadius * scale * 2.2f,
                    24f * getResources().getDisplayMetrics().density);
            if (distance(event.getX(), event.getY(), cue[0], cue[1]) <= radius) {
                movingBallId = cueBall.id;
                return true;
            }
            for (PoolShotPlanner.Ball ball : balls) {
                float[] point = map(ball.center, left, top, scale);
                if (distance(event.getX(), event.getY(), point[0], point[1]) <= radius) {
                    movingBallId = ball.id;
                    return true;
                }
            }
            return false;
        }
        if (event.getAction() == MotionEvent.ACTION_MOVE && movingBallId != null) {
            int x = Math.max((int) table.ballRadius, Math.min((int) (table.width - table.ballRadius), Math.round((event.getX() - left) / scale)));
            int y = Math.max((int) table.ballRadius, Math.min((int) (table.height - table.ballRadius), Math.round((event.getY() - top) / scale)));
            if (moveListener != null) moveListener.onBallMoved(movingBallId, x, y);
            return true;
        }
        if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
            movingBallId = null;
            return true;
        }
        return true;
    }

    private float distance(float x1, float y1, float x2, float y2) {
        return (float) Math.hypot(x2 - x1, y2 - y1);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (table == null || cueBall == null) return;

        float padding = 28f;
        float scaleX = (getWidth() - padding * 2f) / (float) table.width;
        float scaleY = (getHeight() - padding * 2f) / (float) table.height;
        float scale = Math.min(scaleX, scaleY);
        float tableWidth = (float) table.width * scale;
        float tableHeight = (float) table.height * scale;
        float left = (getWidth() - tableWidth) / 2f;
        float top = (getHeight() - tableHeight) / 2f;

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.rgb(16, 91, 66));
        canvas.drawRoundRect(left, top, left + tableWidth, top + tableHeight, 14f, 14f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(5f);
        paint.setColor(Color.rgb(143, 95, 55));
        canvas.drawRoundRect(left, top, left + tableWidth, top + tableHeight, 14f, 14f, paint);

        float ballRadius = (float) table.ballRadius * scale;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.BLACK);
        for (PoolShotPlanner.Pocket pocket : table.pockets) {
            float[] point = map(pocket.center, left, top, scale);
            canvas.drawCircle(point[0], point[1], ballRadius * 1.55f, paint);
        }

        if (candidate != null) {
            float[] ghost = map(candidate.cueAimPoint, left, top, scale);
            float[] pocket = map(candidate.objectBallTarget, left, top, scale);
            float[] cue = map(cueBall.center, left, top, scale);
            PoolShotPlanner.Point object = findObject(candidate.objectBallId);
            if (object != null) {
                float[] objectPoint = map(object, left, top, scale);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(3f);
                paint.setColor(Color.rgb(72, 220, 255));
                canvas.drawLine(cue[0], cue[1], ghost[0], ghost[1], paint);
                paint.setColor(Color.rgb(255, 211, 78));
                canvas.drawLine(objectPoint[0], objectPoint[1], pocket[0], pocket[1], paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2f);
                paint.setColor(Color.rgb(72, 220, 255));
                canvas.drawCircle(ghost[0], ghost[1], ballRadius, paint);
            }
        }

        paint.setStyle(Paint.Style.FILL);
        for (PoolShotPlanner.Ball ball : balls) {
            float[] point = map(ball.center, left, top, scale);
            paint.setColor(Color.rgb(242, 190, 52));
            canvas.drawCircle(point[0], point[1], ballRadius, paint);
        }
        float[] cuePoint = map(cueBall.center, left, top, scale);
        paint.setColor(Color.WHITE);
        canvas.drawCircle(cuePoint[0], cuePoint[1], ballRadius, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f);
        paint.setColor(Color.LTGRAY);
        canvas.drawCircle(cuePoint[0], cuePoint[1], ballRadius, paint);
    }

    private PoolShotPlanner.Point findObject(String id) {
        for (PoolShotPlanner.Ball ball : balls) {
            if (ball.id.equals(id)) return ball.center;
        }
        return null;
    }

    private float[] map(PoolShotPlanner.Point point, float left, float top, float scale) {
        return new float[]{left + (float) point.x * scale, top + (float) point.y * scale};
    }
}
