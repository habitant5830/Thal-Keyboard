
package io.github.immodest0178.thalkeyboard;

import android.inputmethodservice.InputMethodService;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.InputConnection;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;

import java.util.List;

public class ThalKeyboardService extends InputMethodService {

    private LinearLayout keyboardLayout;
    private LinearLayout suggestionRow;

    private final List<Button> keyboardButtons = new ArrayList<>();
    private final List<String> keyboardKeys = new ArrayList<>();

    private boolean shifted = false;
    private boolean malayalamMode = false;
    private String composingText = "";

    private final int backgroundColor = Color.rgb(232, 235, 241);
    private final int keyColor = Color.WHITE;
    private final int specialColor = Color.rgb(207, 215, 228);
    private final int textColor = Color.rgb(35, 39, 48);

    private boolean engineInitializationStarted = false;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    public View onCreateInputView() {

        keyboardLayout = new LinearLayout(this);
        keyboardLayout.setOrientation(LinearLayout.VERTICAL);
        keyboardLayout.setPadding(dp(5), dp(6), dp(5), dp(6));
        keyboardLayout.setBackgroundColor(backgroundColor);

        keyboardLayout.setOnApplyWindowInsetsListener((view, insets) -> {
            int bottom;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                bottom = insets.getInsetsIgnoringVisibility(
                        WindowInsets.Type.navigationBars()
                ).bottom;
            } else {
                bottom = insets.getSystemWindowInsetBottom();
            }

            view.setPadding(
                    dp(5),
                    dp(6),
                    dp(5),
                    Math.max(dp(6), bottom)
            );

            return insets;
        });

