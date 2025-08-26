package com.newcityrp.launcher;

import android.app.Activity;
import android.content.Context;
import android.text.Editable;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.view.ViewGroup;

import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.graphics.Insets;

import com.joom.paranoid.Obfuscate;

import java.util.ArrayList;

@Obfuscate
public class CustomKeyboard {

    public interface InputListener {
        void OnInputEnd(String str);
    }

    private LinearLayout mInputLayout = null;
    private EditText mInputEt = null;

    private Button mButtonSlash = null;
    private Button mButtonHistoryNext = null;
    private Button mButtonHistoryPrev = null;

    private final Activity mContext;
    private boolean mIsShowing = false;

    private String mSavedInput = null;

    private final int mMaxHistory = 20;
    private final ArrayList<String> mInputHistory;
    private int mCurrentHistoryMessage = 0;

    private Runnable mAnimTask = null;

    // optional external listener (preferred)
    private InputListener mInputListener = null;

    public boolean IsShowing() {
        return mIsShowing;
    }

    public CustomKeyboard(Activity act) {
        mContext = act;

        // Inflate layout (make sure R.layout.layout_keyboard exists)
        ConstraintLayout layout = (ConstraintLayout) act.getLayoutInflater().inflate(R.layout.layout_keyboard, null);
        act.addContentView(layout, new ConstraintLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Find views
        mInputLayout = layout.findViewById(R.id.main_input);
        mInputEt = layout.findViewById(R.id.main_et_input);
        mButtonSlash = layout.findViewById(R.id.main_but_input_slash);
        mButtonHistoryPrev = layout.findViewById(R.id.main_but_input_prev);
        mButtonHistoryNext = layout.findViewById(R.id.main_but_input_next);

        // Ensure starting state
        if (mInputLayout != null) {
            mInputLayout.setVisibility(View.GONE);
            mInputLayout.setTranslationY(0f);
        }

        mInputHistory = new ArrayList<>();

        // Slash button
        if (mButtonSlash != null && mInputEt != null) {
            mButtonSlash.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    int pos = Math.max(0, mInputEt.getSelectionStart());
                    mInputEt.getText().insert(pos, "/");
                }
            });
        }

        // Prev history
        if (mButtonHistoryPrev != null) {
            mButtonHistoryPrev.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    if (mInputHistory.isEmpty()) {
                        mInputEt.setText("");
                        mCurrentHistoryMessage = 0;
                        return;
                    }

                    mCurrentHistoryMessage--;
                    if (mCurrentHistoryMessage < 0) mCurrentHistoryMessage = 0;

                    if (mCurrentHistoryMessage == 0) {
                        mInputEt.setText("");
                        mInputEt.setSelection(0);
                        return;
                    }

                    int idx = mCurrentHistoryMessage - 1;
                    if (idx >= 0 && idx < mInputHistory.size()) {
                        mInputEt.setText(mInputHistory.get(idx));
                        mInputEt.setSelection(mInputEt.getText().length());
                    }
                }
            });
        }

        // Next history
        if (mButtonHistoryNext != null) {
            mButtonHistoryNext.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    if (mInputHistory.isEmpty()) return;

                    mCurrentHistoryMessage++;
                    if (mCurrentHistoryMessage - 1 >= mInputHistory.size()) {
                        mCurrentHistoryMessage = mInputHistory.size();
                    }

                    if (mCurrentHistoryMessage <= 0) return;

                    int idx = mCurrentHistoryMessage - 1;
                    if (idx >= 0 && idx < mInputHistory.size()) {
                        mInputEt.setText(mInputHistory.get(idx));
                        mInputEt.setSelection(mInputEt.getText().length());
                    }
                }
            });
        }

        // Editor action (Done/Next/Send)
        if (mInputEt != null) {
            mInputEt.setOnEditorActionListener(new TextView.OnEditorActionListener() {
                @Override
                public boolean onEditorAction(TextView textView, int actionId, KeyEvent keyEvent) {
                    if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_NEXT
                            || actionId == EditorInfo.IME_ACTION_SEND || (keyEvent != null && keyEvent.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {

                        Editable editableText = mInputEt.getText();
                        if (editableText != null) {
                            String str = editableText.toString();
                            mInputEt.setText("");
                            OnInputEnd(str);
                        }
                        return true;
                    }
                    return false;
                }
            });

            // Optional: intercept physical Enter key too
            mInputEt.setOnKeyListener(new View.OnKeyListener() {
                @Override
                public boolean onKey(View v, int keyCode, KeyEvent event) {
                    if (event.getAction() == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_ENTER) {
                        Editable editableText = mInputEt.getText();
                        if (editableText != null) {
                            String str = editableText.toString();
                            mInputEt.setText("");
                            OnInputEnd(str);
                            return true;
                        }
                    }
                    return false;
                }
            });
        }

        // IMPORTANT: Listen for window insets (IME) on the whole inflated layout.
        // This makes the keyboard bar automatically move above the soft keyboard.
        ViewCompat.setOnApplyWindowInsetsListener(layout, (v, insets) -> {
            try {
                Insets imeInsets = insets.getInsets(WindowInsetsCompat.Type.ime());
                Insets sysInsets = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                // prefer IME bottom if visible, else fallback to systemBars bottom (navigation bar)
                int bottom = imeInsets.bottom > 0 ? imeInsets.bottom : sysInsets.bottom;
                // call our height handler (translation)
                onHeightChanged(bottom);
            } catch (Throwable t) {
                // swallow any unexpected errors to avoid crashing the host activity
            }
            return insets;
        });

        // Make sure to request insets so listener runs right away
        ViewCompat.requestApplyInsets(layout);

        HideInputLayout();
    }

    /**
     * Called when IME height changes; translation approach keeps ConstraintLayout params intact
     *
     * @param height pixels of IME height (0 when hidden)
     */
    public void onHeightChanged(int height) {
        if (mInputLayout == null) return;

        // translate up by height (negative translationY moves view upward)
        float target = (height > 0) ? -height : 0f;
        mInputLayout.animate().translationY(target).setDuration(160).start();

        if(height == 0) {
            HideInputLayout();
        }
    }

    public void ShowInputLayout() {
        mIsShowing = true;

        if (mInputLayout == null || mInputEt == null) return;

        // Prepare for showing
        mInputLayout.setVisibility(View.INVISIBLE);

        mInputEt.requestFocus();
        InputMethodManager imm = (InputMethodManager) mContext.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.showSoftInput(mInputEt, InputMethodManager.SHOW_IMPLICIT);

        if (mAnimTask != null) {
            mInputLayout.removeCallbacks(mAnimTask);
            mAnimTask = null;
        }

        mAnimTask = new Runnable() {
            @Override
            public void run() {
                mInputLayout.setVisibility(View.VISIBLE);
                mInputEt.requestFocus();
            }
        };

        mInputLayout.postDelayed(mAnimTask, 60);

        mCurrentHistoryMessage = 0;

        if (mSavedInput != null) {
            mInputEt.setText(mSavedInput);
            mInputEt.setSelection(mInputEt.getText().length());
        }
    }

    public void HideInputLayout() {

        mCurrentHistoryMessage = 0;

        if (mInputEt != null && mInputEt.getEditableText() != null) {
            mSavedInput = mInputEt.getEditableText().toString();
        }

        if (mAnimTask != null) {
            mInputLayout.removeCallbacks(mAnimTask);
            mAnimTask = null;
        }

        // hide soft keyboard
        if (mContext.getCurrentFocus() != null) {
            InputMethodManager inputMethodManager = (InputMethodManager) mContext.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (inputMethodManager != null) {
                inputMethodManager.hideSoftInputFromWindow(mContext.getCurrentFocus().getWindowToken(), 0);
            }
        }

        if (mInputLayout != null) {
            mInputLayout.setVisibility(View.GONE);
            // reset translation so next show appears in correct place
            mInputLayout.animate().translationY(0f).setDuration(120).start();
        }

        mIsShowing = false;
    }

    private void OnInputEnd(String str) {
        if (str == null) return;

        str = str.trim();
        if (str.length() == 0) return;

        // push to history (most-recent at index 0)
        if (mInputHistory.size() >= mMaxHistory) {
            // remove last
            mInputHistory.remove(mInputHistory.size() - 1);
        }
        mInputHistory.add(0, str);
        mCurrentHistoryMessage = 0;

        // notify listener if registered
        if (mInputListener != null) {
            mInputListener.OnInputEnd(str);
            return;
        }

        // fallback: activity implements InputListener
        try {
            InputListener listener = (InputListener) mContext;
            listener.OnInputEnd(str);
        } catch (ClassCastException ex) {
            // not implemented — silently ignore or log if you want
        }
    }

    /**
     * Optionally register an InputListener so the activity doesn't have to implement the interface.
     */
    public void setInputListener(InputListener listener) {
        this.mInputListener = listener;
    }
}
