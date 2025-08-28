package com.newcityrp.launcher;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import android.content.SharedPreferences;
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

public class HomeFragment extends Fragment {

    private HttpClient httpClient;
    private LogManager logManager;
    private AlertManager alertManager;
    private DownloadHelper downloadHelper;
    private SharedPreferences preferences;
    private TextView statusTextView;
    private Button updateGameButton;
    private GradientDrawable statustextbackground;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);
        statusTextView = view.findViewById(R.id.statusTextView);
        updateGameButton = view.findViewById(R.id.updateGameButton);
        statustextbackground = (GradientDrawable) statusTextView.getBackground();

        ImageView appLogo = view.findViewById(R.id.appLogo);
        Animation pulse = AnimationUtils.loadAnimation(requireContext(), R.anim.pulse);
        appLogo.startAnimation(pulse);
        
        httpClient = new HttpClient(requireContext());
        logManager = new LogManager(requireContext());
        alertManager = new AlertManager(requireActivity());
        downloadHelper = new DownloadHelper(requireContext()); 
        preferences = requireActivity().getSharedPreferences("GameUpdatePrefs", Context.MODE_PRIVATE);

        // Force gameType to 'lite' so the app always uses lite data without selection
        SharedPreferences apppref = requireActivity().getSharedPreferences("AppSettings", Context.MODE_PRIVATE);
        SharedPreferences.Editor appEditor = apppref.edit();
        appEditor.putString("gameType", "lite");
        appEditor.apply();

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