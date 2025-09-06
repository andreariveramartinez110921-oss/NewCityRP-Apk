package com.newcityrp.launcher;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.AsyncTask;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;

import com.joom.paranoid.Obfuscate;

@Obfuscate
public class SplashScreenActivity extends AppCompatActivity {

    private TextView versionText;
    private AlertManager alertManager;
    private boolean isDeepLink = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash_screen);

        versionText = findViewById(R.id.version_text);
        versionText.setText("v" + getAppVersion());

        boolean signedOk = UtilManager.verifySigningCertificate(this, "6b7427c5ec5d4e8e35e04295846081552bd96b1db63bfa8bca6c7eafcabc07dd");
        if (!signedOk) {
            new CustomDialog(this)
                    .setTitle("Tamper detected")
                    .setCancelable(false)
                    .setMessage("Application integrity check failed. Please reinstall from official source.")
                    .setPositiveButton("Exit", v -> finishAffinity())
                    .show();
            return;
        }

        alertManager = new AlertManager(this);

        // Handle deep link if present
        Intent intent = getIntent();
        if (handleDeepLink(intent)) {
            isDeepLink = true;
            // Do not start MainActivity yet; wait for join process or dialog
        } else {
            // Normal launch: Proceed after delay
            proceedToMainActivity(2000);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleDeepLink(intent);
    }

    private boolean handleDeepLink(Intent intent) {
        if (intent == null || intent.getData() == null) return false;

        Uri uri = intent.getData();
        if ("samp".equals(uri.getScheme())) {
            String host = uri.getHost();
            int port = uri.getPort();
            if (port == -1) {
                port = 7777;  // Default SA-MP port
            }

            // Validate
            if (host == null || host.isEmpty() || port < 1 || port > 65535) {
                alertManager.showAlert("Invalid server link!", AlertManager.AlertType.ERROR);
                proceedToMainActivity(0);  // Proceed immediately after error
                return true;
            }

            // Create Server
            Server server = new Server("Loading...", host, port, false, 0, 100);

            // Fetch details async before showing dialog
            new FetchServerDetailsTask(server).execute();
            return true;
        }
        return false;
    }

    private void showConfirmJoinDialog(Server server) {
        // Check prerequisites
        SharedPreferences updatePref = getSharedPreferences("GameUpdatePrefs", Context.MODE_PRIVATE);
        SharedPreferences settingsPref = getSharedPreferences("AppSettings", Context.MODE_PRIVATE);
        String updateStatus = updatePref.getString("update_status", "checking");
        String playerNickname = settingsPref.getString("nickname", "");

        if (!"ready_to_play".equals(updateStatus)) {
            alertManager.showAlert("You must update game data to play!", AlertManager.AlertType.ERROR);
            proceedToMainActivity(0);
            return;
        } else if (playerNickname.length() < 3) {
            alertManager.showAlert("Please set your nickname in settings!", AlertManager.AlertType.ERROR);
            proceedToMainActivity(0);
            return;
        }

        // Build dialog
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Join Server");
        String displayName = server.getName().equals("Loading...") ? server.getIp() + ":" + server.getPort() : server.getName();
        builder.setMessage("Do you want to join " + displayName + "?");

        // Add password field if needed
        EditText passwordInput = null;
        if (server.hasPassword()) {
            passwordInput = new EditText(this);
            passwordInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            passwordInput.setHint("Server Password");
            LinearLayout layout = new LinearLayout(this);
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setPadding(32, 16, 32, 16);
            layout.addView(passwordInput);
            builder.setView(layout);
        }

        final EditText finalPasswordInput = passwordInput;
        builder.setPositiveButton("Join", (dialog, which) -> {
            String password = (finalPasswordInput != null) ? finalPasswordInput.getText().toString().trim() : "";
            if (server.hasPassword() && password.isEmpty()) {
                alertManager.showAlert("You must enter the server password!", AlertManager.AlertType.ERROR);
                proceedToMainActivity(0);
                return;
            }

            alertManager.showAlert("Joining server: " + displayName, AlertManager.AlertType.INFO);
            ServerJoinHelper joinHelper = new ServerJoinHelper(this);
            joinHelper.joinServer(server, playerNickname, password);

            // Auto-add to favorites if not already present
            FavoriteManager favoriteManager = new FavoriteManager(this);
            if (!favoriteManager.isServerFavorite(server)) {
                favoriteManager.addServerToFavorites(server);
                alertManager.showAlert("Server added to favorites!", AlertManager.AlertType.SUCCESS);
            }
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> {
            alertManager.showAlert("Join canceled.", AlertManager.AlertType.INFO);
            proceedToMainActivity(0);
        });

        builder.setCancelable(false);  // Prevent back button from bypassing
        builder.show();
    }

    private void proceedToMainActivity(long delay) {
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Intent intent = new Intent(SplashScreenActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        }, delay);
    }

    private String getAppVersion() {
        try {
            PackageInfo packageInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            return packageInfo.versionName;
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
            return "Unknown";
        }
    }

    // Local AsyncTask for fetching server details (adapted from ServersFragment)
    private class FetchServerDetailsTask extends AsyncTask<Void, Void, ServerQueryResult> {
        private final Server server;

        public FetchServerDetailsTask(Server server) {
            this.server = server;
        }

        @Override
        protected ServerQueryResult doInBackground(Void... voids) {
            long startTime = System.currentTimeMillis();
            ServerQuery serverQuery = new ServerQuery(server.getIp(), server.getPort(), getApplicationContext());
            String[] serverInfo = null;

            try {
                if (serverQuery.pingServer()) {
                    serverInfo = serverQuery.getServerInfo();
                }
            } finally {
                serverQuery.closeSocket();
            }

            long pingTime = System.currentTimeMillis() - startTime;
            return new ServerQueryResult(serverInfo, (int) pingTime);
        }

        @Override
        protected void onPostExecute(ServerQueryResult result) {
            if (result != null && result.serverInfo != null) {
                String[] serverInfo = result.serverInfo;
                boolean hasPassword = Boolean.parseBoolean(serverInfo[0]);
                int onlinePlayers = 0;
                int maxPlayers = 0;
                try {
                    onlinePlayers = Integer.parseInt(serverInfo[1]);
                    maxPlayers = Integer.parseInt(serverInfo[2]);
                } catch (NumberFormatException e) {
                    e.printStackTrace();
                }
                String name = serverInfo[3];

                server.setName(name);
                server.setHasPassword(hasPassword);
                server.setOnlinePlayers(onlinePlayers);
                server.setMaxPlayers(maxPlayers);
                server.setPing(result.pingTime);
            } else {
                // Fetch failed; assume no password, set ping to -1
                server.setPing(-1);
            }

            // Show confirmation dialog
            showConfirmJoinDialog(server);
        }
    }

    // Helper class for server query results
    private static class ServerQueryResult {
        final String[] serverInfo;
        final int pingTime;

        ServerQueryResult(String[] serverInfo, int pingTime) {
            this.serverInfo = serverInfo;
            this.pingTime = pingTime;
        }
    }
}