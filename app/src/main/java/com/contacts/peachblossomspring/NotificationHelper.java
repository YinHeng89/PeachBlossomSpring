package com.contacts.peachblossomspring;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

/**
 * 前台服务通知工具类。
 *
 * 统一创建通知渠道与通知，CallService 与 FloatingWindowService 共用，
 * 避免两处重复代码导致渠道 ID 不一致。
 */
public final class NotificationHelper {

    public static final String CHANNEL_ID = "caller_id_foreground";
    public static final int NOTIFICATION_ID_CALL = 1001;
    public static final int NOTIFICATION_ID_FLOATING = 1002;

    private NotificationHelper() {
        // 工具类禁止实例化
    }

    /** 创建通知渠道（API 26+ 必须，低版本系统会自动忽略渠道逻辑） */
    public static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null || manager.getNotificationChannel(CHANNEL_ID) != null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW);
        channel.setDescription(context.getString(R.string.notification_channel_description));
        channel.setSound(null, null);
        channel.enableVibration(false);
        manager.createNotificationChannel(channel);
    }

    /** 构建前台服务通知，点击后回到主界面 */
    public static Notification buildNotification(Context context) {
        createChannel(context);

        Intent openAppIntent = new Intent(context, MainActivity.class);
        openAppIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        // API 31+ 必须显式声明 PendingIntent 可变性，否则启动崩溃
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent contentIntent = PendingIntent.getActivity(
                context, 0, openAppIntent, flags);

        return new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_phone_call)
                .setContentTitle(context.getString(R.string.foreground_service_title))
                .setContentText(context.getString(R.string.foreground_service_text))
                .setContentIntent(contentIntent)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .build();
    }
}
