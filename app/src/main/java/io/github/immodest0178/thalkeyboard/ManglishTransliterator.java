package io.github.immodest0178.thalkeyboard;

import android.content.Context;
import android.util.Log;

import com.varnamproject.govarnam.VarnamException;

import java.util.ArrayList;
import java.util.List;

public final class ManglishTransliterator {

    private static final String TAG = "ThalTransliterator";

    private static VarnamEngine engine;

    private ManglishTransliterator() {
    }

    public static synchronized void initialize(Context context) {
        if (engine != null) {
            return;
        }

        try {
            engine = VarnamEngine.getInstance(context);
            Log.i(TAG, "GoVarnam initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "GoVarnam initialization failed", e);
        }
    }

    public static String transliterate(String input) {
        List<String> suggestions = getSuggestions(input);

        return suggestions.isEmpty() ? input : suggestions.get(0);
    }

    public static List<String> getSuggestions(String input) {
        List<String> results = new ArrayList<>();

        if (input == null || input.trim().isEmpty()) {
            return results;
        }

        if (engine == null) {
            return results;
        }

        try {
            return engine.getSuggestions(input);
        } catch (VarnamException e) {
            Log.e(TAG, "Transliteration failed", e);
            return results;
        }
    }
}
