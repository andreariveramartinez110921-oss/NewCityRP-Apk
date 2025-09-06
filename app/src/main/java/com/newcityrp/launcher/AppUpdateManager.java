package com.newcityrp.launcher;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.cardview.widget.CardView;
import androidx.core.content.FileProvider;

import com.google.android.material.button.MaterialButton;
import com.joom.paranoid.Obfuscate;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

@Obfuscate
public class AppUpdateManager {
    private static final String TAG = "AppUpdateManager";

    private final Activity activity;
    private final NotificationHelper notificationHelper;
    private final AlertManager alertManager;
    private final Handler mainHandler;

    private AlertDialog updateDialog;
    private DownloadTask downloadTask;

    // UI Components
    private TextView dialogTitle;
    private TextView dialogSubtitle;
    private TextView progressText;
    private TextView progressPercentage;
    private TextView downloadSpeed;
    private TextView downloadEta;
    private TextView statusMessage;
    private TextView updateSize;
    private TextView newVersion;
    private View progressFill;
    private View progressSection;
    private View updateInfoSection;
    private LinearLayout buttonContainer;
    private MaterialButton downloadButton;
    private MaterialButton cancelButton;
    private MaterialButton closeButton;
    private ImageView updateIcon;
    private CardView iconBackground;
    private View animatedRing;

    // Update info
    private String apkUrl;
    private String newVersionName;
    private long apkSize;
    private File downloadedApk;

