package com.ludo.keyboard;

import android.content.SharedPreferences;
import android.inputmethodservice.InputMethodService;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class LudoIME extends InputMethodService {
    private static final long LETTER_DELAY = 40; // 0.04 second
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable send = this::sendNow;
    private long numberDelay = 400;
    private TextView label;

    @Override
    public View onCreateInputView() {
        numberDelay = prefs().getLong("delay", 400);
        LinearLayout root = column();

        android.widget.ImageView logo = new android.widget.ImageView(this);
        logo.setImageResource(R.drawable.logo);
        logo.setBackgroundColor(0xFFFFFFFF);
        root.addView(logo, new LinearLayout.LayoutParams(-1,
                (int) (90 * getResources().getDisplayMetrics().density)));

        LinearLayout top = row(root);
        key(top, "-", 1, () -> changeDelay(-100));
        label = new TextView(this);
        label.setGravity(android.view.Gravity.CENTER);
        top.addView(label, new LinearLayout.LayoutParams(0, -2, 3));
        key(top, "+", 1, () -> changeDelay(100));
        showDelay();

        for (String keys : new String[]{"1234567890", "qwertyuiop", "asdfghjkl", "zxcvbnm"}) {
            LinearLayout r = row(root);
            for (char c : keys.toCharArray()) {
                key(r, String.valueOf(c), 1, () -> type(c));
            }
        }

        LinearLayout bottom = row(root);
        key(bottom, "space", 3, () -> type(' '));
        key(bottom, "⌫", 1, this::delete);
        return root;
    }

    private void type(char c) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        handler.removeCallbacks(send);
        ic.commitText(String.valueOf(c), 1);
        CharSequence before = ic.getTextBeforeCursor(200, 0);
        boolean digits = before != null && before.toString().matches("[0-9]+");
        handler.postDelayed(send, digits ? numberDelay : LETTER_DELAY);
    }

    private void delete() {
        handler.removeCallbacks(send); // ghalti theek karte waqt send ruk jata hai
        sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
    }

    private void sendNow() {
        InputConnection ic = getCurrentInputConnection();
        EditorInfo info = getCurrentInputEditorInfo();
        if (ic == null || info == null) return;
        int action = info.imeOptions & EditorInfo.IME_MASK_ACTION;
        if (action == EditorInfo.IME_ACTION_SEND || action == EditorInfo.IME_ACTION_GO
                || action == EditorInfo.IME_ACTION_DONE) {
            ic.performEditorAction(action);
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);
        }
    }

    @Override
    public void onFinishInput() {
        handler.removeCallbacks(send);
        super.onFinishInput();
    }

    private void changeDelay(long step) {
        numberDelay = Math.max(100, Math.min(2000, numberDelay + step));
        prefs().edit().putLong("delay", numberDelay).apply();
        showDelay();
    }

    private void showDelay() {
        label.setText("Number rukne ka time: " + (numberDelay / 1000.0) + "s");
    }

    private SharedPreferences prefs() {
        return getSharedPreferences("ludo", MODE_PRIVATE);
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundColor(0xFF202124);
        return l;
    }

    private LinearLayout row(LinearLayout parent) {
        LinearLayout r = new LinearLayout(this);
        parent.addView(r, new LinearLayout.LayoutParams(-1, -2));
        return r;
    }

    private void key(LinearLayout row, String text, float weight, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(18);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(0, 0, 0, 0);
        // Ungli lagte hi type, uthane ka intezar nahi
        b.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) action.run();
            return false;
        });
        row.addView(b, new LinearLayout.LayoutParams(0, -2, weight));
    }
}
