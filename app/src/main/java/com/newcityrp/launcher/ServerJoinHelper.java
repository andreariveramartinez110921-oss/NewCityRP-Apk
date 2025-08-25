package com.newcityrp.launcher;

import android.content.SharedPreferences;
import android.content.Context;
import android.content.Intent;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

public class ServerJoinHelper {

    private Context context;
    UtilManager utilManager;

    public ServerJoinHelper(Context context) {
        this.context = context;
        utilManager = new UtilManager(context);
    }

    // Method to handle joining the server
    public void joinServer(Server server, String nickName, String serverPass) {
        try {
            SharedPreferences sharedPreferences = context.getSharedPreferences("AppSettings", Context.MODE_PRIVATE);

            SharedPreferences.Editor editor = sharedPreferences.edit();
            editor.putString("nickname", nickName);
            editor.apply();

            boolean autoaim = sharedPreferences.getBoolean("autoaim", true);
            boolean timestamp = sharedPreferences.getBoolean("timestamp", false);
            boolean displayFps = sharedPreferences.getBoolean("displayfps", true);
            int fpsLimit = sharedPreferences.getInt("fpsLimit", 60); // Default to 60
            int numStrings = sharedPreferences.getInt("chatStrings", 10); // Default to 10
            boolean voice = sharedPreferences.getBoolean("voicechat", true);
            boolean androidkeyboard = sharedPreferences.getBoolean("androidkeyboard", true);
            boolean fastConnect = sharedPreferences.getBoolean("fastconnect", false);

            String settingsBuffer = "# by RJRYT for New City Roleplay\n\n" +
                    "[client]\n" +
                    "host = " + server.getIp() + "\n" +
                    "port = " + server.getPort() + "\n" +
                    "name = " + nickName + "\n" +
                    "autoaim = " + (autoaim ? "1" : "0") + "\n" +
                    "password = " + serverPass + "\n" +
                    "apkversion = " + utilManager.getAppVersion() + "\n\n" +
                    "[debug]\n" +
                    "debug = false\n" +
                    "online = true\n\n" +
                    "[gui]\n" +
                    "Font = Arial.ttf\n" +
                    "FontSize = 28.0\n" +
                    "FontOutline = 1\n" +
                    "ChatPosX = 325.0\n" +
                    "ChatPosY = 25.0\n" +
                    "ChatSizeX = 1150.0\n" +
                    "ChatSizeY = 220.0\n" +
                    "ChatMaxMessages = " + numStrings + "\n" +
                    "HealthBarWidth = 60.0\n" +
                    "HealthBarHeight = 10.0\n" +
                    "androidkeyboard = " + androidkeyboard + "\n" +
                    "hparmourtext = 1\n" +
                    "outfitguns = 1\n" +
                    "pcmoney = 1\n" +
                    "hud = 1\n" +
                    "VoiceChatEnable = " + voice + "\n" +
                    "fps = " + displayFps + "\n" +
                    "FPSLimit = " + fpsLimit + "\n";

            // Save JSON to SAMP/settings.ini
            saveSettingsToFile(settingsBuffer);

            // Proceed to start the game
            Intent intent = new Intent(context, GTASA.class);
            context.startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }



    // Save settings to a JSON file
    private void saveSettingsToFile(String settingsContent) throws IOException {
    // Define the SAMP directory path
    File sampDirectory = new File(context.getExternalFilesDir(null), "SAMP");

    // Ensure the SAMP directory exists
    if (!sampDirectory.exists()) {
        sampDirectory.mkdirs(); // Create the directory if it doesn't exist
    }

    // Define the settings file within the SAMP directory
    File settingsFile = new File(sampDirectory, "settings.ini");

    // Write the JSON object to the file
    try (FileWriter writer = new FileWriter(settingsFile)) {
        try {
            writer.write(settingsContent);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
}
