package net.ikomt.network;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

final class AttendanceAlerts {
    private static final String CHANNEL = "attendance";
    private static final int NOTIFICATION = 1;

    static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL, "Yoklama bildirimleri", NotificationManager.IMPORTANCE_HIGH);
            channel.setShowBadge(true);
            context.getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    static void observe(Context context, int count) {
        SharedPreferences state = context.getSharedPreferences("attendance_alerts", Context.MODE_PRIVATE);
        if (state.getInt("last_count", 0) == count) return;
        state.edit().putInt("last_count", count).apply();
        if (count == 0) {
            context.getSystemService(NotificationManager.class).cancel(NOTIFICATION);
        }
    }

    static void update(Context context, int count) {
        SharedPreferences state = context.getSharedPreferences("attendance_alerts", Context.MODE_PRIVATE);
        int previous = state.getInt("last_count", 0);
        if (count > previous && !post(context, NOTIFICATION, "IKOMT Yoklama",
                count + " gün için katılım beyanı bekleniyor", count)) return;
        observe(context, count);
    }

    static boolean post(Context context, int id, String title, String body, int count) {
        return post(context, id, title, body, count, 0);
    }

    static boolean post(Context context, int id, String title, String body, int count, int thread) {
        return post(context, id, title, body, count, thread, null);
    }

    static boolean post(Context context, int id, String title, String body, int count, int thread, String quote) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= 33
                && context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) return false;
        if (Build.VERSION.SDK_INT >= 24 && !manager.areNotificationsEnabled()) return false;
        if (Build.VERSION.SDK_INT >= 26) {
            createChannel(context);
            if (manager.getNotificationChannel(CHANNEL).getImportance()
                    == NotificationManager.IMPORTANCE_NONE) return false;
        }
        Intent open = new Intent(context, MainActivity.class)
            .setAction(MainActivity.OPEN_ATTENDANCE)
            .putExtra(MainActivity.THREAD_ID, thread)
            .putExtra(MainActivity.QUOTE_ID, quote)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pending = PendingIntent.getActivity(context, id, open,
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(context, CHANNEL)
            : new Notification.Builder(context).setDefaults(Notification.DEFAULT_SOUND)
                .setPriority(Notification.PRIORITY_HIGH);
        if (quote != null) builder.setStyle(new Notification.BigTextStyle().bigText(body));
        manager.notify(quote, id, builder
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setNumber(count)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build());
        return true;
    }
}