        TextView header = new TextView(this);
        header.setText("Thal Keyboard");
        header.setTextColor(textColor);
        header.setTextSize(13);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(8), 0, 0, 0);

        keyboardLayout.addView(header,
                new LinearLayout.LayoutParams(-1, dp(26)));

        suggestionRow = new LinearLayout(this);
        suggestionRow.setOrientation(LinearLayout.HORIZONTAL);
        suggestionRow.setGravity(Gravity.CENTER);

        keyboardLayout.addView(suggestionRow,
                new LinearLayout.LayoutParams(-1, dp(38)));

        addRow(new String[]{"q", "w", "e", "r", "t", "y", "u", "i", "o", "p"});
        addRow(new String[]{"a", "s", "d", "f", "g", "h", "j", "k", "l"});
        addRow(new String[]{"SHIFT", "z", "x", "c", "v", "b", "n", "m", "DEL"});
        addRow(new String[]{"?123", ",", "LANG", "SPACE", ".", "ENTER"});

        initializeEngine();
        updateSuggestions();

        return keyboardLayout;
    }

    private void initializeEngine() {
        if (engineInitializationStarted) {
            return;
        }

        engineInitializationStarted = true;

        Thread engineThread = new Thread(() -> {
            ManglishTransliterator.initialize(getApplicationContext());

            mainHandler.post(() -> {
                InputConnection connection = getCurrentInputConnection();

                if (connection != null && !composingText.isEmpty()) {
                    updateComposingText(connection);
                }

                updateSuggestions();
            });
        }, "Thal-Varnam-Init");

        engineThread.start();
    }

    private void addRow(String[] keys) {

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, dp(3), 0, dp(3));

        for (String key : keys) {

            Button button = new Button(this);

            button.setText(getDisplayLabel(key));
            button.setTextColor(textColor);
            button.setTextSize(key.length() == 1 ? 18 : 12);
            button.setTypeface(Typeface.DEFAULT);
            button.setAllCaps(false);
            button.setGravity(Gravity.CENTER);
            button.setMinWidth(0);
            button.setMinimumWidth(0);
            button.setMinHeight(0);
            button.setMinimumHeight(0);
            button.setPadding(dp(1), 0, dp(1), 0);
            button.setStateListAnimator(null);

            GradientDrawable shape = new GradientDrawable();
            shape.setColor(isSpecial(key) ? specialColor : keyColor);
            shape.setCornerRadius(dp(6));
            button.setBackground(shape);

            float weight;

            switch (key) {
                case "SPACE": weight = 3.5f; break;
                case "LANG": weight = 1.4f; break;
                case "SHIFT":
                case "DEL":
                case "ENTER": weight = 1.5f; break;
                case "?123": weight = 1.3f; break;
                default: weight = 1f;
            }

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(0, dp(48), weight);

            params.setMargins(dp(2), 0, dp(2), 0);
            row.addView(button, params);

            keyboardButtons.add(button);
            keyboardKeys.add(key);

            keyboardButtons.add(button);
            keyboardKeys.add(key);

            button.setOnClickListener(v -> handleKey(key));
        }

        keyboardLayout.addView(row,
                new LinearLayout.LayoutParams(-1, dp(54)));
    }

    private String getDisplayLabel(String key) {

        if (key.equals("SPACE")) return malayalamMode ? "മലയാളം" : "English";
        if (key.equals("LANG")) return malayalamMode ? "EN" : "മ";
        if (key.equals("SHIFT")) return "↑";
        if (key.equals("DEL")) return "⌫";
        if (key.equals("ENTER")) return "↵";

        return shifted ? key.toUpperCase() : key;
    }

    private boolean isSpecial(String key) {
        return key.equals("SHIFT") || key.equals("DEL")
                || key.equals("SPACE") || key.equals("LANG")
                || key.equals("ENTER") || key.equals("?123");
    }

    private void handleKey(String key) {

        InputConnection connection = getCurrentInputConnection();
        if (connection == null) return;

        if (key.equals("SHIFT")) {
            shifted = !shifted;
            refreshKeyboard();
            return;
        }

        if (key.equals("LANG")) {
            commitComposingText(connection);
            malayalamMode = !malayalamMode;
            refreshKeyboard();
            return;
        }

        if (key.equals("DEL")) {

            if (malayalamMode && !composingText.isEmpty()) {
                composingText = composingText.substring(
                        0, composingText.length() - 1);
                updateComposingText(connection);
            } else {
                connection.deleteSurroundingText(1, 0);
            }

            updateSuggestions();
            return;
        }

        if (key.equals("SPACE")) {
            commitComposingText(connection);
            connection.commitText(" ", 1);
            updateSuggestions();
            return;
        }

        if (key.equals("ENTER")) {
            commitComposingText(connection);
            connection.commitText("\n", 1);
            updateSuggestions();
            return;
        }

        if (key.equals("?123")) return;

        String character = shifted ? key.toUpperCase() : key;

        if (malayalamMode) {
            composingText += character;
            updateComposingText(connection);
        } else {
            connection.commitText(character, 1);
        }

        if (shifted) {
            shifted = false;
            refreshKeyboard();
        } else {
            updateSuggestions();
        }
    }

    private void updateComposingText(InputConnection connection) {
        String output = ManglishTransliterator.transliterate(composingText);
        connection.setComposingText(output, 1);
    }

    private void commitComposingText(InputConnection connection) {

        if (!composingText.isEmpty()) {
            String output = ManglishTransliterator.transliterate(composingText);
            connection.commitText(output, 1);
            composingText = "";
        }
    }

    private void updateSuggestions() {

        if (suggestionRow == null) return;

        suggestionRow.removeAllViews();

        if (!malayalamMode || composingText.isEmpty()) {
            return;
        }

        List<String> suggestions =
                ManglishTransliterator.getSuggestions(composingText);

        for (String suggestion : suggestions) {
            TextView item = new TextView(this);
            item.setText(suggestion);
            item.setTextColor(textColor);
            item.setTextSize(16);
            item.setGravity(Gravity.CENTER);
            item.setBackgroundColor(Color.TRANSPARENT);

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(0, -1, 1);

            suggestionRow.addView(item, params);

            item.setOnClickListener(v -> {
                InputConnection connection = getCurrentInputConnection();

                if (connection != null) {
                    connection.commitText(suggestion, 1);
                    composingText = "";
                    updateSuggestions();
                }
            });
        }
    }

    private void addSuggestionLabel(String label) {
        TextView item = new TextView(this);
        item.setText(label);
        item.setTextColor(Color.GRAY);
        item.setTextSize(12);
        item.setGravity(Gravity.CENTER);
        suggestionRow.addView(item,
                new LinearLayout.LayoutParams(-1, -1));
    }

    private void refreshKeyboard() {

        for (int i = 0; i < keyboardButtons.size(); i++) {
            keyboardButtons.get(i).setText(
                    getDisplayLabel(keyboardKeys.get(i))
            );
        }

        updateSuggestions();
    }

    @Override
    public void onFinishInput() {
        composingText = "";
        super.onFinishInput();
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }
}
