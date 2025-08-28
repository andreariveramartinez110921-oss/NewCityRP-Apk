package com.newcityrp.launcher;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.work.WorkManager;

import java.util.UUID;

public class CancelDownloadReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String workIdStr = intent.getStringExtra("work_id");
        if (workIdStr != null) {
            try {
                UUID id = UUID.fromString(workIdStr);
                WorkManager.getInstance(context).cancelWorkById(id);

            } catch (Exception ignored) {}
        }
    }
}
