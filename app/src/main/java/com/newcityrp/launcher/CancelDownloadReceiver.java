package com.newcityrp.launcher;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import androidx.work.WorkManager;

import com.joom.paranoid.Obfuscate;

import java.util.UUID;

@Obfuscate
public class CancelDownloadReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String workIdStr = intent.getStringExtra("work_id");
        if (workIdStr != null) {
            try {
                UUID id = UUID.fromString(workIdStr);
                SharedPreferences sharedPrefs = context.getSharedPreferences("AppSettings", Context.MODE_PRIVATE);
                sharedPrefs.edit().putBoolean("download_canceled_by_user", true).apply();
                WorkManager.getInstance(context).cancelUniqueWork(GameFileUpdateActivity.DOWNLOAD_WORK_NAME);

            } catch (Exception ignored) {}
        }
    }
}
