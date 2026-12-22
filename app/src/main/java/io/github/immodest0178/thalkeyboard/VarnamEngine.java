package io.github.immodest0178.thalkeyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.AssetManager;

import com.varnamproject.govarnam.Suggestion;
import com.varnamproject.govarnam.Varnam;
import com.varnamproject.govarnam.VarnamException;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public final class VarnamEngine {

    private static VarnamEngine instance;

    private final Varnam varnam;

    private VarnamEngine(Context context)
            throws IOException, VarnamException {

        File root = new File(context.getFilesDir(), "govarnam");
        File schemeDir = new File(root, "ml");
        File vstFile = new File(schemeDir, "ml.vst");
        File learningsFile = new File(root, "ml.vst.learnings");

        copyAssets(context.getAssets(), "govarnam/ml", schemeDir);

        Varnam.setVSTLookupDir(schemeDir.getAbsolutePath());

        varnam = new Varnam(
                vstFile.getAbsolutePath(),
                learningsFile.getAbsolutePath()
        );

        varnam.setDictionarySuggestionsLimit(3);
        varnam.setTokenizerSuggestionsLimit(3);

        importPacks(context, schemeDir);
    }

    public static synchronized VarnamEngine getInstance(Context context)
            throws IOException, VarnamException {

        if (instance == null) {
            instance = new VarnamEngine(context.getApplicationContext());
        }

        return instance;
    }

    private void importPacks(Context context, File schemeDir)
            throws VarnamException {

        SharedPreferences preferences = context.getSharedPreferences(
                "govarnam",
                Context.MODE_PRIVATE
        );

        if (preferences.getBoolean("ml_packs_imported", false)) {
            return;
        }

        File basicDir = new File(schemeDir, "ml-basic");

        for (int i = 1; i <= 8; i++) {
            File pack = new File(
                    basicDir,
                    "ml-basic-" + i + ".vlf"
            );

            if (!pack.isFile()) {
                throw new IllegalStateException(
                        "Missing Malayalam dictionary: " + pack.getName()
                );
            }

            varnam.importFromFile(pack.getAbsolutePath());
        }

        File englishPack = new File(
                schemeDir,
                "ml-english/ml-english-1.vlf"
        );

        if (englishPack.isFile()) {
            varnam.importFromFile(englishPack.getAbsolutePath());
        }

        preferences.edit()
                .putBoolean("ml_packs_imported", true)
                .apply();
    }

    public synchronized List<String> getSuggestions(String input)
            throws VarnamException {

        List<String> results = new ArrayList<>();

        if (input == null || input.trim().isEmpty()) {
            return results;
        }

        Suggestion[] suggestions = varnam.transliterate(
                0,
                input.toLowerCase().trim()
        );

        if (suggestions == null) {
            return results;
        }

        for (Suggestion suggestion : suggestions) {
            if (suggestion != null
                    && suggestion.Word != null
                    && !suggestion.Word.isEmpty()
                    && !results.contains(suggestion.Word)) {

                results.add(suggestion.Word);

                if (results.size() == 3) {
                    break;
                }
            }
        }

        return results;
    }

    public synchronized void close() {
        varnam.close();
    }

    private static void copyAssets(
            AssetManager assets,
            String assetPath,
            File destination
    ) throws IOException {

        String[] children = assets.list(assetPath);

        if (children == null || children.length == 0) {
            copyFile(assets, assetPath, destination);
            return;
        }

        if (!destination.exists() && !destination.mkdirs()) {
            throw new IOException(
                    "Cannot create directory: " + destination
            );
        }

        for (String child : children) {
            copyAssets(
                    assets,
                    assetPath + "/" + child,
                    new File(destination, child)
            );
        }
    }

    private static void copyFile(
            AssetManager assets,
            String assetPath,
            File destination
    ) throws IOException {

        if (destination.isFile()) {
            return;
        }

        File parent = destination.getParentFile();

        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException(
                    "Cannot create directory: " + parent
            );
        }

        try (
                InputStream input = assets.open(assetPath);
                FileOutputStream output = new FileOutputStream(destination)
        ) {
            byte[] buffer = new byte[8192];
            int length;

            while ((length = input.read(buffer)) != -1) {
                output.write(buffer, 0, length);
            }

            output.flush();
        }
    }
}
