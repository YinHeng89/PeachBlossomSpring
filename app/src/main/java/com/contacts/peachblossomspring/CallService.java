package com.contacts.peachblossomspring;

import android.Manifest;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.IBinder;
import android.telephony.TelephonyCallback;
import android.telephony.TelephonyManager;
import android.util.Log;

import androidx.annotation.Nullable;

/**
 * 来电监听服务（前台服务）。
 *
 * 状态变化使用 API 31+ 的 TelephonyCallback（替代已弃用的 PhoneStateListener）。
 * 需要注意的是 TelephonyCallback.CallStateListener 只回调状态、不回调号码，
 * 因此来电号码通过动态注册 PHONE_STATE 广播的 EXTRA_INCOMING_NUMBER 补充获取。
 */
public class CallService extends Service {
    private static final String TAG = "CallService";

    private TelephonyManager telephonyManager;
    private CallStateCallback callStateCallback;
    private BroadcastReceiver incomingNumberReceiver;
    private boolean receiverRegistered;
    private boolean inCall;
    private volatile String incomingNumber;

    @Override
    public void onCreate() {
        super.onCreate();

        // Android 8.0+ 后台服务限制：必须升级为前台服务并给出常驻通知
        startForeground(NotificationHelper.NOTIFICATION_ID_CALL,
                NotificationHelper.buildNotification(this));

        if (checkSelfPermission(Manifest.permission.READ_PHONE_STATE)
                != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "缺少 READ_PHONE_STATE 权限，跳过来电监听注册");
            return;
        }

        telephonyManager = getSystemService(TelephonyManager.class);
        if (telephonyManager == null) {
            Log.e(TAG, "无法获取 TelephonyManager");
            return;
        }

        callStateCallback = new CallStateCallback();
        telephonyManager.registerTelephonyCallback(getMainExecutor(), callStateCallback);

        // TelephonyCallback 没有号码参数，用系统广播补全来电号码
        incomingNumberReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (!TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals(intent.getAction())) {
                    return;
                }
                String state = intent.getStringExtra(TelephonyManager.EXTRA_STATE);
                if (!TelephonyManager.EXTRA_STATE_RINGING.equals(state)) {
                    return;
                }
                String number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER);
                if (number != null && !number.isEmpty()) {
                    incomingNumber = number;
                    showFloatingWindow(number);
                }
            }
        };
        IntentFilter filter = new IntentFilter(TelephonyManager.ACTION_PHONE_STATE_CHANGED);
        // minSdk 33：动态注册接收系统广播必须显式声明导出标记
        registerReceiver(incomingNumberReceiver, filter, Context.RECEIVER_EXPORTED);
        receiverRegistered = true;
        Log.d(TAG, "来电监听已注册");
    }

    private void handleCallState(int state) {
        switch (state) {
            case TelephonyManager.CALL_STATE_RINGING:
                inCall = true;
                String number = incomingNumber;
                if (number == null || number.isEmpty()) {
                    number = getString(R.string.unknown_number);
                }
                showFloatingWindow(number);
                break;
            case TelephonyManager.CALL_STATE_OFFHOOK:
                inCall = true;
                break;
            case TelephonyManager.CALL_STATE_IDLE:
                if (inCall) {
                    inCall = false;
                    hideFloatingWindow();
                }
                incomingNumber = null;
                break;
            default:
                break;
        }
    }

    private void showFloatingWindow(String phoneNumber) {
        Intent intent = new Intent(this, FloatingWindowService.class);
        intent.setAction(FloatingWindowService.ACTION_UPDATE_TEXT);
        intent.putExtra(FloatingWindowService.EXTRA_PHONE_NUMBER, phoneNumber);
        startService(intent);
    }

    private void hideFloatingWindow() {
        Intent intent = new Intent(this, FloatingWindowService.class);
        intent.setAction(FloatingWindowService.ACTION_HIDE_WINDOW);
        startService(intent);
    }

    /** 来电状态回调（API 31+） */
    private class CallStateCallback extends TelephonyCallback
            implements TelephonyCallback.CallStateListener {
        @Override
        public void onCallStateChanged(int state) {
            handleCallState(state);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (callStateCallback != null && telephonyManager != null) {
            telephonyManager.unregisterTelephonyCallback(callStateCallback);
            callStateCallback = null;
        }
        if (receiverRegistered && incomingNumberReceiver != null) {
            unregisterReceiver(incomingNumberReceiver);
            receiverRegistered = false;
            incomingNumberReceiver = null;
        }
        telephonyManager = null;
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
        Log.d(TAG, "来电监听已释放");
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
