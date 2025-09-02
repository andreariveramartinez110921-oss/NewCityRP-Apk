package com.newcityrp.launcher;

import android.app.Notification;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Data;
import androidx.work.ForegroundInfo;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Worker that downloads missing files and reports progress to WorkManager Progress + notification.
 * Inputs: none (it reads URLs from SharedPreferences same as your DownloadHelper).
 * Progress keys (Data):
 *  - overall_percent (int)
 *  - file_percent (int)
 *  - file_name (String)
 *  - downloaded_size (String)
 *  - speed (String)
 *  - eta (String)
 */
public class DownloadWorker extends Worker {
    public static final String PROGRESS_OVERALL = "overall_percent";
    public static final String PROGRESS_FILE = "file_percent";
    public static final String PROGRESS_FILE_NAME = "file_name";
    public static final String PROGRESS_DOWNLOADED = "downloaded_size";
    public static final String PROGRESS_TOTAL_SIZE = "total_file_size";
    public static final String PROGRESS_SPEED = "speed";
    public static final String PROGRESS_ETA = "eta";

    private final Context ctx;
    private final LogManager logManager;
    private final DownloadHelper downloadHelper;

    public DownloadWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
        this.ctx = context;
        this.logManager = new LogManager(context);
        this.downloadHelper = new DownloadHelper(context);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            // check if download was canceled by user
            SharedPreferences sharedPrefs = ctx.getSharedPreferences("AppSettings", Context.MODE_PRIVATE);
            boolean isCanceled = sharedPrefs.getBoolean("download_canceled_by_user", false);
            if (isCanceled) {
                logManager.logWarn("DownloadWorker: The user already canceled the work. Aborting...");
                return Result.failure();
            }

            // Create initial foreground notification & start as foreground
            Notification notif = NotificationHelper.buildProgressNotification(ctx, "Preparing download...", 0, true, getId());
            ForegroundInfo fi = createForegroundInfo(notif, 0);
            setForegroundAsync(fi);

            // 1) fetch missing files (synchronously via latch)
            AtomicReference<List<DownloadHelper.FileData>> refFiles = new AtomicReference<>();
            CountDownLatch latch = new CountDownLatch(1);
            downloadHelper.getMissingFilesAndSizes(missingFiles -> {
                refFiles.set(missingFiles);
                latch.countDown();
            });
            final long WAIT_SECONDS = 30; // adjust as needed
            boolean got = false;
            try {
                got = latch.await(WAIT_SECONDS, java.util.concurrent.TimeUnit.SECONDS);
            } catch (InterruptedException ie) {
                logManager.logError("Interrupted while waiting for missing files: " + ie.getMessage());
            }

            if (!got) {
                // timed out waiting for getMissingFilesAndSizes -> fail gracefully
                logManager.logError("Timeout waiting for missing files metadata");
                // update notification/progress to indicate error before failing
                Data failData = new Data.Builder().putInt(PROGRESS_OVERALL, 0).putString(PROGRESS_FILE_NAME, "Timeout fetching file list").build();
                setProgressAsync(failData);
                return Result.failure();
            }

            List<DownloadHelper.FileData> files = refFiles.get();
            if (files == null || files.isEmpty()) {
                logManager.logDebug("DownloadWorker: nothing to download");
                // update progress to 100 and finish
                Data finishData = new Data.Builder().putInt(PROGRESS_OVERALL, 100).build();
                setProgressAsync(finishData);
                return Result.success();
            }

            long totalBytes = downloadHelper.getTotalSize(files);
            long downloadedTotal = 0L;

