package com.newcityrp.launcher;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import android.content.SharedPreferences;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class HomeFragment extends Fragment {

    private HttpClient httpClient;
    private InfoRepository infoRepository;
    private LogManager logManager;
    private AlertManager alertManager;
    private DownloadHelper downloadHelper;
    private SharedPreferences preferences;
    private TextView statusTextView, serverTitleTextView, descriptionTextView, createdAtTextView, ownersTextView, serverVersionTextView, appBuildVersionTextView;
    private Button updateGameButton;
    private LinearLayout ownersLayout, serverLinksLayout;
    private GradientDrawable statustextbackground;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);
        
        // Initialize Home/Game Status views
        statusTextView = view.findViewById(R.id.statusTextView);
        updateGameButton = view.findViewById(R.id.updateGameButton);
        statustextbackground = (GradientDrawable) statusTextView.getBackground();

        // Initialize Info views
        serverTitleTextView = view.findViewById(R.id.infoServerTitle);
        descriptionTextView = view.findViewById(R.id.infoDescription);
        createdAtTextView = view.findViewById(R.id.infoCreatedAt);
        ownersTextView = view.findViewById(R.id.infoOwnersTitle);
        serverVersionTextView = view.findViewById(R.id.infoServerVersion);
        appBuildVersionTextView = view.findViewById(R.id.infoAppBuildVersion);
        ownersLayout = view.findViewById(R.id.infoOwnersContainer);
        serverLinksLayout = view.findViewById(R.id.infoLinksContainer);

        ImageView appLogo = view.findViewById(R.id.appLogo);
        Animation pulse = AnimationUtils.loadAnimation(requireContext(), R.anim.pulse);
        appLogo.startAnimation(pulse);
        
        httpClient = new HttpClient(requireContext());
        infoRepository = new InfoRepository(requireContext());
        logManager = new LogManager(requireContext());
        alertManager = new AlertManager(requireActivity());
        downloadHelper = new DownloadHelper(requireContext()); 
        preferences = requireActivity().getSharedPreferences("GameUpdatePrefs", Context.MODE_PRIVATE);

        // Force gameType to 'lite' so the app always uses lite data without selection
        SharedPreferences apppref = requireActivity().getSharedPreferences("AppSettings", Context.MODE_PRIVATE);
        SharedPreferences.Editor appEditor = apppref.edit();
        appEditor.putString("gameType", "lite");
        appEditor.apply();

        // Load server info
        loadServerInfo();
        
        // Set app build version
        setAppBuildVersion();

        fetchGameFileURLs();

        SharedPreferences.Editor editor = preferences.edit();
        editor.putString("update_status", "checking");
        editor.apply();

    downloadHelper.checkUpdates(
        new DownloadHelper.FileCheckCallback<Boolean>() {
          @Override
          public void onResult(Boolean updateNeeded) {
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
        });

        updateGameStatusText();

        updateGameButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Show confirmation dialog
                new CustomDialog(getActivity())
                        .setTitle("Confirm Update")
                        .setMessage("Are you sure you want to update the game files?")
                        .setPositiveButton("Yes", vi -> {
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
            }
        });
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
                break;

            case "ready_to_play":
                statusTextView.setText("Ready to Play");
                statusTextView.setTextColor(Color.GREEN);
                statustextbackground.setStroke(2, Color.GREEN);
                updateGameButton.setVisibility(View.GONE);
                break;
        }
    }

    private void loadServerInfo() {
        infoRepository.fetchServerInfo(new InfoRepository.DataCallback() {

            @Override
            public void onSuccess(JSONObject data) {
                parseAndDisplayData(data);
            }

            @Override
            public void onFailure(String error) {
                getActivity().runOnUiThread(() -> {
                    descriptionTextView.setText("Failed to load server info.");
                    alertManager.showAlert("Network error. check your internet connection.", AlertManager.AlertType.ERROR);
                });
            }
        });
    }

    private void parseAndDisplayData(JSONObject jsonObject) {
        try {
             // Set server title as "Server Name [Server Version]"
            String serverName = jsonObject.getString("name");
            String serverVersion = jsonObject.getString("serverVersion");
            serverTitleTextView.setText(serverName + " [" + serverVersion + "]");

            // Set description
            descriptionTextView.setText(jsonObject.getString("description"));

            // Set created at
            createdAtTextView.setText("Created At: " + jsonObject.getString("createdAt"));

            // Parse and set owners information
            JSONArray ownersArray = jsonObject.getJSONArray("owners");
            ownersTextView.setText("Owners: ");
            ownersLayout.removeAllViews(); // Clear any previous data
            for (int i = 0; i < ownersArray.length(); i++) {
                JSONObject owner = ownersArray.getJSONObject(i);
                
                 // Create a horizontal LinearLayout for each owner
                LinearLayout ownerLayout = new LinearLayout(getContext());
                ownerLayout.setOrientation(LinearLayout.HORIZONTAL);
                ownerLayout.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
                ownerLayout.setGravity(Gravity.CENTER_VERTICAL);
                ownerLayout.setPadding(0, 0, 0, 10); // Add spacing between each owner entry
                
                // Create a new TextView for the owner's name and username
                TextView ownerNameTextView = new TextView(getContext());
                ownerNameTextView.setText(i+1 +". " + owner.getString("name") + 
                                        " (" + owner.getString("username") + ")");
                ownerNameTextView.setTextSize(14);
                ownerNameTextView.setTextColor(Color.WHITE);
                ownerNameTextView.setTypeface(null, Typeface.BOLD);  // Set text style to bold
                ownerLayout.addView(ownerNameTextView);

                // Create clickable icons for each social media link
                createSocialIcon("GitHub", owner.getString("github"), R.drawable.ic_github_white, ownerLayout);
                createSocialIcon("Website", owner.getString("website"), R.drawable.ic_website_white, ownerLayout);
                createSocialIcon("Instagram", owner.getString("instagram"), R.drawable.ic_instagram_white, ownerLayout);

                // Add the owner layout to the parent ownersLayout
                ownersLayout.addView(ownerLayout);
            }

            // Set server version
            serverVersionTextView.setText("Server Version: " + jsonObject.getString("serverVersion"));

            // Parse and set links
            JSONObject linksObject = jsonObject.getJSONObject("links");
            TextView infoLinksTitle = new TextView(getContext());
            infoLinksTitle.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
            infoLinksTitle.setTextSize(16);
            infoLinksTitle.setPadding(8, 8, 8, 8);  // Top padding to match marginTop
            infoLinksTitle.setText("Contact Us: ");  // Set initial text
            infoLinksTitle.setTextColor(Color.WHITE);
            infoLinksTitle.setTypeface(null, Typeface.BOLD);  // Set text style to bold
            serverLinksLayout.removeAllViews(); // Clear previous links
            serverLinksLayout.addView(infoLinksTitle);
            createSocialIcon("Discord", linksObject.getString("discord"), R.drawable.ic_discord_white, serverLinksLayout);
            createSocialIcon("Instagram", linksObject.getString("instagram"), R.drawable.ic_instagram_white, serverLinksLayout);
            createSocialIcon("WhatsApp", linksObject.getString("whatsapp"), R.drawable.ic_whatsapp_white, serverLinksLayout);
            createSocialIcon("YouTube", linksObject.getString("youtube"), R.drawable.ic_youtube_white, serverLinksLayout);

        } catch (JSONException e) {
            e.printStackTrace();
            getActivity().runOnUiThread(() -> descriptionTextView.setText("Error parsing server info"));
        }
    }

    private void createSocialIcon(String platform, String url, int iconRes, ViewGroup parentLayout) {
        ImageView iconView = new ImageView(getContext());
        iconView.setImageResource(iconRes);
        iconView.setLayoutParams(new LinearLayout.LayoutParams(60, 60)); // Adjust size as needed
        iconView.setPadding(6, 6, 6, 6);
        iconView.setOnClickListener(v -> {
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(browserIntent);
        });
        parentLayout.addView(iconView);
    }

    private void setAppBuildVersion() {
        try {
            PackageManager pm = requireContext().getPackageManager();
            PackageInfo packageInfo = pm.getPackageInfo(requireContext().getPackageName(), 0);
            String versionName = packageInfo.versionName;
            appBuildVersionTextView.setText("Version: v"+versionName);
        } catch (PackageManager.NameNotFoundException e) {
            appBuildVersionTextView.setText("Version: unknown");
        }
    }

    private void fetchGameFileURLs() {
        httpClient.fetchData(
            "mobile/update_new.json",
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