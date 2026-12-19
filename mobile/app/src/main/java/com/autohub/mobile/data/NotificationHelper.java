package com.autohub.mobile.data;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.autohub.mobile.R;
import com.autohub.mobile.ui.main.MainActivity;

/**
 * Manages Android NotificationChannels and dispatches native system-tray notifications.
 */
public class NotificationHelper {
    public static final String CHANNEL_SOS = "autohub_sos";
    public static final String CHANNEL_GENERAL = "autohub_general";
    public static final String EXTRA_OPEN_NOTIFICATIONS = "extra_open_notifications";
    public static final String EXTRA_TARGET_TAB = "extra_target_tab";

    public static void ensureChannels(Context context) {
        if (context == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm == null) return;

        if (nm.getNotificationChannel(CHANNEL_SOS) == null) {
            NotificationChannel sosChannel = new NotificationChannel(
                    CHANNEL_SOS,
                    "Emergencias SOS",
                    NotificationManager.IMPORTANCE_HIGH
            );
            sosChannel.setDescription("Alertas prioritarias de solicitudes de auxilio vial y seguimiento en curso.");
            sosChannel.enableVibration(true);
            sosChannel.enableLights(true);
            nm.createNotificationChannel(sosChannel);
        }

        if (nm.getNotificationChannel(CHANNEL_GENERAL) == null) {
            NotificationChannel generalChannel = new NotificationChannel(
                    CHANNEL_GENERAL,
                    "Recordatorios y Novedades",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            generalChannel.setDescription("Recordatorios de mantenimiento vehicular, órdenes de trabajo y gestión.");
            nm.createNotificationChannel(generalChannel);
        }
    }

    public static boolean areSystemNotificationsEnabled(Context context) {
        if (context == null) return false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    public static void showSystemNotification(
            Context context,
            int notificationId,
            String title,
            String message,
            boolean highPriority,
            String targetTab
    ) {
        if (context == null || !areSystemNotificationsEnabled(context)) return;
        ensureChannels(context);

        Intent intent = new Intent(context, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra(EXTRA_OPEN_NOTIFICATIONS, true);
        if (targetTab != null && !targetTab.isEmpty()) {
            intent.putExtra(EXTRA_TARGET_TAB, targetTab);
        }

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String channelId = highPriority ? CHANNEL_SOS : CHANNEL_GENERAL;
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(highPriority ? R.drawable.ic_sos : R.drawable.ic_bell)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setPriority(highPriority ? NotificationCompat.PRIORITY_HIGH : NotificationCompat.PRIORITY_DEFAULT)
                .setColor(ContextCompat.getColor(context, highPriority ? R.color.sos_red : R.color.brand_blue));

        try {
            Bitmap large = BitmapFactory.decodeResource(context.getResources(), R.drawable.ic_autohub_mark);
            if (large != null) {
                builder.setLargeIcon(large);
            }
        } catch (Exception ignored) {}

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build());
        } catch (SecurityException ignored) {}
    }
}