            // iterate files
            for (DownloadHelper.FileData file : files) {
                if (isStopped()) {
                    logManager.logWarn("DownloadWorker stopped");
                    return Result.failure();
                }

                String fileName = file.getName();
                long fileSize = file.getSize();
                File localFile = new File(ctx.getExternalFilesDir(null), file.getPath());
                File parent = localFile.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();

                HttpURLConnection connection = null;
                InputStream in = null;
                FileOutputStream out = null;
                long fileDownloadedBytes = 0L;
                long startTime = System.currentTimeMillis();

                try {
                    URL u = new URL(file.getUrl());
                    connection = (HttpURLConnection) u.openConnection();
                    connection.setRequestMethod("GET");
                    connection.connect();

                    if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                        String err = "Server returned " + connection.getResponseCode();
                        logManager.logError("DownloadWorker: " + err);
                        return Result.failure();
                    }

                    in = connection.getInputStream();
                    out = new FileOutputStream(localFile);

                    byte[] buffer = new byte[16 * 1024];
                    int read;
                    int lastReportedFilePercent = -1;
                    int lastReportedPercent = -1;
                    while ((read = in.read(buffer)) != -1) {
                        if (isStopped()) {
                            // cleanup and exit
                            try { in.close(); } catch (Exception ignored) {}
                            try { out.close(); } catch (Exception ignored) {}
                            return Result.failure();
                        }

                        out.write(buffer, 0, read);
                        fileDownloadedBytes += read;
                        downloadedTotal += read;

                        int overallPercent = (int) ((downloadedTotal * 100L) / totalBytes);
                        int filePercent = fileSize > 0 ? (int) ((fileDownloadedBytes * 100L) / fileSize) : 0;

                        if (filePercent != lastReportedFilePercent) {
                            lastReportedFilePercent = filePercent;

                            long elapsed = Math.max(1, System.currentTimeMillis() - startTime); // ms
                            double kbps = (fileDownloadedBytes / 1024.0) / (elapsed / 1000.0);
                            String speedStr = kbps >= 1024 ? String.format("%.2f MB/s", kbps / 1024.0) : String.format("%.2f KB/s", kbps);
                            long remainingBytes = totalBytes - downloadedTotal;
                            String downloadedStr = formatSize(downloadedTotal);
                            long estSec = (long) (remainingBytes / (kbps * 1024.0));
                            String etaStr = formatTime(estSec);
                            String totalSizeStr = formatSize(totalBytes);

                            Data progress = new Data.Builder()
                                    .putInt(PROGRESS_OVERALL, overallPercent)
                                    .putInt(PROGRESS_FILE, filePercent)
                                    .putString(PROGRESS_FILE_NAME, fileName)
                                    .putString(PROGRESS_DOWNLOADED, downloadedStr)
                                    .putString(PROGRESS_TOTAL_SIZE, totalSizeStr)
                                    .putString(PROGRESS_SPEED, speedStr)
                                    .putString(PROGRESS_ETA, etaStr)
                                    .build();

                            setProgressAsync(progress);
                        }

                        if(overallPercent != lastReportedPercent) {
                            lastReportedPercent = overallPercent;
                            // Update the foreground notification so user sees progress in notification area
                            Notification updated = NotificationHelper.buildProgressNotification(ctx,
                                    String.format("Downloading... %d%%", overallPercent), overallPercent, false, getId());
                            // update foreground with new notification
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                setForegroundAsync(createForegroundInfo(updated, overallPercent));
                            }
                        }
                    }
                    out.flush();
                } catch (Exception ex) {
                    logManager.logError("DownloadWorker exception: ", ex.toString());
                    return Result.failure();
                } finally {
                    try { if (in != null) in.close(); } catch (Exception ignored){}
                    try { if (out != null) out.close(); } catch (Exception ignored){}
                    if (connection != null) connection.disconnect();
                }
            }

            // final progress
            Data finalData = new Data.Builder().putInt(PROGRESS_OVERALL, 100).putString(PROGRESS_FILE_NAME, "Complete").build();
            setProgressAsync(finalData);
            logManager.logInfo("DownloadWorker: completed");
            return Result.success();

        } catch (Throwable t) {
            logManager.logError("DownloadWorker top error: " + t.getMessage());
            return Result.failure();
        }
    }

    private ForegroundInfo createForegroundInfo(Notification notification, int progressPercent) {
        final int NOTIF_ID = 4242;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // specify foreground service type for modern Android
            return new ForegroundInfo(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            return new ForegroundInfo(NOTIF_ID, notification);
        }
    }

    private String formatSize(long bytes) {
        final String[] units = {"B","KB","MB","GB","TB"};
        double s = bytes;
        int idx = 0;
        while (s >= 1024 && idx < units.length -1) { s /= 1024; idx++; }
        return String.format("%.2f %s", s, units[idx]);
    }

    private String formatTime(long seconds) {
        if (seconds <= 0) return "0s";
        long h = seconds / 3600;
        long m = (seconds % 3600) / 60;
        long s = seconds % 60;
        if (h > 0) return String.format("%dh %dm %ds", h, m, s);
        if (m > 0) return String.format("%dm %ds", m, s);
        return String.format("%ds", s);
    }
}
