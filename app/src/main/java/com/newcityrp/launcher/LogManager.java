package com.newcityrp.launcher;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

import java.io.FileOutputStream;
import java.io.FileInputStream;
import java.util.zip.ZipOutputStream;
import java.util.zip.ZipEntry;

import androidx.core.content.FileProvider;

import com.joom.paranoid.Obfuscate;

@Obfuscate
public class LogManager {
    private static final String TAG = "LogManager";
    private static final String LOG_FILE_NAME = "app_log.txt";
    private static final String ZIP_FILE_NAME = "newcityrp_logs.zip";
    private File logFile;
    private File logDirectory;
    private File savedDirectory;
    private Context context;
    private static LogManager instance;

    // Singleton getter
    public static synchronized LogManager getInstance(Context context) {
        if (instance == null) {
            instance = new LogManager(context.getApplicationContext()); // Use app context for longevity
        }
        return instance;
    }

    public LogManager(Context context) {
        this.context = context;
        if (this.context == null) {
            Log.e(TAG, "Context is null. File logging will be disabled. Using Logcat only.");
            return;
        }
        setupDirectories();
        rollLogIfNecessary();
        createLogFileIfNeeded();
    }

    // Export logs as ZIP + get sharable URI
    public Uri exportLogs() {
        if (logDirectory == null || !logDirectory.exists()) {
            Log.e(TAG, "Log directory does not exist. Cannot export.");
            return null;
        }

        File zipFile = new File(logDirectory, ZIP_FILE_NAME);
        try {
            zipDirectory(logDirectory, zipFile);
            return FileProvider.getUriForFile(
                    context,
                    "com.newcityrp.launcher.fileprovider",
                    zipFile
            );
        } catch (IOException e) {
            Log.e(TAG, "Error exporting logs: " + e.getMessage());
            return null;
        }
    }

