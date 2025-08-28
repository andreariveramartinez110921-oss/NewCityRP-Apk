package com.newcityrp.launcher;

import android.content.Intent;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.work.Constraints;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;
import java.util.UUID;

public class GameFileUpdateActivity extends AppCompatActivity {

    private static final String DOWNLOAD_WORK_NAME = "samp_game_file_download";
    private static final String DOWNLOAD_TAG = "samp_download_task";

    private LogManager logManager;
    private UtilManager utilManager;

    private TextView downloadStatusText;
    private TextView downloadErrorText;
    private TextView currentFileText;
    private TextView totalFileSizeText;
    private TextView currentFilePercent;
    private TextView downloadSizeText;
    private TextView downloadSpeedText;
    private TextView estimatedTimeText;
    private ProgressBar downloadProgressBar;
    private ProgressBar currentFileProgressBar;

    private UUID workId;
    private Observer<WorkInfo> workObserver;
    private CustomDialog cancelDialog;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game_file_update);

        // Initialize views
        downloadStatusText = findViewById(R.id.downloadStatusText);
        downloadErrorText = findViewById(R.id.downloadErrorText);
        currentFileText = findViewById(R.id.currentFileText);
        totalFileSizeText = findViewById(R.id.totalFileSizeText);
        currentFilePercent = findViewById(R.id.currentFilePercent);
        downloadSizeText = findViewById(R.id.downloadSizeText);
        downloadSpeedText = findViewById(R.id.downloadSpeedText);
        estimatedTimeText = findViewById(R.id.estimatedTimeText);
        downloadProgressBar = findViewById(R.id.downloadProgressBar);
        currentFileProgressBar = findViewById(R.id.currentFileProgressBar);

        logManager = new LogManager(this);
        utilManager = new UtilManager(this);

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        // Initialize work observer
        initializeWorkObserver();

        // Check for existing work and start/resume download
        initializeDownload();

        Button cancelBtn = findViewById(R.id.btnCancelDownload);
        cancelBtn.setOnClickListener(v -> onBackPressed());
    }

    private void initializeWorkObserver() {
        workObserver = workInfo -> {
            if (workInfo == null) return;

            // Handle progress updates
            Data progress = workInfo.getProgress();
            if (progress != null) {
                int overall = progress.getInt(DownloadWorker.PROGRESS_OVERALL, -1);
                int filePercent = progress.getInt(DownloadWorker.PROGRESS_FILE, -1);
                String fileName = progress.getString(DownloadWorker.PROGRESS_FILE_NAME);
                String downloaded = progress.getString(DownloadWorker.PROGRESS_DOWNLOADED);
                String totalFileSize = progress.getString(DownloadWorker.PROGRESS_TOTAL_SIZE);
                String speed = progress.getString(DownloadWorker.PROGRESS_SPEED);
                String eta = progress.getString(DownloadWorker.PROGRESS_ETA);

                if (overall >= 0) {
                    downloadProgressBar.setProgress(overall);
                    currentFileProgressBar.setProgress(filePercent);
                    downloadStatusText.setText("Downloading... " + overall + "%");
                    currentFilePercent.setText(filePercent + "%");
                    if (fileName != null) currentFileText.setText(fileName);
                    if (downloaded != null) downloadSizeText.setText(downloaded);
                    if (totalFileSize != null) totalFileSizeText.setText(totalFileSize);
                    if (speed != null) downloadSpeedText.setText(speed);
                    if (eta != null) estimatedTimeText.setText(eta + " left");
                }
            }

            // Handle work state
            WorkInfo.State state = workInfo.getState();
            if (state == WorkInfo.State.SUCCEEDED) {
                Toast.makeText(this, "Game files updated successfully!", Toast.LENGTH_SHORT).show();
                utilManager.launchMainActivityFreshly(this);
            } else if (state == WorkInfo.State.FAILED) {
                Toast.makeText(this, "Download failed. Please retry.", Toast.LENGTH_LONG).show();
                utilManager.launchMainActivityFreshly(this);
            } else if (state == WorkInfo.State.CANCELLED) {
                Toast.makeText(this, "Download cancelled.", Toast.LENGTH_SHORT).show();
                utilManager.launchMainActivityFreshly(this);
            }
        };
    }

    private void initializeDownload() {
        WorkManager workManager = WorkManager.getInstance(getApplicationContext());

        // Check if download is already running
        workManager.getWorkInfosByTagLiveData(DOWNLOAD_TAG).observe(this, workInfos -> {
            boolean isWorkActive = workInfos.stream().anyMatch(workInfo ->
                    workInfo.getState() == WorkInfo.State.ENQUEUED ||
                            workInfo.getState() == WorkInfo.State.RUNNING
            );

            if (isWorkActive) {
                // Update UI for ongoing download
                updateUIForOngoingDownload(workInfos);
            } else {
                // No active download, start a new one
                startDownloadWork();
            }
        });
    }

    private void startDownloadWork() {
        downloadStatusText.setText("Preparing to download...");
        WorkManager workManager = WorkManager.getInstance(getApplicationContext());

        // Build OneTimeWorkRequest with constraints and tag
        OneTimeWorkRequest workRequest = new OneTimeWorkRequest.Builder(DownloadWorker.class)
                .addTag(DOWNLOAD_TAG)
                .setConstraints(new Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build())
                .build();

        workId = workRequest.getId();

        // Enqueue with KEEP policy to avoid duplicates
        workManager.enqueueUniqueWork(
                DOWNLOAD_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                workRequest
        );

        // Observe work progress
        workManager.getWorkInfoByIdLiveData(workId).observe(this, workObserver);
    }

    private void updateUIForOngoingDownload(java.util.List<WorkInfo> workInfos) {
        for (WorkInfo workInfo : workInfos) {
            if (workInfo.getState() == WorkInfo.State.ENQUEUED || workInfo.getState() == WorkInfo.State.RUNNING) {
                workId = workInfo.getId();
                WorkManager.getInstance(getApplicationContext())
                        .getWorkInfoByIdLiveData(workId)
                        .observe(this, workObserver);
                break;
            }
        }
    }

    @Override
    public void onBackPressed() {
        cancelDialog = new CustomDialog(this)
                .setMessage("Are you sure you want to cancel the download?")
                .setCancelable(false)
                .setPositiveButton("Yes", vi -> {
                    if (workId != null) {
                        WorkManager.getInstance(getApplicationContext()).cancelWorkById(workId);
                    }
                    utilManager.launchMainActivityFreshly(this);
                })
                .setNegativeButton("No", vi -> {
                    // Dismiss dialog
                });
        cancelDialog.show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        // Clean up observer to prevent memory leaks
        if (workId != null && workObserver != null) {
            WorkManager.getInstance(getApplicationContext())
                    .getWorkInfoByIdLiveData(workId)
                    .removeObserver(workObserver);
        }
        // Ensure dialog is dismissed to prevent leaks
        if (cancelDialog != null && cancelDialog.isShowing()) {
            cancelDialog.dismiss();
            cancelDialog = null;
        }
        if (workId != null) {
            WorkManager.getInstance(getApplicationContext()).cancelWorkById(workId);
        }
    }
}