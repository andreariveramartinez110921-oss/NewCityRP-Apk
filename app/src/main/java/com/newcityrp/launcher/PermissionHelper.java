package com.newcityrp.launcher;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;
import androidx.core.app.NotificationManagerCompat;
import androidx.activity.result.ActivityResultLauncher;
import androidx.core.content.ContextCompat;
import androidx.core.app.ActivityCompat;
import java.util.Map;

public class PermissionHelper {

    private final Context context;
    private final ActivityResultLauncher<String[]> permissionLauncher;
    private final AlertManager alertManager;
    private final PermissionCallback callback;

    private boolean isMicrophonePermissionGranted = false;
    private boolean isNotificationPermissionGranted = false;
    public boolean permissionDialogShown = false;
    public interface PermissionCallback {
        void onPermissionsGranted();
        void onPermissionsDenied();
    }

    public PermissionHelper(Context context, ActivityResultLauncher<String[]> permissionLauncher, PermissionCallback callback) {
        this.context = context;
        this.permissionLauncher = permissionLauncher;
        this.alertManager = new AlertManager((Activity) context);
        this.callback = callback;
    }

    public void restartApp(Activity activity) {
        Toast.makeText(activity, "Restarting", Toast.LENGTH_LONG).show();
    if (activity != null) {
        Intent intent = activity.getPackageManager().getLaunchIntentForPackage(activity.getPackageName());
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
            activity.finishAffinity(); // Closes all activities
        }
    }
}

    public void checkAndRequestPermissions() {
        isMicrophonePermissionGranted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;

        isNotificationPermissionGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;

        if (!isMicrophonePermissionGranted || !isNotificationPermissionGranted) {
            if (!permissionDialogShown) {
                showPermissionsDialog();
            }
        } else{
            callback.onPermissionsGranted();
        }
    }

    private void showPermissionsDialog() {
        permissionDialogShown = true;
        new CustomDialog((Activity) context)
            .setTitle("Permissions Required")
            .setMessage("This app needs access to your microphone and notifications to work properly.")
            .setCancelable(false)
            .setOnDismissListener(dialog -> {
                permissionDialogShown = false;
            }) 
            .setPositiveButton("Grant", v -> {
                requestPermissions();
            })
            .setNegativeButton("Deny", v -> {
                alertManager.showAlert("Request cancelled. Exiting App", AlertManager.AlertType.ERROR);
                callback.onPermissionsDenied();
            })
            .show();
    }

    private void requestPermissions() {
        permissionLauncher.launch(new String[]{
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.POST_NOTIFICATIONS
        });
    }

    public void handlePermissionsResult(Map<String, Boolean> permissions) {
        isMicrophonePermissionGranted = permissions.getOrDefault(Manifest.permission.RECORD_AUDIO, false);
        isNotificationPermissionGranted = permissions.getOrDefault(Manifest.permission.POST_NOTIFICATIONS, false);

        if (isMicrophonePermissionGranted && isNotificationPermissionGranted) {
            alertManager.showAlert("All permissions granted!", AlertManager.AlertType.INFO);
            callback.onPermissionsGranted();
        } else {
            handlePermissionDenial();
        }
    }

    private void handlePermissionDenial() {
        boolean showRationaleMicrophone = ((Activity) context).shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO);
        boolean showRationaleNotification = ((Activity) context).shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS);

        if (!showRationaleMicrophone || !showRationaleNotification) {
            showSettingsDialog();
        } else {
            alertManager.showAlert("Permissions Denied. App may not function correctly.", AlertManager.AlertType.ERROR);
            callback.onPermissionsDenied();
        }
    }

    private void showSettingsDialog() {
        new CustomDialog((Activity) context)
                .setTitle("Permissions Required")
                .setMessage("You have denied some permissions permanently. Please go to settings to enable them.")
                .setCancelable(false)
                .setOnDismissListener(dialog -> {
                    permissionDialogShown = false;
                })
                .setPositiveButton("Go to Settings", v -> {
                    Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.getPackageName(), null));
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(intent);
                })
                .setNegativeButton("Cancel", v -> {
                    alertManager.showAlert("Permissions Denied. Exiting app.", AlertManager.AlertType.ERROR);
                    callback.onPermissionsDenied();
                })
                .show();
    }
    
    public boolean arePermissionsGranted() {
        // Check for voice recording permission
        boolean voiceGranted = ActivityCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;

        // Check for notification permission (required on Android 13+)
        boolean notificationGranted = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationGranted = NotificationManagerCompat.from(context).areNotificationsEnabled();
        }

        return voiceGranted && notificationGranted;
    }

    public static boolean arePermissionsGrantedEx(Context context) {
        // Check for voice recording permission
        boolean voiceGranted = ActivityCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;

        // Check for notification permission (required on Android 13+)
        boolean notificationGranted = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationGranted = NotificationManagerCompat.from(context).areNotificationsEnabled();
        }

        return voiceGranted && notificationGranted;
    }
    
    public boolean areVoiceAndNotifyGranted() {
        // Check for voice recording permission
        boolean voiceGranted = ActivityCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;

        // Check for notification permission (required on Android 13+)
        boolean notificationGranted = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationGranted = NotificationManagerCompat.from(context).areNotificationsEnabled();
        }

        return voiceGranted && notificationGranted;
    }
}
