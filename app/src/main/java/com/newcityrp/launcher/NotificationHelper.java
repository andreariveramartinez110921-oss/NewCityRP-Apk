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

import com.joom.paranoid.Obfuscate;

import java.util.UUID;

@Obfuscate
public class NotificationHelper {

    private static final String CHANNEL_ID = "greeting_channel";
    private static final String D_CHANNEL_ID = "newcityrp_downloads";
    private static final String UPDATE_CHANNEL_ID = "app_updates";
    private static final String D_CHANNEL_NAME = "Downloads";
    private static final String UPDATE_CHANNEL_NAME = "App Updates";
    private static final String TAG = "NotificationHelper";
    private final Context context;
    private final NotificationManager notificationManager;
    
    // Notification IDs
    private static final int APP_UPDATE_NOTIFICATION_ID = 1001;
    private static final int APP_INSTALL_NOTIFICATION_ID = 1002;

    public NotificationHelper(Context context) {
        this.context = context;
        this.notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        createNotificationChannels();
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                // Existing greeting channel
                NotificationChannel channel = new NotificationChannel(
                        CHANNEL_ID,
                        "Greetings",
                        NotificationManager.IMPORTANCE_HIGH
                );
                
                // Downloads channel
                NotificationChannel downloadChannel = new NotificationChannel(
                        D_CHANNEL_ID,
                        D_CHANNEL_NAME,
                        NotificationManager.IMPORTANCE_LOW
                );
                downloadChannel.setDescription("Game download progress");
                
                // App updates channel
                NotificationChannel updateChannel = new NotificationChannel(
                        UPDATE_CHANNEL_ID,
                        UPDATE_CHANNEL_NAME,
                        NotificationManager.IMPORTANCE_LOW
                );
                updateChannel.setDescription("App update notifications");
                updateChannel.enableVibration(true);
                updateChannel.setLightColor(0xFFFF6B6B);
                
                if (notificationManager != null) {
                    notificationManager.createNotificationChannel(channel);
                    notificationManager.createNotificationChannel(downloadChannel);
                    notificationManager.createNotificationChannel(updateChannel);
                }
            } catch (Exception e) {
                Log.e(TAG, "Failed to create notification channels", e);
            }
        }
    }

    public void notify(String title, String description) {
        try {
            NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_ncrp_monocrome)
                    .setContentTitle(title)
                    .setContentText(description)
                    .setPriority(NotificationCompat.PRIORITY_LOW)
                    .setAutoCancel(true);

            if (notificationManager != null) {
                notificationManager.notify(1, builder.build());
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to send notification", e);
        }
    }

    // App Update Download Progress Notification
    public void showAppUpdateDownloadProgress(int progressPercent, long downloadedBytes, long totalBytes) {
        try {
            String contentText = String.format("Downloading update... %d%% (%s / %s)", 
                progressPercent, 
                formatBytes(downloadedBytes), 
                formatBytes(totalBytes));

            NotificationCompat.Builder builder = new NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_ncrp_monocrome)
                    .setContentTitle("NCRP Launcher Update")
                    .setContentText(contentText)
                    .setProgress(100, progressPercent, false)
                    .setOngoing(true)
                    .setSilent(true)
                    .setPriority(NotificationCompat.PRIORITY_LOW)
                    .setColor(0xFFFF6B6B);

            if (notificationManager != null) {
                notificationManager.notify(APP_UPDATE_NOTIFICATION_ID, builder.build());
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to show update download progress", e);
        }
    }

    // App Update Download Complete Notification
    public void showAppUpdateDownloadComplete() {
        try {
            // Create install intent
            Intent installIntent = new Intent(context, MainActivity.class);
            installIntent.setAction("INSTALL_UPDATE");
            PendingIntent installPendingIntent = PendingIntent.getActivity(
                    context, 
                    0, 
                    installIntent, 
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            NotificationCompat.Builder builder = new NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_ncrp_monocrome)
                    .setContentTitle("NCRP Launcher Update Ready")
                    .setContentText("Tap to install the latest version")
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_LOW)
                    .setContentIntent(installPendingIntent)
                    .addAction(R.drawable.ic_download, "Install Now", installPendingIntent)
                    .setColor(0xFF4CAF50)
                    .setDefaults(NotificationCompat.DEFAULT_ALL);

            if (notificationManager != null) {
                notificationManager.notify(APP_UPDATE_NOTIFICATION_ID, builder.build());
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to show update complete notification", e);
        }
    }

    // App Update Download Failed Notification
    public void showAppUpdateDownloadFailed(String errorMessage) {
        try {
            NotificationCompat.Builder builder = new NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_ncrp_monocrome)
                    .setContentTitle("NCRP Launcher Update Failed")
                    .setContentText("Failed to download update: " + errorMessage)
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_LOW)
                    .setColor(0xFFFF5252)
                    .setDefaults(NotificationCompat.DEFAULT_ALL);

            if (notificationManager != null) {
                notificationManager.notify(APP_UPDATE_NOTIFICATION_ID, builder.build());
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to show update failed notification", e);
        }
    }

    // App Installation Status Notification
    public void showAppInstallationStatus(String status, boolean isSuccess) {
        try {
            String title = isSuccess ? "NCRP Launcher Updated Successfully" : "Installation Failed";
            int color = isSuccess ? 0xFF4CAF50 : 0xFFFF5252;
            
            NotificationCompat.Builder builder = new NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_ncrp_monocrome)
                    .setContentTitle(title)
                    .setContentText(status)
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_LOW)
                    .setColor(color);

            if (isSuccess) {
                builder.setDefaults(NotificationCompat.DEFAULT_ALL);
            }

            if (notificationManager != null) {
                notificationManager.notify(APP_INSTALL_NOTIFICATION_ID, builder.build());
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to show installation status notification", e);
        }
    }

    // Clear app update notifications
    public void clearAppUpdateNotifications() {
        if (notificationManager != null) {
            notificationManager.cancel(APP_UPDATE_NOTIFICATION_ID);
            notificationManager.cancel(APP_INSTALL_NOTIFICATION_ID);
        }
    }

    // Utility method to format bytes
    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        else if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        else return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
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
        Log.d("NotificationHelper", "buildProgressNotification called: "+title);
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

        Intent onClickIntent = new Intent(ctx, GameFileUpdateActivity.class);
        onClickIntent.putExtra("from_notification_click", true);

        PendingIntent onClickPI = PendingIntent.getActivity(
                ctx,
                workId.hashCode(),
                onClickIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder b = new NotificationCompat.Builder(ctx, D_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_ncrp_monocrome)
                .setContentTitle("NewCityRP: Updating")
                .setContentText(title)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setSilent(true)
                .setOngoing(true)
                .setContentIntent(onClickPI)
                .addAction(R.drawable.ic_close, "Cancel", cancelPI);

        if (!indeterminate) {
            b.setProgress(100, progressPercent, false);
        } else {
            b.setProgress(0,0,true);
        }

        return b.build();
    }
}
