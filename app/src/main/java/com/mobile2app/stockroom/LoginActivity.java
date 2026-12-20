package com.mobile2app.stockroom;

import android.os.Bundle;
import android.content.Intent;
import android.widget.EditText;

public class LoginActivity extends BaseActivity {
    private boolean busy;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (userId() > 0) { openInventory(); return; }
        setContentView(R.layout.activity_login);
        findViewById(R.id.log_in).setOnClickListener(v -> submit(false));
        findViewById(R.id.create_account).setOnClickListener(v -> submit(true));
    }
    private void submit(boolean register) {
        if (busy) return;
        EditText username = findViewById(R.id.username), password = findViewById(R.id.password);
        if (username.getText().toString().trim().isEmpty()) { username.setError("Enter a username"); return; }
        if (password.length() == 0) { password.setError("Enter a password"); return; }
        String name = username.getText().toString(); char[] secret = password.getText().toString().toCharArray();
        setBusy(true);
        work(() -> register ? app().database().register(name, secret) : app().database().authenticate(name, secret), id -> {
            setBusy(false); password.setText("");
            if (id == 0) { password.setError("Username or password is incorrect"); return; }
            getSharedPreferences("session", MODE_PRIVATE).edit().putLong("user_id", id).apply();
            openInventory();
        });
    }
    private void openInventory() { startActivity(new Intent(this, InventoryActivity.class)); finish(); }
    private void setBusy(boolean value) { busy = value; findViewById(R.id.log_in).setEnabled(!value); findViewById(R.id.create_account).setEnabled(!value); }
    @Override protected void onWorkError(Exception error) { setBusy(false); super.onWorkError(error); }
}
