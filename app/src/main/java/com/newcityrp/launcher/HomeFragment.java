package com.newcityrp.launcher;

import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import android.content.SharedPreferences;
import android.util.Log;
import android.view.LayoutInflater;
import android.content.Context;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import org.json.JSONException;
import org.json.JSONObject;
import android.content.Intent;

import com.joom.paranoid.Obfuscate;

@Obfuscate
public class HomeFragment extends Fragment {

    private HttpClient httpClient;
    private LogManager logManager;
    private AlertManager alertManager;
    private SharedPreferences preferences;
    private TextView statusTextView;
    private TextView statusTextDescView;
    private Button updateGameButton;
    private GradientDrawable statustextbackground;
    private GradientDrawable clientStatusBadgeBg;
    private TextView serverVersionTextView;
    private TextView clientStatusBadge;
    private AppUpdateManager appUpdateManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        InfoRepository infoRepository = new InfoRepository(requireContext());

        View view = inflater.inflate(R.layout.fragment_home, container, false);
        statusTextView = view.findViewById(R.id.statusTextView);
        statusTextDescView = view.findViewById(R.id.statusTextDescView);
        updateGameButton = view.findViewById(R.id.updateGameButton);
        statustextbackground = (GradientDrawable) statusTextView.getBackground();

        ImageView appLogo = view.findViewById(R.id.appLogo);
        Animation pulse = AnimationUtils.loadAnimation(requireContext(), R.anim.pulse);
        appLogo.startAnimation(pulse);

        httpClient = new HttpClient(requireContext());
        logManager = new LogManager(requireContext());
        alertManager = new AlertManager(requireActivity());
        appUpdateManager = new AppUpdateManager(requireActivity());
        DownloadHelper downloadHelper = new DownloadHelper(requireContext());
        preferences = requireActivity().getSharedPreferences("GameUpdatePrefs", Context.MODE_PRIVATE);

        // Force gameType to 'lite' so the app always uses lite data without selection
//        SharedPreferences apppref = requireActivity().getSharedPreferences("AppSettings", Context.MODE_PRIVATE);
//        SharedPreferences.Editor appEditor = apppref.edit();
//        appEditor.putString("gameType", "lite");
//        appEditor.apply();

        fetchGameFileURLs();

        SharedPreferences.Editor editor = preferences.edit();
        editor.putString("update_status", "checking");
        editor.apply();

        downloadHelper.checkUpdates(
                new DownloadHelper.FileCheckCallback<Boolean>() {
            @Override
            public void onResult(Boolean updateNeeded) {
                if (isAdded() && getActivity() != null) {
                    requireActivity()
                            .runOnUiThread(
                                    new Runnable() {
                                @Override
                                public void run() {
                                    if (updateNeeded) {
                                        saveGameStatus("need_to_update");
                                    } else {
                                        saveGameStatus("ready_to_play");
                                    }
                                }
                            });
                }
            }
        });

        updateGameStatusText();

        updateGameButton.setOnClickListener(v -> {
            // Show confirmation dialog
            new CustomDialog(getActivity())
                    .setTitle("Confirm Update")
                    .setMessage("Are you sure you want to update the game files?")
                    .setPositiveButton("Yes", vi -> {
                        // Set download canceled flag to false
                        SharedPreferences apppref = requireActivity().getSharedPreferences("AppSettings", Context.MODE_PRIVATE);
                        apppref.edit().putBoolean("download_canceled_by_user", false).apply();
                        // Start download service
                        Intent intent = new Intent(getActivity(), GameFileUpdateActivity.class);
                        startActivity(intent);
                        if (getActivity() instanceof MainActivity) {
                            ((MainActivity) getActivity()).finishActivity();
                        }
                    })
                    .setNegativeButton("No", vi -> {
                        // Just dismiss
                    })
                    .show();
        });

