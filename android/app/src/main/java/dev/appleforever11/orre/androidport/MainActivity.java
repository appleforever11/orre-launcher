package dev.appleforever11.orre.androidport;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final String TAG = "OrreAndroid";
    private static final int OPEN_DISC = 100;
    private static final int READ = Intent.FLAG_GRANT_READ_URI_PERMISSION;

    private enum Game {
        COLOSSEUM("Pokémon Colosseum", "GC6E01"),
        XD("Pokémon XD: Gale of Darkness", "GXXE01");

        final String title;
        final String discId;

        Game(String title, String discId) {
            this.title = title;
            this.discId = discId;
        }
    }

    private final ExecutorService documents = Executors.newSingleThreadExecutor();
    private SharedPreferences preferences;
    private LinearLayout content;
    private String diagnostics;
    private String message;
    private Game pendingGame;
    private Uri pendingDisc;

    private static native String nativeDiagnostics();

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        preferences = getSharedPreferences("launcher", MODE_PRIVATE);
        try {
            System.loadLibrary("orre_diagnostics");
            diagnostics = nativeDiagnostics();
        } catch (LinkageError error) {
            Log.e(TAG, "Unable to load the ARM64 diagnostic library", error);
            diagnostics = "Native library unavailable. Reinstall the ARM64 debug build and check logcat.";
        }

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int padding = Math.round(20 * getResources().getDisplayMetrics().density);
        content.setPadding(padding, padding, padding, padding);
        scroll.addView(content);
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() |
                        WindowInsets.Type.displayCutout());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            } else {
                view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        setContentView(scroll);
        applyScreenSetting();
        if (state != null && state.containsKey("pending_disc")) {
            checkSelection(Game.valueOf(state.getString("pending_game")),
                    Uri.parse(state.getString("pending_disc")));
        } else {
            render();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        content.removeAllViews();
        text("Orre Android", 28);
        text("Game engine integration is pending.", 15);
        text(diagnostics, 14);
        for (Game game : Game.values()) {
            text(game.title, 21);
            Uri disc = selection(game);
            if (disc == null) {
                text("No disc selected", 14);
            } else {
                boolean granted = getContentResolver().getPersistedUriPermissions().stream()
                        .anyMatch(permission -> permission.isReadPermission() && permission.getUri().equals(disc));
                text(granted ? "Saved disc selection · " + game.discId : "Access expired. Choose the disc again.", 14);
            }
            button(disc == null ? "Choose disc image" : "Choose a different disc", pendingGame == null, () -> choose(game));
            if (disc != null) {
                button("Forget disc", pendingGame == null, () -> {
                    preferences.edit().remove(game.discId).apply();
                    releaseIfUnused(disc);
                    message = "Disc selection removed. Your original file is still in Files.";
                    render();
                });
            }
        }
        if (message != null) {
            TextView feedback = text(message, 15);
            feedback.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        }
        button("Settings", true, this::showSettings);
    }

    private TextView text(String value, int size) {
        TextView label = new TextView(this);
        label.setText(value);
        label.setTextSize(size);
        content.addView(label);
        return label;
    }

    private void button(String title, boolean enabled, Runnable action) {
        Button button = new Button(this);
        button.setText(title);
        button.setEnabled(enabled);
        button.setOnClickListener(view -> action.run());
        content.addView(button);
    }

    private void showSettings() {
        new AlertDialog.Builder(this)
                .setTitle("Settings")
                .setMultiChoiceItems(new String[]{"Keep screen on while Orre is open"},
                        new boolean[]{preferences.getBoolean("keep_screen_on", false)},
                        (dialog, which, checked) -> {
                            preferences.edit().putBoolean("keep_screen_on", checked).apply();
                            applyScreenSetting();
                        })
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void applyScreenSetting() {
        if (preferences.getBoolean("keep_screen_on", false)) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    private Uri selection(Game game) {
        String value = preferences.getString(game.discId, null);
        return value == null ? null : Uri.parse(value);
    }

    private void choose(Game game) {
        Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("*/*")
                .addFlags(READ | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(picker, OPEN_DISC + game.ordinal());
        } catch (android.content.ActivityNotFoundException error) {
            message = "Android Files is unavailable. Enable a document provider and try again.";
            render();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        int index = requestCode - OPEN_DISC;
        if (index < 0 || index >= Game.values().length || resultCode != RESULT_OK || data == null) {
            return;
        }
        Uri uri = data.getData();
        if (uri == null || !"content".equals(uri.getScheme())) {
            message = "Files did not return a readable document. Choose the image again.";
            render();
            return;
        }

        checkSelection(Game.values()[index], uri);
    }

    private void checkSelection(Game game, Uri uri) {
        pendingGame = game;
        pendingDisc = uri;
        message = "Checking disc header…";
        render();
        documents.execute(() -> {
            String error = checkDisc(game, uri);
            runOnUiThread(() -> finishSelection(game, uri, error));
        });
    }

    private String checkDisc(Game game, Uri uri) {
        try {
            ParcelFileDescriptor descriptor = getContentResolver().openFileDescriptor(uri, "r");
            if (descriptor == null) {
                return "The file provider could not open this disc. Copy it to device storage and try again.";
            }
            try (ParcelFileDescriptor.AutoCloseInputStream input =
                         new ParcelFileDescriptor.AutoCloseInputStream(descriptor)) {
                DiscHeader.check(input, descriptor.getStatSize(), game.discId);
            }
            return null;
        } catch (java.io.FileNotFoundException | SecurityException error) {
            return "The disc could not be opened. Check that the storage is mounted and choose the file again.";
        } catch (IOException error) {
            return error.getMessage() == null ? "The disc could not be read. Try a local ISO." : error.getMessage();
        }
    }

    private void finishSelection(Game game, Uri uri, String error) {
        if (isDestroyed()) {
            return;
        }
        pendingGame = null;
        pendingDisc = null;
        message = error;
        if (error == null) {
            Uri previous = selection(game);
            try {
                getContentResolver().takePersistableUriPermission(uri, READ);
                if (!preferences.edit().putString(game.discId, uri.toString()).commit()) {
                    preferences.edit().putString(game.discId, previous == null ? null : previous.toString()).apply();
                    releaseIfUnused(uri);
                    message = "Could not save the disc selection. Check device storage and try again.";
                } else {
                    releaseIfUnused(previous);
                    message = game.title + " disc header checked.";
                }
            } catch (SecurityException failure) {
                message = "This file provider cannot keep access. Copy the disc to device storage and choose it again.";
            }
        }
        render();
    }

    private void releaseIfUnused(Uri uri) {
        if (uri == null) {
            return;
        }
        for (Game game : Game.values()) {
            if (uri.equals(selection(game))) {
                return;
            }
        }
        try {
            getContentResolver().releasePersistableUriPermission(uri, READ);
        } catch (SecurityException ignored) {
            // The provider had already revoked this grant.
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (pendingGame != null) {
            state.putString("pending_game", pendingGame.name());
            state.putString("pending_disc", pendingDisc.toString());
        }
    }

    @Override
    protected void onDestroy() {
        documents.shutdownNow();
        super.onDestroy();
    }
}
