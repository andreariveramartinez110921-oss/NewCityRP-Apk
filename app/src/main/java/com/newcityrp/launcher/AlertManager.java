package com.newcityrp.launcher;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.GestureDetector;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.ImageView;

import androidx.cardview.widget.CardView;

import com.joom.paranoid.Obfuscate;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

@Obfuscate
public class AlertManager {
    private final Activity activity;
    private final Queue<Alert> alertQueue = new LinkedList<>();
    private final List<View> activeAlerts = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());

    // Animation constants
    private static final long SHOW_DURATION = 400;
    private static final long HIDE_DURATION = 300;
    private static final long STACK_ANIMATION_DELAY = 100;
    private static final long AUTO_DISMISS_DELAY = 4000;
    private static final int MAX_VISIBLE_ALERTS = 3;
    private static final float STACK_SCALE_FACTOR = 0.95f;
    private static final float STACK_TRANSLATION_Y = 8f;

    public AlertManager(Activity activity) {
        this.activity = activity;
    }

    public enum AlertType {
        ERROR,
        INFO,
        SUCCESS
    }

    public void showAlert(String message, AlertType type) {
        Alert alert = new Alert(message, type);
        alertQueue.offer(alert);
        processAlertQueue();
    }

    private void processAlertQueue() {
        if (alertQueue.isEmpty()) return;

        // Limit visible alerts to prevent screen overflow
        if (activeAlerts.size() >= MAX_VISIBLE_ALERTS) {
            // Remove oldest alert to make room
            dismissOldestAlert();
        }

        Alert alert = alertQueue.poll();
        displayAlert(alert);
    }

    private void displayAlert(Alert alert) {
        View alertView = LayoutInflater.from(activity).inflate(R.layout.custom_alert_view, null);

        setupAlertContent(alertView, alert);
        setupAlertInteractions(alertView);

        // Add to container
        ViewGroup container = activity.findViewById(android.R.id.content);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = getTopMarginForPosition(activeAlerts.size());

        container.addView(alertView, params);
        activeAlerts.add(alertView);

        // Animate existing alerts down to make room
        animateStackDown();

        // Animate new alert in
        animateAlertIn(alertView);

        // Setup auto-dismiss
        setupAutoDismiss(alertView);

        // Process next alert in queue
        handler.postDelayed(this::processAlertQueue, STACK_ANIMATION_DELAY);
    }

    private void setupAlertContent(View alertView, Alert alert) {
        TextView alertText = alertView.findViewById(R.id.alert_text);
        ImageView alertIcon = alertView.findViewById(R.id.alert_icon);
        CardView iconBackground = alertView.findViewById(R.id.icon_background);
        View progressIndicator = alertView.findViewById(R.id.progress_indicator);

        alertText.setText(alert.message);

        // Modern color scheme with glassmorphism effect
        switch (alert.type) {
            case ERROR:
                alertView.setBackgroundColor(Color.parseColor("#F0FF5252")); // Semi-transparent red
                alertText.setTextColor(Color.parseColor("#C62828"));
                iconBackground.setCardBackgroundColor(Color.parseColor("#FF5252"));
                alertIcon.setImageResource(R.drawable.ic_error);
                progressIndicator.setBackgroundColor(Color.parseColor("#FF5252"));
                break;
            case INFO:
                alertView.setBackgroundColor(Color.parseColor("#F02196F3")); // Semi-transparent blue
                alertText.setTextColor(Color.parseColor("#1565C0"));
                iconBackground.setCardBackgroundColor(Color.parseColor("#2196F3"));
                alertIcon.setImageResource(R.drawable.ic_info);
                progressIndicator.setBackgroundColor(Color.parseColor("#2196F3"));
                break;
            case SUCCESS:
                alertView.setBackgroundColor(Color.parseColor("#F04CAF50")); // Semi-transparent green
                alertText.setTextColor(Color.parseColor("#2E7D32"));
                iconBackground.setCardBackgroundColor(Color.parseColor("#4CAF50"));
                alertIcon.setImageResource(R.drawable.ic_success);
                progressIndicator.setBackgroundColor(Color.parseColor("#4CAF50"));
                break;
        }

        alertIcon.setColorFilter(Color.WHITE);
    }

    private void setupAlertInteractions(View alertView) {
        GestureDetector gestureDetector = new GestureDetector(activity, new SwipeGestureListener(alertView));

        alertView.setOnTouchListener((v, event) -> {
            gestureDetector.onTouchEvent(event);
            return true;
        });

        // Dismiss button
        ImageView dismissButton = alertView.findViewById(R.id.dismiss_button);
        dismissButton.setOnClickListener(v -> dismissAlert(alertView, true));

        // Tap to dismiss
        alertView.setOnClickListener(v -> dismissAlert(alertView, true));
    }

    private void setupAutoDismiss(View alertView) {
        View progressIndicator = alertView.findViewById(R.id.progress_indicator);

        // Animate progress bar
        ValueAnimator progressAnimator = ValueAnimator.ofFloat(1f, 0f);
        progressAnimator.setDuration(AUTO_DISMISS_DELAY);
        progressAnimator.setInterpolator(new DecelerateInterpolator());
        progressAnimator.addUpdateListener(animation -> {
            float progress = (float) animation.getAnimatedValue();
            ViewGroup.LayoutParams params = progressIndicator.getLayoutParams();
            params.width = (int) (alertView.getWidth() * progress);
            progressIndicator.setLayoutParams(params);
        });

        progressAnimator.start();

        // Auto dismiss after delay
        handler.postDelayed(() -> dismissAlert(alertView, false), AUTO_DISMISS_DELAY);
    }

    private void animateAlertIn(View alertView) {
        // Initial state: off-screen top, scaled down, transparent
        alertView.setTranslationY(-200f);
        alertView.setScaleX(0.8f);
        alertView.setScaleY(0.8f);
        alertView.setAlpha(0f);
        alertView.setRotation(-5f);

        // Create sophisticated entrance animation
        AnimatorSet animatorSet = new AnimatorSet();

        ObjectAnimator translateY = ObjectAnimator.ofFloat(alertView, "translationY", -200f, 0f);
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(alertView, "scaleX", 0.8f, 1.05f, 1f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(alertView, "scaleY", 0.8f, 1.05f, 1f);
        ObjectAnimator alpha = ObjectAnimator.ofFloat(alertView, "alpha", 0f, 1f);
        ObjectAnimator rotation = ObjectAnimator.ofFloat(alertView, "rotation", -5f, 2f, 0f);

        animatorSet.playTogether(translateY, scaleX, scaleY, alpha, rotation);
        animatorSet.setDuration(SHOW_DURATION);
        animatorSet.setInterpolator(new OvershootInterpolator(0.6f));

        // Add icon pulse animation
        CardView iconBackground = alertView.findViewById(R.id.icon_background);
        ObjectAnimator iconPulse = ObjectAnimator.ofFloat(iconBackground, "scaleX", 1f, 1.2f, 1f);
        ObjectAnimator iconPulseY = ObjectAnimator.ofFloat(iconBackground, "scaleY", 1f, 1.2f, 1f);
        AnimatorSet iconAnimator = new AnimatorSet();
        iconAnimator.playTogether(iconPulse, iconPulseY);
        iconAnimator.setDuration(600);
        iconAnimator.setStartDelay(200);
        iconAnimator.setInterpolator(new AccelerateDecelerateInterpolator());

        animatorSet.start();
        iconAnimator.start();
    }

    private void animateStackDown() {
        for (int i = 0; i < activeAlerts.size(); i++) {
            View alert = activeAlerts.get(i);
            float targetScale = (float) Math.pow(STACK_SCALE_FACTOR, i + 1);
            float targetTranslationY = (i + 1) * STACK_TRANSLATION_Y;
            float targetAlpha = Math.max(0.3f, 1f - (i * 0.15f));

            alert.animate()
                    .scaleX(targetScale)
                    .scaleY(targetScale)
                    .translationY(targetTranslationY)
                    .alpha(targetAlpha)
                    .setDuration(200)
                    .setInterpolator(new AccelerateDecelerateInterpolator())
                    .start();
        }
    }

    private void dismissAlert(View alertView, boolean isUserDismissed) {
        if (!activeAlerts.contains(alertView)) return;

        activeAlerts.remove(alertView);

        // Choose animation based on dismiss type
        if (isUserDismissed) {
            animateUserDismiss(alertView);
        } else {
            animateAutoDismiss(alertView);
        }

        // Rearrange remaining alerts
        rearrangeRemainingAlerts();

        // Process next alert in queue
        handler.postDelayed(this::processAlertQueue, 200);
    }

    private void animateUserDismiss(View alertView) {
        AnimatorSet dismissSet = new AnimatorSet();

        ObjectAnimator slideOut = ObjectAnimator.ofFloat(alertView, "translationX", 0f, alertView.getWidth());
        ObjectAnimator fadeOut = ObjectAnimator.ofFloat(alertView, "alpha", 1f, 0f);
        ObjectAnimator scaleDown = ObjectAnimator.ofFloat(alertView, "scaleY", 1f, 0.8f);
        ObjectAnimator rotate = ObjectAnimator.ofFloat(alertView, "rotation", 0f, 15f);

        dismissSet.playTogether(slideOut, fadeOut, scaleDown, rotate);
        dismissSet.setDuration(HIDE_DURATION);
        dismissSet.setInterpolator(new AccelerateDecelerateInterpolator());

        dismissSet.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                removeAlertFromContainer(alertView);
            }
        });

        dismissSet.start();
    }

    private void animateAutoDismiss(View alertView) {
        AnimatorSet dismissSet = new AnimatorSet();

        ObjectAnimator slideUp = ObjectAnimator.ofFloat(alertView, "translationY", 0f, -alertView.getHeight());
        ObjectAnimator fadeOut = ObjectAnimator.ofFloat(alertView, "alpha", 1f, 0f);
        ObjectAnimator scaleDown = ObjectAnimator.ofFloat(alertView, "scaleX", 1f, 0.9f);

        dismissSet.playTogether(slideUp, fadeOut, scaleDown);
        dismissSet.setDuration(HIDE_DURATION);
        dismissSet.setInterpolator(new AccelerateDecelerateInterpolator());

        dismissSet.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                removeAlertFromContainer(alertView);
            }
        });

        dismissSet.start();
    }

    private void rearrangeRemainingAlerts() {
        for (int i = 0; i < activeAlerts.size(); i++) {
            View alert = activeAlerts.get(i);
            float targetScale = (float) Math.pow(STACK_SCALE_FACTOR, i);
            float targetTranslationY = i * STACK_TRANSLATION_Y;
            float targetAlpha = Math.max(0.7f, 1f - (i * 0.1f));

            // Update layout params for new position
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) alert.getLayoutParams();
            params.topMargin = getTopMarginForPosition(i);
            alert.setLayoutParams(params);

            alert.animate()
                    .scaleX(targetScale)
                    .scaleY(targetScale)
                    .translationY(targetTranslationY)
                    .alpha(targetAlpha)
                    .setDuration(250)
                    .setInterpolator(new OvershootInterpolator(0.3f))
                    .start();
        }
    }

    private void dismissOldestAlert() {
        if (!activeAlerts.isEmpty()) {
            View oldestAlert = activeAlerts.get(activeAlerts.size() - 1);
            dismissAlert(oldestAlert, false);
        }
    }

    private void removeAlertFromContainer(View alertView) {
        ViewGroup container = activity.findViewById(android.R.id.content);
        if (container != null) {
            container.removeView(alertView);
        }
    }

    private int getTopMarginForPosition(int position) {
        // Dynamic top margin based on position in stack
        return 80 + (position * 12); // Status bar + stacking offset
    }

    // Gesture listener for swipe-to-dismiss
    private class SwipeGestureListener extends GestureDetector.SimpleOnGestureListener {
        private final View alertView;
        private static final int SWIPE_THRESHOLD = 100;
        private static final int SWIPE_VELOCITY_THRESHOLD = 100;

        public SwipeGestureListener(View alertView) {
            this.alertView = alertView;
        }

        @Override
        public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
            float diffY = e2.getY() - e1.getY();
            float diffX = e2.getX() - e1.getX();

            // Detect swipe up or horizontal swipe
            if (Math.abs(diffY) > Math.abs(diffX)) {
                if (Math.abs(diffY) > SWIPE_THRESHOLD && Math.abs(velocityY) > SWIPE_VELOCITY_THRESHOLD) {
                    if (diffY < 0) { // Swipe up
                        dismissAlert(alertView, true);
                        return true;
                    }
                }
            } else {
                if (Math.abs(diffX) > SWIPE_THRESHOLD && Math.abs(velocityX) > SWIPE_VELOCITY_THRESHOLD) {
                    // Horizontal swipe (left or right)
                    animateSwipeDismiss(alertView, diffX > 0);
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean onScroll(MotionEvent e1, MotionEvent e2, float distanceX, float distanceY) {
            // Provide visual feedback during scroll
            float diffX = e2.getX() - e1.getX();
            float progress = Math.min(1f, Math.abs(diffX) / alertView.getWidth());

            // Translate the alert and reduce alpha
            alertView.setTranslationX(diffX * 0.3f);
            alertView.setAlpha(1f - (progress * 0.3f));
            alertView.setRotation(diffX * 0.02f);

            return true;
        }
    }

    private void animateSwipeDismiss(View alertView, boolean swipeRight) {
        float targetX = swipeRight ? alertView.getWidth() : -alertView.getWidth();

        AnimatorSet swipeSet = new AnimatorSet();
        ObjectAnimator slideX = ObjectAnimator.ofFloat(alertView, "translationX", alertView.getTranslationX(), targetX);
        ObjectAnimator fadeOut = ObjectAnimator.ofFloat(alertView, "alpha", alertView.getAlpha(), 0f);
        ObjectAnimator rotate = ObjectAnimator.ofFloat(alertView, "rotation", alertView.getRotation(), swipeRight ? 20f : -20f);

        swipeSet.playTogether(slideX, fadeOut, rotate);
        swipeSet.setDuration(250);
        swipeSet.setInterpolator(new AccelerateDecelerateInterpolator());

        swipeSet.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                activeAlerts.remove(alertView);
                removeAlertFromContainer(alertView);
                rearrangeRemainingAlerts();
                handler.postDelayed(() -> processAlertQueue(), 100);
            }
        });

        swipeSet.start();
    }

    // Enhanced alert with additional properties
    private static class Alert {
        String message;
        AlertType type;
        long timestamp;

        Alert(String message, AlertType type) {
            this.message = message;
            this.type = type;
            this.timestamp = System.currentTimeMillis();
        }
    }

    // Public method to clear all alerts (useful for app state changes)
    public void clearAllAlerts() {
        for (View alert : new ArrayList<>(activeAlerts)) {
            dismissAlert(alert, false);
        }
        alertQueue.clear();
    }

    // Method to check if alerts are currently showing
    public boolean hasActiveAlerts() {
        return !activeAlerts.isEmpty();
    }

    // Get count of active alerts
    public int getActiveAlertCount() {
        return activeAlerts.size();
    }
}