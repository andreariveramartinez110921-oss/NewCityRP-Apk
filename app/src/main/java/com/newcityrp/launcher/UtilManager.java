package com.newcityrp.launcher;

import android.content.Context;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.PackageInfo;
import android.content.pm.Signature;

import com.joom.paranoid.Obfuscate;

import java.io.File;
import java.security.MessageDigest;

@Obfuscate
class UtilManager {

    private final Context context;
    private HttpClient httpClient;
    private final LogManager loger;
    private DownloadHelper downloadHelper;
    private AlertManager alertManager;

    private static final String KEY_NOTIFICATION_SHOWN = "notification_shown";
    private static final String PREFS_NAME = "AppPrefs";

    public UtilManager(Context context) {
        this.context = context;
        this.httpClient = new HttpClient(context);
        this.loger = new LogManager(context);
        this.downloadHelper = new DownloadHelper(context);
        this.alertManager = new AlertManager((Activity) context);
    }

    public void launchMainActivityFreshly(Context context) {
        loger.logDebug("launchMainActivityFreshly invoked in UtilManager");
        checkContextType(context);
        Intent intent = new Intent(context, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        context.startActivity(intent);
        if (context instanceof Activity && !((Activity) context).isFinishing() && !((Activity) context).isDestroyed() && !(context instanceof MainActivity)) {
            ((Activity) context).finish();
        }
    }

    public void checkContextType(Context context) {
        if (context instanceof android.app.Activity) {
            loger.logDebug("checkContextType: Context is an Activity.");
            // You can cast and get more specific info if needed
            android.app.Activity activity = (android.app.Activity) context;
            loger.logDebug("checkContextType: Activity name: " + activity.getClass().getSimpleName());
        } else if (context instanceof android.app.Service) {
            loger.logDebug("checkContextType: Context is a Service.");
            android.app.Service service = (android.app.Service) context;
            loger.logDebug("checkContextType: Service name: " + service.getClass().getSimpleName());
        } else if (context instanceof android.app.Application) {
            loger.logDebug("checkContextType: Context is the Application context.");
        } else {
            loger.logDebug("checkContextType: Context is another type, possibly a ContextWrapper or unknown.");
        }
    }

    public String getAppVersion() {
        try {
            PackageInfo packageInfo = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            return packageInfo.versionName; // Fetch the version name
        } catch (PackageManager.NameNotFoundException e) {
            loger.logError("Error fetching app version: " + e.getMessage());
            return "Unknown"; // Return a default value in case of an error
        }
    }

    public void sendGreetingNotification() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        boolean notificationShown = prefs.getBoolean(KEY_NOTIFICATION_SHOWN, false);

        if (!notificationShown) {
            NotificationHelper notificationHelper = new NotificationHelper(context);
            notificationHelper.notify("Welcome to NewCityRP!", "Proceed to check for app updates and game file verification.");

            // Update shared preferences
            SharedPreferences.Editor editor = prefs.edit();
            editor.putBoolean(KEY_NOTIFICATION_SHOWN, true);
            editor.apply();
        }
    }

    public boolean isGameFilesDownloaded(Context context) {
        SharedPreferences apppref = context.getSharedPreferences("AppSettings", Context.MODE_PRIVATE);
        String gameType = apppref.getString("gameType", "");

        // Check if gameType is set and not empty
        if (!gameType.isEmpty()) {
            return true;
        }

        // If gameType is empty, check if the game files directory exists and has files
        File gameFilesCheck = new File(context.getExternalFilesDir(null), "texdb/gta3.img");
        return gameFilesCheck.exists();
    }

    /**
     * Compute SHA-256 of first signing certificate and compare to expected hex string.
     */
    public static boolean verifySigningCertificate(Context context, String expectedSha256Hex) {
        try {
            PackageInfo packageInfo = context.getPackageManager().getPackageInfo(
                    context.getPackageName(),
                    PackageManager.GET_SIGNING_CERTIFICATES
            );

            if (packageInfo == null) return false;

            Signature[] signatures;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                // Android P+ supports signingInfo
                signatures = packageInfo.signingInfo.getApkContentsSigners();
            } else {
                signatures = packageInfo.signatures;
            }

            if (signatures == null || signatures.length == 0) return false;

            byte[] certBytes = signatures[0].toByteArray();
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] sha = digest.digest(certBytes);
            StringBuilder hex = new StringBuilder();
            for (byte b : sha) {
                hex.append(String.format("%02x", b & 0xff));
            }
            String actualHex = hex.toString();
            // Compare in constant-time? simple equals is fine for fingerprint.
            return expectedSha256Hex.equalsIgnoreCase(actualHex);
        } catch (Exception e) {
            // Log, but do not show stack in production
            return false;
        }
    }

}