        TextView NCRPWebsiteLink = view.findViewById(R.id.NCRPWebsiteLink);
        TextView NCRPFounderRJRYTWebLink = view.findViewById(R.id.NCRPFounderRJRYTWebLink);
        TextView NCRPFounderRJRYTInstaLink = view.findViewById(R.id.NCRPFounderRJRYTInstaLink);
        TextView NCRPFounderBOSSWebLink = view.findViewById(R.id.NCRPFounderBOSSWebLink);
        TextView NCRPFounderBOSSInstaLink = view.findViewById(R.id.NCRPFounderBOSSInstaLink);
        TextView NCRPOfficialDiscordLink = view.findViewById(R.id.NCRPOfficialDiscordLink);
        TextView NCRPOfficialInstaLink = view.findViewById(R.id.NCRPOfficialInstaLink);
        TextView NCRPOfficialWhatsappLink = view.findViewById(R.id.NCRPOfficialWhatsappLink);
        TextView NCRPOfficialYTLink = view.findViewById(R.id.NCRPOfficialYTLink);
        TextView NCRPDevRJRYTWebLink = view.findViewById(R.id.NCRPDevRJRYTWebLink);
        TextView NCRPDevRJRYTInstaLink = view.findViewById(R.id.NCRPDevRJRYTInstaLink);
        TextView NCRPDevBOSSWebLink = view.findViewById(R.id.NCRPDevBOSSWebLink);
        TextView NCRPDevBOSSInstaLink = view.findViewById(R.id.NCRPDevBOSSInstaLink);

        addOnClickToText(NCRPWebsiteLink, "https://newcityrp.co.in/");
        addOnClickToText(NCRPFounderRJRYTWebLink, "https://rjryt.github.io/");
        addOnClickToText(NCRPFounderRJRYTInstaLink, "https://www.instagram.com/rjryt_/");
        addOnClickToText(NCRPFounderBOSSWebLink, "https://cruz-gaming.github.io/");
        addOnClickToText(NCRPFounderBOSSInstaLink, "https://www.instagram.com/ns_craze_boy/");
        addOnClickToText(NCRPOfficialDiscordLink, "https://discord.gg/ncrp-new-city-roleplay-772386831433859112");
        addOnClickToText(NCRPOfficialInstaLink, "https://www.instagram.com/new_city_roleplay_2021/");
        addOnClickToText(NCRPOfficialWhatsappLink, "https://chat.whatsapp.com/Lf6vmQ4bkc14GINccXoB9k");
        addOnClickToText(NCRPOfficialYTLink, "https://www.youtube.com/@NEWCITYROLEPLAY2020");
        addOnClickToText(NCRPDevRJRYTWebLink, "https://rjryt.github.io/");
        addOnClickToText(NCRPDevRJRYTInstaLink, "https://www.instagram.com/rjryt_/");
        addOnClickToText(NCRPDevBOSSWebLink, "https://cruz-gaming.github.io/");
        addOnClickToText(NCRPDevBOSSInstaLink, "https://www.instagram.com/ns_craze_boy/");

        serverVersionTextView = view.findViewById(R.id.serverVersionTextView);
        TextView clientVersionTextView = view.findViewById(R.id.clientVersionTextView);
        clientStatusBadge = view.findViewById(R.id.clientStatusBadge);
        clientStatusBadgeBg = (GradientDrawable) clientStatusBadge.getBackground();

        try {
            PackageManager pm = requireContext().getPackageManager();
            PackageInfo packageInfo = pm.getPackageInfo(requireContext().getPackageName(), 0);
            String versionName = packageInfo.versionName;
            long versionCode;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                versionCode = packageInfo.getLongVersionCode();
            } else {
                versionCode = packageInfo.versionCode;
            }
            clientVersionTextView.setText(versionName+"(Code: "+versionCode+")");

