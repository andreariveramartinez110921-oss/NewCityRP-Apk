package com.newcityrp.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import android.util.Log;

import java.util.UUID;

public class NotificationHelper {

    private static final String CHANNEL_ID = "greeting_channel";
    private static final String D_CHANNEL_ID = "newcityrp_downloads";
    private static final String D_CHANNEL_NAME = "Downloads";
    private static final String TAG = "NotificationHelper";
    private final Context context;
    private final NotificationManager notificationManager;

    public NotificationHelper(Context context) {
        this.context = context;
        this.notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        createNotificationChannel();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                NotificationChannel channel = new NotificationChannel(
                        CHANNEL_ID,
                        "Greetings",
                        NotificationManager.IMPORTANCE_HIGH
                );
                if (notificationManager != null) {
                    notificationManager.createNotificationChannel(channel);
                }
            } catch (Exception e) {
                Log.e(TAG, "Failed to create notification channel", e);
            }
        }
    }

    public void notify(String title, String description) {
        try {
            NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_ncrp_monocrome)  // Ensure you have a drawable resource for the icon
                    .setContentTitle(title)
                    .setContentText(description)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true);

            if (notificationManager != null) {
                notificationManager.notify(1, builder.build());
            } else {
                Log.e(TAG, "Notification Manager is null");
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to send notification", e);
        }
    }

    public static void ensureChannel(Context ctx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel ch = new NotificationChannel(D_CHANNEL_ID, D_CHANNEL_NAME, NotificationManager.IMPORTANCE_LOW);
            ch.setDescription("Game download progress");
            nm.createNotificationChannel(ch);
        }
    }

    public static Notification buildProgressNotification(Context ctx, String title, int progressPercent, boolean indeterminate, UUID workId) {
        ensureChannel(ctx);
        Intent cancelIntent = new Intent(ctx, CancelDownloadReceiver.class);
        cancelIntent.setAction("com.newcityrp.CANCEL_DOWNLOAD");
        cancelIntent.putExtra("work_id", workId.toString());

        PendingIntent cancelPI = PendingIntent.getBroadcast(
                ctx,
                workId.hashCode(),
                cancelIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        NotificationCompat.Builder b = new NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_ncrp_monocrome)
                .setContentTitle("NewCityRP: Updating")
                .setContentText(title)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setSilent(true)
                .setOngoing(true)
                .addAction(R.drawable.ic_close, "Cancel", cancelPI);

        if (!indeterminate) {
            b.setProgress(100, progressPercent, false);
        } else {
            b.setProgress(0,0,true);
        }

        return b.build();
    }
}
