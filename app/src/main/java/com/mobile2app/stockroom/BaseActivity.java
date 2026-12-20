package com.mobile2app.stockroom;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.content.Intent;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Toast;
import java.util.concurrent.Callable;


/** Shared authentication guard, insets, and background work handling. */
public abstract class BaseActivity extends Activity {
    protected StockroomApp app() { return (StockroomApp) getApplication(); }
    protected long userId() { return getSharedPreferences("session", MODE_PRIVATE).getLong("user_id", 0); }
    protected boolean requireLogin() {
        if (userId() > 0) return true;
        startActivity(new Intent(this, LoginActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK));
        finish();
        return false;
    }
    @Override public void setContentView(int layout) {
        super.setContentView(layout);
        // Target SDK 36 uses edge-to-edge; keep content clear of bars and the keyboard.
        if (Build.VERSION.SDK_INT >= 30) {
            View content = findViewById(android.R.id.content);
            content.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return insets;
            });
            content.requestApplyInsets();
        }
    }
    protected interface Success<T> { void accept(T value); }
    protected <T> void work(Callable<T> task, Success<T> success) {
        app().worker.execute(() -> {
            try {
                T result = task.call();
                runOnUiThread(() -> { if (!isFinishing() && !isDestroyed()) success.accept(result); });
            } catch (Exception error) {
                runOnUiThread(() -> { if (!isFinishing() && !isDestroyed()) onWorkError(error); });
            }
        });
    }
    protected void onWorkError(Exception error) {
        Toast.makeText(this, error instanceof IllegalArgumentException ? error.getMessage() : "Unable to save changes. Please try again.", Toast.LENGTH_LONG).show();
    }
    protected void message(String text) { Toast.makeText(this, text, Toast.LENGTH_LONG).show(); }
}