    // Zip helper
    private void zipDirectory(File sourceDir, File zipFile) throws IOException {
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipFile))) {
            zipFiles(sourceDir, sourceDir.getName(), zos);
        }
    }

    private void zipFiles(File sourceDir, String baseName, ZipOutputStream zos) throws IOException {
        File[] files = sourceDir.listFiles();
        if (files == null) return;

        byte[] buffer = new byte[1024];
        for (File file : files) {
            if (file.isDirectory()) {
                zipFiles(file, baseName + "/" + file.getName(), zos);
                continue;
            }
            if (file.getName().equals(ZIP_FILE_NAME)) continue; // Skip itself

            try (FileInputStream fis = new FileInputStream(file)) {
                zos.putNextEntry(new ZipEntry(baseName + "/" + file.getName()));
                int length;
                while ((length = fis.read(buffer)) > 0) {
                    zos.write(buffer, 0, length);
                }
                zos.closeEntry();
            }
        }
    }

    // Setup dirs inside sandbox
    private void setupDirectories() {
        // ✅ Use sandbox external files dir
        logDirectory = context.getExternalFilesDir("logs");
        savedDirectory = new File(logDirectory, "saved");

        if (logDirectory != null && !logDirectory.exists()) {
            logDirectory.mkdirs();
        }
        if (savedDirectory != null && !savedDirectory.exists()) {
            savedDirectory.mkdirs();
        }
    }

    // Rotate log daily
    private void rollLogIfNecessary() {
        if (logDirectory == null) return;
        logFile = new File(logDirectory, LOG_FILE_NAME);
        if (logFile.exists()) {
            long lastModified = logFile.lastModified();
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
            String fileDate = sdf.format(new Date(lastModified));
            String currentDate = sdf.format(new Date());

            if (!fileDate.equals(currentDate)) {
                String archivedName = fileDate + "-" + LOG_FILE_NAME;
                File archivedFile = new File(savedDirectory, archivedName);
                if (logFile.renameTo(archivedFile)) {
                    Log.i(TAG, "Log file rolled to: " + archivedFile.getAbsolutePath());
                } else {
                    Log.e(TAG, "Failed to roll log file.");
                }
            }
        }
    }

    // Create log file if missing
    private void createLogFileIfNeeded() {
        if (logDirectory == null) return;
        logFile = new File(logDirectory, LOG_FILE_NAME);
        if (!logFile.exists()) {
            try {
                if (logFile.createNewFile()) {
                    Log.i(TAG, "New log file created: " + logFile.getAbsolutePath());
                }
            } catch (IOException e) {
                Log.e(TAG, "Error creating log file: " + e.getMessage());
            }
        }
    }

    // Write logs
    private void writeLog(String message) {
        if (logFile != null) {
            String timeStamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            String logMessage = timeStamp + " - " + message + "\n";
            try (FileWriter writer = new FileWriter(logFile, true)) {
                writer.append(logMessage);
                writer.flush();
            } catch (IOException e) {
                Log.e(TAG, "Error writing log: " + e.getMessage());
            }
        }
    }

    // Logging methods
    public void logError(String error) {
        Log.e("NEWCITYRP-ERROR", error);
        writeLog("ERROR: " + error);
    }

    public void logError(String... errors) {
        StringBuilder message = new StringBuilder("ERROR: ");
        for (String error : errors) {
            message.append(error).append(" ");
        }
        writeLog(message.toString().trim());
        Log.e("NEWCITYRP-ERROR", message.toString().trim());
    }

    public void logError(Object... errors) {
        StringBuilder message = new StringBuilder("ERROR: ");
        for (Object error : errors) {
            message.append(error).append(" ");
        }
        writeLog(message.toString().trim());
        Log.e("NEWCITYRP-ERROR", message.toString().trim());
    }

    public void logInfo(String info) {
        Log.i("NEWCITYRP-INFO", info);
        writeLog("INFO: " + info);
    }

    public void logInfo(String... infos) {
        StringBuilder message = new StringBuilder("INFO: ");
        for (String info : infos) {
            message.append(info).append(" ");
        }
        writeLog(message.toString().trim());
        Log.i("NEWCITYRP-INFO", message.toString().trim());
    }

    public void logInfo(Object... infos) {
        StringBuilder message = new StringBuilder("INFO: ");
        for (Object info : infos) {
            message.append(info).append(" ");
        }
        writeLog(message.toString().trim());
        Log.i("NEWCITYRP-INFO", message.toString().trim());
    }

    public void logWarn(String message) {
        Log.w("NEWCITYRP-WARN", message);
        writeLog("WARN: " + message);
    }

    public void logWarn(String... messages) {
        StringBuilder message = new StringBuilder("WARN: ");
        for (String msg : messages) {
            message.append(msg).append(" ");
        }
        writeLog(message.toString().trim());
        Log.w("NEWCITYRP-WARN", message.toString().trim());
    }

    public void logWarn(Object... messages) {
        StringBuilder message = new StringBuilder("WARN: ");
        for (Object msg : messages) {
            message.append(msg).append(" ");
        }
        writeLog(message.toString().trim());
        Log.w("NEWCITYRP-WARN", message.toString().trim());
    }

    public void logDebug(String message) {
        Log.d("NEWCITYRP-DEBUG", message);
        writeLog("DEBUG: " + message);
    }

    public void logDebug(String... messages) {
        StringBuilder message = new StringBuilder("DEBUG: ");
        for (String msg : messages) {
            message.append(msg).append(" ");
        }
        writeLog(message.toString().trim());
        Log.d("NEWCITYRP-DEBUG", message.toString().trim());
    }

    public void logDebug(Object... messages) {
        StringBuilder message = new StringBuilder("DEBUG: ");
        for (Object msg : messages) {
            message.append(msg).append(" ");
        }
        writeLog(message.toString().trim());
        Log.d("NEWCITYRP-DEBUG", message.toString().trim());
    }
}
