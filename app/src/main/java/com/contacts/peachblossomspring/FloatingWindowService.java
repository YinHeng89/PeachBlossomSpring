package com.contacts.peachblossomspring;

import android.annotation.SuppressLint;
import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import android.window.WindowMetrics;

import androidx.annotation.Nullable;

import com.contacts.peachblossomspring.ui.contacts.DBHelper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 来电悬浮窗服务（前台服务）。
 *
 * 联系人查询放到后台线程，避免来电瞬间在主线程做数据库 I/O；
 * 视图添加/移除严格成对，防止 WindowManager 泄漏。
 */
public class FloatingWindowService extends Service {
    private static final String TAG = "FloatingWindowService";

    public static final String ACTION_UPDATE_TEXT =
            "com.contacts.peachblossomspring.ACTION_UPDATE_TEXT";
    public static final String EXTRA_PHONE_NUMBER =
            "com.contacts.peachblossomspring.EXTRA_PHONE_NUMBER";
    public static final String ACTION_HIDE_WINDOW =
            "com.contacts.peachblossomspring.ACTION_HIDE_WINDOW";

    private final ExecutorService queryExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private WindowManager windowManager;
    private View floatingWindow;
    private TextView textViewFloating;
    private DBHelper dbHelper;
    private boolean viewAdded;
    private volatile boolean destroyed;

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @SuppressLint("InflateParams")
    @Override
    public void onCreate() {
        super.onCreate();
        startForeground(NotificationHelper.NOTIFICATION_ID_FLOATING,
                NotificationHelper.buildNotification(this));

        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        dbHelper = new DBHelper(this);
        if (windowManager == null) {
            Log.e(TAG, "无法获取 WindowManager");
            return;
        }

        LayoutInflater inflater = (LayoutInflater) getSystemService(LAYOUT_INFLATER_SERVICE);
        if (inflater == null) {
            Log.e(TAG, "无法获取 LayoutInflater");
            return;
        }
        floatingWindow = inflater.inflate(R.layout.floating_window, null);
        textViewFloating = floatingWindow.findViewById(R.id.textViewFloating);

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.CENTER | Gravity.TOP;

        // 替代已弃用的 Display.getHeight()（API 30+ WindowMetrics）
        WindowMetrics metrics = windowManager.getCurrentWindowMetrics();
        Rect bounds = metrics.getBounds();
        params.y = (int) (bounds.height() / 4.5f);
        params.x = 0;

        try {
            windowManager.addView(floatingWindow, params);
            viewAdded = true;
            floatingWindow.setVisibility(View.GONE);
        } catch (Exception e) {
            // 悬浮窗权限被撤销 / 系统策略拒绝时，不能让服务崩溃
            Log.e(TAG, "添加悬浮窗失败，请检查 SYSTEM_ALERT_WINDOW 权限", e);
            viewAdded = false;
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            String action = intent.getAction();
            if (ACTION_UPDATE_TEXT.equals(action)) {
                String phoneNumber = intent.getStringExtra(EXTRA_PHONE_NUMBER);
                if (phoneNumber == null || phoneNumber.isEmpty()) {
                    phoneNumber = getString(R.string.unknown_number);
                }
                updateFloatingWindowText(phoneNumber);
                if (viewAdded && floatingWindow != null) {
                    floatingWindow.setVisibility(View.VISIBLE);
                }
            } else if (ACTION_HIDE_WINDOW.equals(action)) {
                hideFloatingWindow();
            } else {
                hideFloatingWindow();
            }
        }
        return START_STICKY;
    }

    /** 后台查询联系人姓名，主线程更新视图 */
    public void updateFloatingWindowText(String phoneNumber) {
        queryExecutor.execute(() -> {
            String name = null;
            try {
                if (dbHelper != null) {
                    name = dbHelper.getContactNameByPhone(phoneNumber);
                }
            } catch (Exception e) {
                Log.e(TAG, "查询联系人姓名失败", e);
            }
            final String display = (name != null && !name.isEmpty()) ? name : phoneNumber;
            mainHandler.post(() -> {
                if (destroyed || textViewFloating == null) {
                    return;
                }
                if (!display.equals(textViewFloating.getText().toString())) {
                    textViewFloating.setText(display);
                }
            });
        });
    }

    public void hideFloatingWindow() {
        if (viewAdded && floatingWindow != null) {
            floatingWindow.setVisibility(View.GONE);
        }
        stopSelf();
    }

    @Override
    public void onDestroy() {
        destroyed = true;
        if (viewAdded && floatingWindow != null && windowManager != null) {
            try {
                windowManager.removeView(floatingWindow);
            } catch (IllegalArgumentException e) {
                Log.w(TAG, "悬浮窗已被移除，忽略重复移除", e);
            }
            viewAdded = false;
        }
        floatingWindow = null;
        textViewFloating = null;
        queryExecutor.shutdownNow();
        if (dbHelper != null) {
            dbHelper.close();
            dbHelper = null;
        }
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
        Log.d(TAG, "悬浮窗已释放");
    }
}
