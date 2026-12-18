package com.recovered.aimking;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

/**
 * User-controlled aim guide. It draws a manual line only; it does not inspect
 * game frames, recognize balls, automate gestures, or change game state.
 */
public final class AimLineOverlayService extends Service {
    private static final String CHANNEL_ID = "aimking_manual_aim_guide";
    private static final String ACTION_STOP = "com.recovered.aimking.STOP_MANUAL_AIM_LINE";
    private static final String ACTION_REFRESH = "com.recovered.aimking.REFRESH_MANUAL_AIM_LINE";
    private static final int NOTIFICATION_ID = 3681;
    private static final int PREFS_MODE = Context.MODE_PRIVATE;

    private WindowManager windowManager;
    private SharedPreferences prefs;
    private LineView lineView;
    private HandleView startHandle;
    private HandleView endHandle;
    private WindowManager.LayoutParams lineParams;
    private WindowManager.LayoutParams startParams;
    private WindowManager.LayoutParams endParams;
    private int screenWidth;
    private int screenHeight;
    private int handleSize;
    private boolean viewsAdded;

    @Override public void onCreate() {
        super.onCreate();
        prefs = getSharedPreferences("aimking_settings", PREFS_MODE);
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        screenWidth = metrics.widthPixels;
        screenHeight = metrics.heightPixels;
        handleSize = Math.round(48f * metrics.density);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            prefs.edit().putBoolean("lines_enabled", false)
                    .putBoolean("aim_line_overlay_running", false).apply();
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!Settings.canDrawOverlays(this)) {
            prefs.edit().putBoolean("lines_enabled", false)
                    .putBoolean("aim_line_overlay_running", false).apply();
            stopSelf();
            return START_NOT_STICKY;
        }
        startForeground(NOTIFICATION_ID, buildNotification());
        try {
            if (intent != null && ACTION_REFRESH.equals(intent.getAction()) && viewsAdded) {
                removeView(endHandle);
                removeView(startHandle);
                removeView(lineView);
                viewsAdded = false;
            }
            if (!viewsAdded) addOverlayViews();
            refreshLine();
            prefs.edit().putBoolean("aim_line_overlay_running", true).apply();
            return START_STICKY;
        } catch (RuntimeException error) {
            removeView(endHandle);
            removeView(startHandle);
            removeView(lineView);
            viewsAdded = false;
            prefs.edit().putBoolean("lines_enabled", false)
                    .putBoolean("aim_line_overlay_running", false).apply();
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
    }

