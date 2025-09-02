package com.newcityrp.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.common.primitives.Ints;

import java.io.File;

public class SettingsFragment extends Fragment {

    private SharedPreferences preferences;
    private UtilManager utilManager;
    private LogManager logManager;

    private static final String PREF_DEBUG_MODE = "debug_mode_enabled";

    private final int[] fpsValues = {30, 60, 90};
    private final int[] chatStringValues = {5, 10, 15};
    private final String[] chatLabels = {"Few", "Normal", "Many"};

    private boolean isDebugEnabled = false;
    private Handler animationHandler;

    // Animation variables
    private static final long ANIMATION_DURATION = 300;
    private static final long STAGGER_DELAY = 50;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        initializeComponents(view);
        setupSettings(view);

        return view;
    }

    private void initializeComponents(View view) {
        preferences = requireActivity().getSharedPreferences("AppSettings", Context.MODE_PRIVATE);
        utilManager = new UtilManager(requireActivity());
        logManager = LogManager.getInstance(requireContext());
        animationHandler = new Handler(Looper.getMainLooper());

        isDebugEnabled = preferences.getBoolean(PREF_DEBUG_MODE, false);
    }

    private void setupSettings(View view) {
        // Setup toggles
        setupToggle(view, R.id.toggleAutoaim, "autoaim", true);
        setupToggle(view, R.id.toggleTimestamp, "timestamp", false);
        setupToggle(view, R.id.toggleDisplayFPS, "displayfps", true);
        setupToggle(view, R.id.toggleVoiceChat, "voicechat", false);
        setupToggle(view, R.id.toggleAndroidKeyBoard, "androidkeyboard", true);

        // Setup seek bars
        setupSeekBar(view, R.id.seekBarFpsLimit, R.id.seekBarFpsLimitValue, "fpsLimit", fpsValues);
        setupSeekBar(view, R.id.seekBarChatStrings, R.id.seekBarChatStringsValue, "chatStrings", chatStringValues);

        // Setup other components
        setupGameTypeDisplay(view);
        setupDeleteButton(view);
        setupExportLogs(view);
        setupDebugMode(view);
    }

    private void setupToggle(View view, int toggleId, String key, Boolean defValue) {
        SwitchMaterial toggle = view.findViewById(toggleId);
        boolean isEnabled = preferences.getBoolean(key, defValue);
        toggle.setChecked(isEnabled);

        toggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
            preferences.edit().putBoolean(key, isChecked).apply();

            // Add haptic feedback
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                buttonView.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK);
            }
        });
    }

    private void setupSeekBar(View view, int seekBarId, int seekBarTextId, String key, int[] values) {
        SeekBar seekBar = view.findViewById(seekBarId);
        TextView seekBarText = view.findViewById(seekBarTextId);
        int savedValue = preferences.getInt(key, values[0]);
        int progress = Ints.indexOf(values, savedValue);
        seekBar.setProgress(progress);
        seekBarText.setText(String.valueOf(savedValue));

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                preferences.edit().putInt(key, values[progress]).apply();
                seekBarText.setText(String.valueOf(values[progress]));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void setupGameTypeDisplay(View view) {
        TextView gameTypeTextView = view.findViewById(R.id.textGameType);
        String gameType = preferences.getString("gameType", "---");
        gameTypeTextView.setText("Game Type: " + gameType);
    }

    private void setupDeleteButton(View view) {
        MaterialButton deleteButton = view.findViewById(R.id.buttonDeleteFiles);
        deleteButton.setOnClickListener(v -> {
            // Animate button press
            v.animate()
                    .scaleX(0.95f)
                    .scaleY(0.95f)
                    .setDuration(100)
                    .withEndAction(() -> {
                        v.animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(200)
                                .setInterpolator(new OvershootInterpolator(0.2f))
                                .start();
                        showDeleteConfirmationDialog();
                    })
                    .start();
        });
    }

    private void setupExportLogs(View view) {
        MaterialCardView layoutExportLogs = view.findViewById(R.id.layoutExportLogs);
        layoutExportLogs.setVisibility(isDebugEnabled ? View.VISIBLE : View.GONE);

        MaterialButton exportButton = view.findViewById(R.id.buttonExportLogs);
        exportButton.setOnClickListener(v -> {
            // Animate button press
            v.animate()
                    .scaleX(0.95f)
                    .scaleY(0.95f)
                    .setDuration(100)
                    .withEndAction(() -> {
                        v.animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(200)
                                .setInterpolator(new OvershootInterpolator(0.2f))
                                .withEndAction(this::exportLogs)
                                .start();
                    })
                    .start();
        });
    }

    private void exportLogs() {
        Uri logsUri = logManager.exportLogs();
        if (logsUri != null) {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("application/zip");
            shareIntent.putExtra(Intent.EXTRA_STREAM, logsUri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(shareIntent, "Share Logs"));
        } else {
            showAnimatedToast("Failed to export logs");
        }
    }

    private void setupDebugMode(View view) {
        TextView textSettingsTitle = view.findViewById(R.id.textSettingsTitle);
        MaterialCardView layoutExportLogs = view.findViewById(R.id.layoutExportLogs);

        textSettingsTitle.setOnLongClickListener(v -> {
            boolean newState = !isDebugEnabled;
            preferences.edit().putBoolean(PREF_DEBUG_MODE, newState).apply();

            // Animate debug mode toggle
            if (newState) {
                layoutExportLogs.setVisibility(View.VISIBLE);
                layoutExportLogs.setAlpha(0f);
                layoutExportLogs.setTranslationY(50f);
                layoutExportLogs.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(ANIMATION_DURATION)
                        .setInterpolator(new OvershootInterpolator(0.5f))
                        .start();
            } else {
                layoutExportLogs.animate()
                        .alpha(0f)
                        .translationY(-50f)
                        .setDuration(ANIMATION_DURATION)
                        .withEndAction(() -> layoutExportLogs.setVisibility(View.GONE))
                        .start();
            }

            isDebugEnabled = newState;
            showAnimatedToast("Debug mode " + (newState ? "enabled" : "disabled"));
            return true;
        });
    }

    private void showDeleteConfirmationDialog() {
        new CustomDialog(getContext())
                .setTitle("Clear Game Cache")
                .setMessage("Are you sure you want to clear the game cache? This will free up storage space but may require re-downloading some data.")
                .setPositiveButton("Clear", (dialog) -> {
                    // Animate confirmation
                    animateDeleteProcess();
                })
                .setNegativeButton("Cancel", null)
                .setCancelable(false)
                .show();
    }

    private void animateDeleteProcess() {
        MaterialCardView dataCard = getView().findViewById(R.id.cardDataManagement);
        MaterialButton deleteButton = getView().findViewById(R.id.buttonDeleteFiles);

        // Show loading state
        deleteButton.setText("Clearing...");
        deleteButton.setEnabled(false);

        // Pulse animation during deletion
        ValueAnimator pulseAnimator = ValueAnimator.ofFloat(1f, 1.05f, 1f);
        pulseAnimator.setDuration(1000);
        pulseAnimator.setRepeatCount(2);
        pulseAnimator.addUpdateListener(animation -> {
            float scale = (float) animation.getAnimatedValue();
            if (dataCard != null) {
                dataCard.setScaleX(scale);
                dataCard.setScaleY(scale);
            }
        });
        pulseAnimator.start();

        // Simulate deletion process with delay
        animationHandler.postDelayed(() -> {
            deleteGameFiles();
            deleteButton.setText("Clear Game Cache");
            deleteButton.setEnabled(true);
        }, 2500);
    }

    private void deleteGameFiles() {
        File filesDir = requireContext().getExternalFilesDir(null);
        if (filesDir == null) {
            showAnimatedToast("External storage not available. Cannot delete files.");
            return;
        }

        File gameFilesDir = new File(filesDir, "");

        if (deleteDirectory(gameFilesDir)) {
            showAnimatedToast("Game cache cleared successfully.");

            // Remove game type from preferences
             SharedPreferences.Editor editor = preferences.edit();
             editor.remove("gameType");
             editor.apply();

            // Animate success state
            MaterialCardView dataCard = getView().findViewById(R.id.cardDataManagement);
            if (dataCard != null) {
                // Flash green briefly
                ValueAnimator successAnimator = ValueAnimator.ofArgb(0xFF404040, 0xFF4CAF50, 0xFF404040);
                successAnimator.setDuration(800);
                successAnimator.addUpdateListener(animation -> {
                    int color = (int) animation.getAnimatedValue();
                    dataCard.setCardBackgroundColor(color);
                });
                successAnimator.start();
            }

            utilManager.launchMainActivityFreshly(requireActivity());
        } else {
            showAnimatedToast("Failed to clear game cache.");
        }
    }

    private boolean deleteDirectory(File dir) {
        if (dir != null && dir.isDirectory()) {
            String[] children = dir.list();
            if (children != null) {
                for (String child : children) {
                    boolean success = deleteDirectory(new File(dir, child));
                    if (!success) {
                        return false;
                    }
                }
            }
        }
        return dir != null && dir.delete();
    }

    private void showAnimatedToast(String message) {
        Toast toast = Toast.makeText(getContext(), message, Toast.LENGTH_SHORT);
        toast.show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (animationHandler != null) {
            animationHandler.removeCallbacksAndMessages(null);
        }
    }
}