package com.newcityrp.launcher;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;

public class CustomDialog {

    private final Dialog dialog;
    private final TextView titleView;
    private final TextView messageView;
    private final MaterialButton positiveButton;
    private final MaterialButton negativeButton;

    public CustomDialog(Context context) {
        dialog = new Dialog(context);

        // Use custom layout
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_confirm, null);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(view);

        // Transparent background for glass effect
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        // Grab references
        titleView = view.findViewById(R.id.dialogTitle);
        messageView = view.findViewById(R.id.dialogMessage);
        positiveButton = view.findViewById(R.id.dialogPositiveButton);
        negativeButton = view.findViewById(R.id.dialogNegativeButton);

        // Default dismiss behavior
        positiveButton.setOnClickListener(v -> dismiss());
        negativeButton.setOnClickListener(v -> dismiss());
    }

    public CustomDialog setTitle(String title) {
        titleView.setText(title);
        return this;
    }

    public CustomDialog setCancelable(boolean cancelable) {
        dialog.setCancelable(cancelable);
        return this;
    }

    public CustomDialog setMessage(String message) {
        messageView.setText(message);
        return this;
    }

    public CustomDialog setPositiveButton(String text, View.OnClickListener listener) {
        positiveButton.setText(text);
        positiveButton.setOnClickListener(v -> {
            if (listener != null) listener.onClick(v);
            dismiss();
        });
        positiveButton.setVisibility(View.VISIBLE);
        return this;
    }

    public CustomDialog setOnDismissListener(Dialog.OnDismissListener listener) {
        dialog.setOnDismissListener(listener);
        return this;
    }

    public CustomDialog setNegativeButton(String text, View.OnClickListener listener) {
        negativeButton.setText(text);
        negativeButton.setOnClickListener(v -> {
            if (listener != null) listener.onClick(v);
            dismiss();
        });
        negativeButton.setVisibility(View.VISIBLE);
        return this;
    }

    public void show() {
        dialog.show();
    }

    public void dismiss() {
        dialog.dismiss();
    }

    public boolean isShowing() {
        return dialog.isShowing();
    }
}