    private Notification buildNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Manual Aim Guide", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Shown while the manually positioned aim line is active.");
            manager.createNotificationChannel(channel);
            Notification.Builder builder = new Notification.Builder(this, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_menu_view)
                    .setContentTitle("AimKing manual aim guide")
                    .setContentText("Drag the two handles to position the guide line.")
                    .setOngoing(true);
            addStopAction(builder);
            return builder.build();
        }
        Notification.Builder builder = new Notification.Builder(this)
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setContentTitle("AimKing manual aim guide")
                .setContentText("Drag the two handles to position the guide line.")
                .setOngoing(true);
        addStopAction(builder);
        return builder.build();
    }

    private void addStopAction(Notification.Builder builder) {
        Intent stop = new Intent(this, AimLineOverlayService.class);
        stop.setAction(ACTION_STOP);
        int pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pendingFlags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pendingIntent = PendingIntent.getService(
                this, NOTIFICATION_ID + 1, stop, pendingFlags);
        builder.addAction(android.R.drawable.ic_media_pause, "Stop", pendingIntent);
    }

    private int overlayWindowType() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
    }

    private void addOverlayViews() {
        lineView = new LineView(this);
        lineView.setContentDescription("Manual aim line; drag the blue and yellow handles to reposition it.");
        lineParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                overlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | secureOverlayFlag(),
                PixelFormat.TRANSLUCENT);
        lineParams.gravity = Gravity.TOP | Gravity.LEFT;
        // Keep combined overlay opacity below Android 12's default 0.8 touch pass-through limit.
        lineParams.alpha = 0.40f;
        windowManager.addView(lineView, lineParams);

        int startX = prefs.getInt("line_start_x", screenWidth / 4);
        int startY = prefs.getInt("line_start_y", screenHeight / 2);
        int endX = prefs.getInt("line_end_x", (screenWidth * 3) / 4);
        int endY = prefs.getInt("line_end_y", screenHeight / 2);

        startHandle = new HandleView(this, true);
        endHandle = new HandleView(this, false);
        startParams = handleParams(startX, startY);
        endParams = handleParams(endX, endY);
        windowManager.addView(startHandle, startParams);
        windowManager.addView(endHandle, endParams);
        attachDrag(startHandle, startParams, true);
        attachDrag(endHandle, endParams, false);
        viewsAdded = true;
    }

    static int secureOverlayFlags(boolean hideStreamEnabled) {
        return hideStreamEnabled ? WindowManager.LayoutParams.FLAG_SECURE : 0;
    }

    private int secureOverlayFlag() {
        return secureOverlayFlags(prefs.getBoolean("lines_hide_stream", false));
    }

    private WindowManager.LayoutParams handleParams(int centerX, int centerY) {
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                handleSize, handleSize, overlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.x = clamp(centerX - handleSize / 2, 0, Math.max(0, screenWidth - handleSize));
        params.y = clamp(centerY - handleSize / 2, 0, Math.max(0, screenHeight - handleSize));
        params.alpha = 0.60f;
        return params;
    }

    private void attachDrag(HandleView handle, WindowManager.LayoutParams params, boolean isStart) {
        handle.setOnTouchListener(new View.OnTouchListener() {
            private float downRawX;
            private float downRawY;
            private int initialX;
            private int initialY;

            @Override public boolean onTouch(View view, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        downRawX = event.getRawX();
                        downRawY = event.getRawY();
                        initialX = params.x;
                        initialY = params.y;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        params.x = clamp(initialX + Math.round(event.getRawX() - downRawX),
                                0, Math.max(0, screenWidth - handleSize));
                        params.y = clamp(initialY + Math.round(event.getRawY() - downRawY),
                                0, Math.max(0, screenHeight - handleSize));
                        try {
                            windowManager.updateViewLayout(handle, params);
                        } catch (IllegalArgumentException ignored) {
                            return false;
                        }
                        int centerX = params.x + handleSize / 2;
                        int centerY = params.y + handleSize / 2;
                        SharedPreferences.Editor editor = prefs.edit();
                        if (isStart) {
                            editor.putInt("line_start_x", centerX).putInt("line_start_y", centerY);
                        } else {
                            editor.putInt("line_end_x", centerX).putInt("line_end_y", centerY);
                        }
                        editor.apply();
                        refreshLine();
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        return true;
                    default:
                        return true;
                }
            }
        });
    }

    private void refreshLine() {
        if (lineView == null) return;
        int startX = clamp(prefs.getInt("line_start_x", screenWidth / 4), 0, screenWidth);
        int startY = clamp(prefs.getInt("line_start_y", screenHeight / 2), 0, screenHeight);
        int endX = clamp(prefs.getInt("line_end_x", (screenWidth * 3) / 4), 0, screenWidth);
        int endY = clamp(prefs.getInt("line_end_y", screenHeight / 2), 0, screenHeight);
        lineView.setLine(startX, startY, endX, endY,
                Math.max(1, prefs.getInt("lines_width", 5)),
                clamp(prefs.getInt("lines_transparency", 0), 0, 100));
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override public void onDestroy() {
        removeView(endHandle);
        removeView(startHandle);
        removeView(lineView);
        viewsAdded = false;
        if (prefs != null) prefs.edit().putBoolean("aim_line_overlay_running", false).apply();
        stopForeground(true);
        super.onDestroy();
    }

    private void removeView(View view) {
        if (view == null || windowManager == null) return;
        try {
            windowManager.removeView(view);
        } catch (IllegalArgumentException ignored) {
            // The system may already have detached an overlay during permission changes.
        }
    }

    @Override public IBinder onBind(Intent intent) {
        return null;
    }

    private static final class LineView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int x1;
        private int y1;
        private int x2;
        private int y2;
        private int width = 5;
        private int transparency;

        LineView(Context context) {
            super(context);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        void setLine(int x1, int y1, int x2, int y2, int width, int transparency) {
            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
            this.width = width;
            this.transparency = transparency;
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(width);
            paint.setColor(Color.rgb(72, 220, 255));
            paint.setAlpha(Math.round((100 - transparency) * 255f / 100f));
            canvas.drawLine(x1, y1, x2, y2, paint);
        }
    }

    private static final class HandleView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean start;

        HandleView(Context context, boolean start) {
            super(context);
            this.start = start;
            setContentDescription(start ? "Aim line start handle" : "Aim line end handle");
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float radius = Math.min(getWidth(), getHeight()) * 0.34f;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(start ? Color.rgb(72, 220, 255) : Color.rgb(255, 211, 78));
            canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, radius, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3f);
            paint.setColor(Color.WHITE);
            canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, radius, paint);
        }
    }
}
