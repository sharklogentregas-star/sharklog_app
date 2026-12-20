package com.sharklog.entregas;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

final class SharklogAlarmSupport {
    private static final String CHANNEL = "sharklog_chamados";

    private SharklogAlarmSupport() {}

    static void disparar(Context context, String title, String body, String mode, int volume, boolean vibrate) {
        NotificationManager manager = (NotificationManager)
            context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL, "Sharklog — chamados de hospital", NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Alertas urgentes de chamados recebidos pelo WhatsApp.");
            channel.setLockscreenVisibility(android.app.Notification.VISIBILITY_PUBLIC);
            channel.setBypassDnd(false);
            channel.setSound(null, null); // O áudio configurável é tocado pela tela de alarme.
            manager.createNotificationChannel(channel);
        }

        Intent alarm = new Intent(context, SharklogAlarmActivity.class);
        alarm.putExtra("title", title);
        alarm.putExtra("body", body);
        alarm.putExtra("mode", mode);
        alarm.putExtra("volume", Math.max(1, Math.min(100, volume)));
        alarm.putExtra("vibrate", vibrate);
        alarm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        int request = (int) (System.currentTimeMillis() & 0x7fffffff);
        PendingIntent fullScreen = PendingIntent.getActivity(context, request, alarm, flags);

        android.app.Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new android.app.Notification.Builder(context, CHANNEL)
            : new android.app.Notification.Builder(context);
        builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setCategory(android.app.Notification.CATEGORY_ALARM)
            .setPriority(android.app.Notification.PRIORITY_MAX)
            .setVisibility(android.app.Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreen)
            .setFullScreenIntent(fullScreen, true);
        manager.notify(request, builder.build());
    }
}
