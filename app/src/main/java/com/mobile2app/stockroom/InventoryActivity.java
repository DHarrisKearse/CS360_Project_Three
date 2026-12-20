package com.mobile2app.stockroom;

import android.os.Bundle;
import android.content.Intent;
import android.app.AlertDialog;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Button;
import android.view.View;
import java.util.List;

/** Renders the real SQLite records; the database starts empty. */
public class InventoryActivity extends BaseActivity {
    private boolean busy;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state); if (!requireLogin()) return;
        setContentView(R.layout.activity_inventory);
        findViewById(R.id.add_item).setOnClickListener(v -> startActivity(new Intent(this, ItemFormActivity.class)));
        findViewById(R.id.sms_settings).setOnClickListener(v -> startActivity(new Intent(this, SmsPermissionActivity.class)));
        findViewById(R.id.logout).setOnClickListener(v -> {
            getSharedPreferences("session", MODE_PRIVATE).edit().clear().apply();
            startActivity(new Intent(this, LoginActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)); finish();
        });
    }
    @Override protected void onResume() { super.onResume(); if (userId() > 0 && findViewById(R.id.inventory_rows) != null) load(); }
    private void load() { work(() -> app().database().allItems(), this::render); }
    private void render(List<InventoryItem> items) {
        LinearLayout rows = findViewById(R.id.inventory_rows); rows.removeAllViews();
        findViewById(R.id.empty_inventory).setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        int empty = 0;
        for (InventoryItem item : items) {
            if (item.quantity == 0) empty++;
            View row = getLayoutInflater().inflate(R.layout.row_inventory, rows, false);
            ((TextView)row.findViewById(R.id.row_name)).setText(item.name);
            ((TextView)row.findViewById(R.id.row_sku)).setText(item.sku);
            ((TextView)row.findViewById(R.id.row_quantity)).setText(Integer.toString(item.quantity));
            ((TextView)row.findViewById(R.id.row_status)).setText(item.quantity == 0 ? "Out of stock" : "In stock");
            row.findViewById(R.id.row_decrease).setEnabled(item.quantity > 0 && !busy);
            row.findViewById(R.id.row_increase).setEnabled(item.quantity < 1000000 && !busy);
            row.findViewById(R.id.row_decrease).setContentDescription("Decrease quantity of " + item.name);
            row.findViewById(R.id.row_increase).setContentDescription("Increase quantity of " + item.name);
            row.findViewById(R.id.row_delete).setContentDescription("Delete " + item.name);
            row.findViewById(R.id.row_edit).setContentDescription("Edit " + item.name);
            row.findViewById(R.id.row_decrease).setOnClickListener(v -> adjust(item.id, -1));
            row.findViewById(R.id.row_increase).setOnClickListener(v -> adjust(item.id, 1));
            row.findViewById(R.id.row_edit).setOnClickListener(v -> startActivity(new Intent(this, ItemFormActivity.class).putExtra("item_id", item.id)));
            row.findViewById(R.id.row_delete).setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Delete " + item.name + "?").setMessage("This removes the item from the warehouse inventory.").setNegativeButton("Cancel", null).setPositiveButton("Delete", (dialog, which) -> {
                if (busy) return; busy = true;
                work(() -> { app().database().delete(item.id); return app().database().allItems(); }, result -> { busy = false; render(result); message("Item deleted."); });
            }).show());
            rows.addView(row);
        }
        ((TextView)findViewById(R.id.inventory_summary)).setText(items.size() + " items • " + empty + " out of stock");
    }
    private void adjust(long id, int delta) {
        if (busy) return; busy = true;
        long account = userId();
        work(() -> {
            InventoryDb.Change change = app().database().adjust(id, delta);
            return new StockAlertManager(this).notifyIfNeeded(change, app().database().settings(account));
        }, result -> { busy = false; message("Quantity updated." + result); load(); });
    }
    @Override protected void onWorkError(Exception error) { busy = false; super.onWorkError(error); }
}
