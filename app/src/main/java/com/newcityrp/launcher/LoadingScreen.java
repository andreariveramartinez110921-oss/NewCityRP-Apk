package com.newcityrp.launcher;

import android.animation.ObjectAnimator;
import android.app.Activity;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.os.Handler;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.constraintlayout.widget.ConstraintLayout;

import com.facebook.shimmer.ShimmerFrameLayout;
import com.joom.paranoid.Obfuscate;

@Obfuscate
public class LoadingScreen {

    private final Activity activity;
    UtilManager utilManager;
    private final ConstraintLayout mainLayout;
    private final Handler handler = new Handler();
    private Runnable loadingDotsRunnable;
    private int dotCount = 0;

    // animator for pulsing progress bar
    private ObjectAnimator pulseAnimator;

    public LoadingScreen(Activity activity) {
        this.activity = activity;
        utilManager = new UtilManager(activity);

        mainLayout = (ConstraintLayout) activity.getLayoutInflater().inflate(R.layout.loadingscreen, null);
        activity.addContentView(mainLayout, new ConstraintLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // views
        ShimmerFrameLayout shimmerLayout = mainLayout.findViewById(R.id.shimmerLayout);
        TextView loadingText = mainLayout.findViewById(R.id.loadingText);
        ProgressBar progressBar = mainLayout.findViewById(R.id.progressBar2);
        TextView versionInfo = mainLayout.findViewById(R.id.versionInfo);
        ImageView logo = mainLayout.findViewById(R.id.imageView3);

        // start shimmer
        if (shimmerLayout != null) shimmerLayout.startShimmer();

        // set progress drawable color fallback (already set in XML)
        if (progressBar != null) {
            try {
                progressBar.getProgressDrawable().setColorFilter(Color.parseColor("#E53935"), PorterDuff.Mode.SRC_IN);
            } catch (Exception ignored) { }
        }

        // Set version text using UtilManager.getAppVersion()
        try {
            String ver = utilManager.getAppVersion();
            if (versionInfo != null) {
                if (ver == null || ver.isEmpty()) {
                    versionInfo.setText("v1.0");
                } else {
                    // prefix v if not already
                    if (!ver.toLowerCase().startsWith("v")) {
                        versionInfo.setText("v" + ver);
                    } else {
                        versionInfo.setText(ver);
                    }
                }
            }
        } catch (Exception e) {
            // fallback if anything goes wrong
            if (versionInfo != null) versionInfo.setText("v1.0");
        }

        // logo pop animation
        if (logo != null) {
            Animation pop = AnimationUtils.loadAnimation(activity, R.anim.logo_pop);
            logo.startAnimation(pop);
        }

        // animated loading dots
        loadingDotsRunnable = new Runnable() {
            @Override
            public void run() {
                if (loadingText != null) {
                    StringBuilder dots = new StringBuilder();
                    for (int i = 0; i < dotCount; i++) dots.append(".");
                    loadingText.setText("Connecting" + dots);
                }
                dotCount = (dotCount + 1) % 4; // 0..3
                handler.postDelayed(this, 500);
            }
        };
        handler.post(loadingDotsRunnable);

        // progress bar pulse animator (subtle vertical scale)
        if (progressBar != null) {
            pulseAnimator = ObjectAnimator.ofFloat(progressBar, "scaleY", 1.0f, 1.06f, 1.0f);
            pulseAnimator.setDuration(1200);
            pulseAnimator.setRepeatCount(ObjectAnimator.INFINITE);
            pulseAnimator.start();
        }
    }

    public void hide() {
        // stop shimmer
        ShimmerFrameLayout shimmerLayout = mainLayout.findViewById(R.id.shimmerLayout);
        if (shimmerLayout != null) shimmerLayout.stopShimmer();

        // stop loading dots
        if (loadingDotsRunnable != null) handler.removeCallbacks(loadingDotsRunnable);

        // stop pulse animator
        if (pulseAnimator != null && pulseAnimator.isRunning()) pulseAnimator.cancel();

        // hide layout
        mainLayout.setVisibility(View.INVISIBLE);
    }
}