            infoRepository.fetchVersionInfo(new InfoRepository.DataCallback() {

                @Override
                public void onSuccess(JSONObject data) {
                    requireActivity().runOnUiThread(() -> {
                        try {
                            int clientVersionCode = data.getInt("clientVersionCode");
                            String serverVersion = data.getString("serverVersion");

                            serverVersionTextView.setText(serverVersion);
                            if(clientVersionCode != versionCode) {
                                clientStatusBadge.setText("Outdated");
                                clientStatusBadge.setTextColor(Color.YELLOW);
                                clientStatusBadgeBg.setStroke(2, Color.YELLOW);

                                appUpdateManager.checkForUpdates(data);
                            }else{
                                clientStatusBadge.setText("Latest");
                                clientStatusBadge.setTextColor(Color.GREEN);
                                clientStatusBadgeBg.setStroke(2, Color.GREEN);
                            }
                        } catch (JSONException e) {
                            Log.e("HomeFragment", "Error parsing version info", e);
                            clientStatusBadge.setText("Error");
                            clientStatusBadge.setTextColor(Color.RED);
                            clientStatusBadgeBg.setStroke(2, Color.RED);
                        }
                    });
                }

                @Override
                public void onFailure(String error) {
                    requireActivity().runOnUiThread(() -> {
                        clientStatusBadge.setText("Error");
                        clientStatusBadge.setTextColor(Color.RED);
                        clientStatusBadgeBg.setStroke(2, Color.RED);
                    });
                }
            });
        } catch (PackageManager.NameNotFoundException e) {
            Log.e("HomeFragment", "Error getting package info", e);
            clientVersionTextView.setText("V1.0-beta(Code: 1)");
            clientStatusBadge.setText("Error");
            clientStatusBadge.setTextColor(Color.RED);
            clientStatusBadgeBg.setStroke(2, Color.RED);
        }
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        updateGameStatusText();
    }

    private void saveGameStatus(String status) {
        SharedPreferences.Editor editor = preferences.edit();
        editor.putString("update_status", status);
        editor.apply();
        updateGameStatusText();
    }

    private void addOnClickToText(TextView textView, String url) {
        textView.setOnClickListener(v -> {
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(browserIntent);
        });
    }

    private void updateGameStatusText() {
        String status = preferences.getString("update_status", "checking");

        // Animate status change (crossfade + pop)
        statusTextView.startAnimation(android.view.animation.AnimationUtils.loadAnimation(requireContext(), R.anim.fade_in));
        statusTextView.startAnimation(android.view.animation.AnimationUtils.loadAnimation(requireContext(), R.anim.scale_pop));

        switch (status) {
            case "need_to_update":
                statusTextView.setText("Need to Update");
                statusTextView.setTextColor(Color.RED);
                statustextbackground.setStroke(2, Color.RED);
                statusTextDescView.setText(R.string.game_file_update_desc);

                if (updateGameButton.getVisibility() != View.VISIBLE) {
                    updateGameButton.setVisibility(View.VISIBLE);
                    updateGameButton.startAnimation(AnimationUtils.loadAnimation(requireContext(), R.anim.slide_up));
                }
                break;

            case "checking":
                statusTextView.setText("Checking...");
                statusTextView.setTextColor(Color.YELLOW);
                statustextbackground.setStroke(2, Color.YELLOW);
                updateGameButton.setVisibility(View.GONE);
                statusTextDescView.setText(R.string.game_file_checking_desc);
                break;

            case "ready_to_play":
                statusTextView.setText("Ready to Play");
                statusTextView.setTextColor(Color.GREEN);
                statustextbackground.setStroke(2, Color.GREEN);
                updateGameButton.setVisibility(View.GONE);
                statusTextDescView.setText(R.string.game_file_up_to_date_desc);
                break;
        }
    }

    private void fetchGameFileURLs() {
        httpClient.fetchData(
                "mobile/update.json",
                new HttpClient.DataCallback() {
            @Override
            public void onSuccess(JSONObject data) {
                try {
                    String fullUrl = data.getString("data_full_url");
                    String liteUrl = data.getString("data_lite_url");
                    String sampUrl = data.getString("data_samp_url");

                    SharedPreferences.Editor editor = preferences.edit();
                    editor.putString("data_full_url", fullUrl);
                    editor.putString("data_lite_url", liteUrl);
                    editor.putString("data_samp_url", sampUrl);
                    editor.apply();
                } catch (JSONException err) {
                    logManager.logError(err);
                }
            }

            @Override
            public void onFailure(String error) {
                requireActivity().runOnUiThread(() -> {
                    logManager.logError("HomeFragment: error on fetchGameFileURLs", error);
                    alertManager.showAlert("Network error. check your internet connection.", AlertManager.AlertType.ERROR);
                });
            }
        });
    }
}