    public AppUpdateManager(Activity activity) {
        this.activity = activity;
        this.notificationHelper = new NotificationHelper(activity);
        this.alertManager = new AlertManager(activity);
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void checkForUpdates(JSONObject versionData) {
        if(!PermissionHelper.arePermissionsGrantedEx(activity)) return;
        try {
            PackageManager pm = activity.getPackageManager();
            PackageInfo packageInfo = pm.getPackageInfo(activity.getPackageName(), 0);
            long currentVersionCode = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                    ? packageInfo.getLongVersionCode()
                    : packageInfo.versionCode;

            int latestVersionCode = versionData.getInt("clientVersionCode");
            this.newVersionName = versionData.optString("clientVersion", "Latest");
            this.apkUrl = versionData.getString("apkUrl");

            if (latestVersionCode > currentVersionCode) {
                showUpdateConfirmationDialog();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error checking for updates", e);
            alertManager.showAlert("Failed to check for updates", AlertManager.AlertType.ERROR);
        }
    }

    private void showUpdateConfirmationDialog() {
        new CustomDialog(activity)
                .setTitle("Update Available")
                .setMessage("A new version of NCRP Launcher is available. Would you like to download it now?")
                .setPositiveButton("Update Now", dialog -> showUpdateDialog())
                .setNegativeButton("Exit App", dialog -> activity.finish())
                .setCancelable(false)
                .show();
    }

    private void showUpdateDialog() {
        View dialogView = LayoutInflater.from(activity).inflate(R.layout.dialog_app_update, null);
        initializeViews(dialogView);
        setupInitialState();

        updateDialog = new AlertDialog.Builder(activity)
                .setView(dialogView)
                .setCancelable(false)
                .create();

        if (updateDialog.getWindow() != null) {
            updateDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        updateDialog.show();

        // Animate dialog entrance
        animateDialogEntrance(dialogView);
    }

    private void initializeViews(View dialogView) {
        dialogTitle = dialogView.findViewById(R.id.dialog_title);
        dialogSubtitle = dialogView.findViewById(R.id.dialog_subtitle);
        progressText = dialogView.findViewById(R.id.progress_text);
        progressPercentage = dialogView.findViewById(R.id.progress_percentage);
        downloadSpeed = dialogView.findViewById(R.id.download_speed);
        downloadEta = dialogView.findViewById(R.id.download_eta);
        statusMessage = dialogView.findViewById(R.id.status_message);
        updateSize = dialogView.findViewById(R.id.update_size);
        newVersion = dialogView.findViewById(R.id.new_version);
        progressFill = dialogView.findViewById(R.id.progress_fill);
        progressSection = dialogView.findViewById(R.id.progress_section);
        updateInfoSection = dialogView.findViewById(R.id.update_info_section);
        buttonContainer = dialogView.findViewById(R.id.button_container);
        downloadButton = dialogView.findViewById(R.id.download_button);
        cancelButton = dialogView.findViewById(R.id.cancel_button);
        closeButton = dialogView.findViewById(R.id.close_button);
        updateIcon = dialogView.findViewById(R.id.update_icon);
        iconBackground = dialogView.findViewById(R.id.update_icon_background);
        animatedRing = dialogView.findViewById(R.id.animated_ring);
    }

    private void setupInitialState() {
        newVersion.setText(newVersionName);

        // Setup button listeners
        downloadButton.setOnClickListener(v -> startDownload());
        cancelButton.setOnClickListener(v -> {
            activity.finish(); // Exit app if user cancels update
        });
        closeButton.setOnClickListener(v -> updateDialog.dismiss());

        // Get APK size (this would ideally be in the version JSON)
        getApkSizeAsync();
    }

    private void animateDialogEntrance(View dialogView) {
        dialogView.setScaleX(0.7f);
        dialogView.setScaleY(0.7f);
        dialogView.setAlpha(0f);

        dialogView.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(400)
                .setInterpolator(new OvershootInterpolator(0.5f))
                .start();

        // Animate icon pulse
        mainHandler.postDelayed(() -> {
            ObjectAnimator pulseX = ObjectAnimator.ofFloat(iconBackground, "scaleX", 1f, 1.1f, 1f);
            ObjectAnimator pulseY = ObjectAnimator.ofFloat(iconBackground, "scaleY", 1f, 1.1f, 1f);
            pulseX.setDuration(800);
            pulseY.setDuration(800);
            pulseX.start();
            pulseY.start();
        }, 200);
    }

    private void getApkSizeAsync() {
        new AsyncTask<Void, Void, Long>() {
            @Override
            protected Long doInBackground(Void... params) {
                try {
                    HttpURLConnection connection = (HttpURLConnection) new URL(apkUrl).openConnection();
                    connection.setRequestMethod("HEAD");
                    connection.connect();
                    return (long) connection.getContentLength();
                } catch (Exception e) {
                    return 0L;
                }
            }

            @Override
            protected void onPostExecute(Long size) {
                apkSize = size;
                if (size > 0) {
                    updateSize.setText(formatBytes(size));
                }
            }
        }.execute();
    }

    private void startDownload() {
        // Switch to download mode
        switchToDownloadMode();

        // Start the actual download
        downloadTask = new DownloadTask();
        downloadTask.execute(apkUrl);
    }

    private void switchToDownloadMode() {
        // Hide update info section
        updateInfoSection.animate()
                .alpha(0f)
                .translationY(-20f)
                .setDuration(300)
                .withEndAction(() -> updateInfoSection.setVisibility(View.GONE))
                .start();

        // Hide buttons
        buttonContainer.animate()
                .alpha(0f)
                .translationY(20f)
                .setDuration(300)
                .withEndAction(() -> buttonContainer.setVisibility(View.GONE))
                .start();

        // Show progress section with animation
        mainHandler.postDelayed(() -> {
            progressSection.setVisibility(View.VISIBLE);
            progressSection.setAlpha(0f);
            progressSection.setTranslationY(20f);
            progressSection.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(400)
                    .setInterpolator(new OvershootInterpolator(0.3f))
                    .start();

            // Start animated ring
            startAnimatedRing();
        }, 200);

        // Update title and icon
        dialogTitle.setText("Downloading Update");
        dialogSubtitle.setText("Please wait while we download the latest version");
        updateIcon.setImageResource(R.drawable.ic_download);
    }

    private void startAnimatedRing() {
        animatedRing.setVisibility(View.VISIBLE);
        ObjectAnimator ringRotation = ObjectAnimator.ofFloat(animatedRing, "rotation", 0f, 360f);
        ringRotation.setDuration(2000);
        ringRotation.setRepeatCount(ValueAnimator.INFINITE);
        ringRotation.setInterpolator(new LinearInterpolator());
        ringRotation.start();
    }

    private void updateDownloadProgress(int progress, long downloadedBytes, long totalBytes, long speed) {
        // Update progress bar with animation
        ViewGroup.LayoutParams params = progressFill.getLayoutParams();
        View progressContainer = (View) progressFill.getParent();
        int containerWidth = progressContainer.getWidth();
        int targetWidth = (int) ((progress / 100f) * containerWidth);

        ValueAnimator widthAnimator = ValueAnimator.ofInt(params.width, targetWidth);
        widthAnimator.addUpdateListener(animation -> {
            params.width = (int) animation.getAnimatedValue();
            progressFill.setLayoutParams(params);
        });
        widthAnimator.setDuration(200);
        widthAnimator.start();

        // Update text with animations
        animateTextChange(progressPercentage, progress + "%");
        animateTextChange(downloadSpeed, formatBytes(speed) + "/s");

        // Calculate ETA
        if (speed > 0) {
            long remainingBytes = totalBytes - downloadedBytes;
            long etaSeconds = remainingBytes / speed;
            String etaText = String.format("ETA: %02d:%02d", etaSeconds / 60, etaSeconds % 60);
            animateTextChange(downloadEta, etaText);
        }

        // Update notification
        notificationHelper.showAppUpdateDownloadProgress(progress, downloadedBytes, totalBytes);
    }

    private void onDownloadComplete(File apkFile) {
        downloadedApk = apkFile;

        // Stop animated ring
        animatedRing.clearAnimation();
        animatedRing.setVisibility(View.GONE);

        // Update UI for completion
        dialogTitle.setText("Download Complete");
        dialogSubtitle.setText("Ready to install the update");
        updateIcon.setImageResource(R.drawable.ic_install);
        iconBackground.setCardBackgroundColor(0xFF4CAF50);

        progressText.setText("Download completed successfully!");
        statusMessage.setText("Tap 'Install Now' to complete the update");

        // Show install button
        showInstallButton();

        // Update notification
        notificationHelper.showAppUpdateDownloadComplete();

        // Celebration animation
        celebrateCompletion();
    }

    private void showInstallButton() {
        buttonContainer.setVisibility(View.VISIBLE);
        buttonContainer.setAlpha(0f);

        // Reconfigure buttons
        cancelButton.setText("Later");
        downloadButton.setText("Install Now");
        downloadButton.setOnClickListener(v -> installApk());
        cancelButton.setOnClickListener(v -> updateDialog.dismiss());

        buttonContainer.animate()
                .alpha(1f)
                .setDuration(400)
                .setInterpolator(new OvershootInterpolator(0.3f))
                .start();
    }

    private void celebrateCompletion() {
        // Icon celebration animation
        ObjectAnimator celebrateX = ObjectAnimator.ofFloat(iconBackground, "scaleX", 1f, 1.3f, 1f);
        ObjectAnimator celebrateY = ObjectAnimator.ofFloat(iconBackground, "scaleY", 1f, 1.3f, 1f);
        celebrateX.setDuration(600);
        celebrateY.setDuration(600);
        celebrateX.setInterpolator(new OvershootInterpolator(0.6f));
        celebrateY.setInterpolator(new OvershootInterpolator(0.6f));
        celebrateX.start();
        celebrateY.start();
    }

    private void installApk() {
        if (downloadedApk == null || !downloadedApk.exists()) {
            alertManager.showAlert("APK file not found", AlertManager.AlertType.ERROR);
            return;
        }

        try {
            // Update UI for installation
            dialogTitle.setText("Installing Update");
            dialogSubtitle.setText("Please follow the installation prompts");
            statusMessage.setText("The system installer will guide you through the process");
            buttonContainer.setVisibility(View.GONE);

            // Create install intent
            Intent installIntent = new Intent(Intent.ACTION_VIEW);
            installIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            installIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            Uri apkUri = FileProvider.getUriForFile(
                    activity,
                    activity.getPackageName() + ".fileprovider",
                    downloadedApk
            );

            installIntent.setDataAndType(apkUri, "application/vnd.android.package-archive");

            // Show close button for after installation attempt
            showCloseButton();

            // Start installation
            activity.startActivity(installIntent);

            // Update notification
            notificationHelper.showAppInstallationStatus("Installation started", true);

        } catch (Exception e) {
            Log.e(TAG, "Error installing APK", e);
            alertManager.showAlert("Failed to install update: " + e.getMessage(), AlertManager.AlertType.ERROR);
            notificationHelper.showAppInstallationStatus("Installation failed: " + e.getMessage(), false);
        }
    }

    private void showCloseButton() {
        closeButton.setVisibility(View.VISIBLE);
        closeButton.setAlpha(0f);
        closeButton.animate()
                .alpha(1f)
                .setDuration(400)
                .start();
    }

    private void onDownloadError(String error) {
        // Update UI for error state
        dialogTitle.setText("Download Failed");
        dialogSubtitle.setText("Unable to download the update");
        statusMessage.setText("Error: " + error);
        updateIcon.setImageResource(R.drawable.ic_error);
        iconBackground.setCardBackgroundColor(0xFFFF5252);

        // Stop animations
        animatedRing.clearAnimation();
        animatedRing.setVisibility(View.GONE);

        // Show retry option
        showRetryButton();

        // Update notification
        notificationHelper.showAppUpdateDownloadFailed(error);
    }

    private void showRetryButton() {
        buttonContainer.setVisibility(View.VISIBLE);
        downloadButton.setText("Retry");
        cancelButton.setText("Exit");
        downloadButton.setOnClickListener(v -> {
            // Reset and retry
            setupInitialState();
            switchToDownloadMode();
            downloadTask = new DownloadTask();
            downloadTask.execute(apkUrl);
        });
    }

    private void animateTextChange(TextView textView, String newText) {
        textView.animate()
                .scaleX(0.9f)
                .scaleY(0.9f)
                .setDuration(100)
                .withEndAction(() -> {
                    textView.setText(newText);
                    textView.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(200)
                            .setInterpolator(new OvershootInterpolator(0.2f))
                            .start();
                })
                .start();
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        else if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        else return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
    }

    public void cleanup() {
        if (downloadTask != null && !downloadTask.isCancelled()) {
            downloadTask.cancel(true);
        }
        if (updateDialog != null && updateDialog.isShowing()) {
            updateDialog.dismiss();
        }
        notificationHelper.clearAppUpdateNotifications();
    }

    // Download task with progress tracking
    private class DownloadTask extends AsyncTask<String, ProgressInfo, File> {
        private String errorMessage;
        private long startTime;
        private long lastUpdateTime;
        private long lastDownloadedBytes;

        @Override
        protected void onPreExecute() {
            startTime = System.currentTimeMillis();
            lastUpdateTime = startTime;
        }

        @Override
        protected File doInBackground(String... urls) {
            String apkUrl = urls[0];
            File apkFile = new File(activity.getExternalFilesDir(null), "update.apk");

            try {
                URL url = new URL(apkUrl);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.connect();

                int fileLength = connection.getContentLength();

                InputStream input = connection.getInputStream();
                FileOutputStream output = new FileOutputStream(apkFile);

                byte[] buffer = new byte[4096];
                long total = 0;
                int count;

                while ((count = input.read(buffer)) != -1) {
                    if (isCancelled()) {
                        input.close();
                        output.close();
                        return null;
                    }

                    total += count;
                    output.write(buffer, 0, count);

                    // Calculate progress and speed
                    long currentTime = System.currentTimeMillis();
                    if (currentTime - lastUpdateTime > 500) { // Update every 500ms
                        long speed = calculateSpeed(total - lastDownloadedBytes, currentTime - lastUpdateTime);
                        int progress = (int) ((total * 100) / fileLength);

                        publishProgress(new ProgressInfo(progress, total, fileLength, speed));

                        lastUpdateTime = currentTime;
                        lastDownloadedBytes = total;
                    }
                }

                output.close();
                input.close();
                connection.disconnect();

                return apkFile;

            } catch (IOException e) {
                errorMessage = e.getMessage();
                return null;
            }
        }

        @Override
        protected void onProgressUpdate(ProgressInfo... progress) {
            ProgressInfo info = progress[0];
            updateDownloadProgress(info.percentage, info.downloaded, info.total, info.speed);
        }

        @Override
        protected void onPostExecute(File result) {
            if (result != null) {
                onDownloadComplete(result);
            } else {
                onDownloadError(errorMessage != null ? errorMessage : "Unknown error");
            }
        }

        private long calculateSpeed(long bytesDownloaded, long timeElapsed) {
            if (timeElapsed == 0) return 0;
            return (bytesDownloaded * 1000) / timeElapsed; // bytes per second
        }
    }

    // Helper class for progress info
    private static class ProgressInfo {
        final int percentage;
        final long downloaded;
        final long total;
        final long speed;

        ProgressInfo(int percentage, long downloaded, long total, long speed) {
            this.percentage = percentage;
            this.downloaded = downloaded;
            this.total = total;
            this.speed = speed;
        }
    }
}