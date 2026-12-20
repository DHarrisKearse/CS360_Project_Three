package com.mobile2app.stockroom;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;

public class ItemFormActivity extends BaseActivity {
    private long itemId;
    private boolean busy;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state); if (!requireLogin()) return;
        setContentView(R.layout.activity_item_form); itemId = getIntent().getLongExtra("item_id", 0);
        findViewById(R.id.back).setOnClickListener(v -> finish());
        findViewById(R.id.cancel_item).setOnClickListener(v -> finish());
        findViewById(R.id.save_item).setOnClickListener(v -> save());
        if (itemId > 0) {
            ((TextView)findViewById(R.id.form_title)).setText(R.string.edit_item_title);
            if (state == null) work(() -> app().database().find(itemId), item -> {
                if (item == null) { message("This item no longer exists."); finish(); return; }
                input(R.id.item_name).setText(item.name); input(R.id.item_sku).setText(item.sku); input(R.id.item_quantity).setText(Integer.toString(item.quantity));
            });
        } else if (state == null) input(R.id.item_quantity).setText("0");
    }
    private EditText input(int id) { return findViewById(id); }
    private void save() {
        if (busy) return;
        String name = input(R.id.item_name).getText().toString(), sku = input(R.id.item_sku).getText().toString();
        int quantity;
        try { quantity = Integer.parseInt(input(R.id.item_quantity).getText().toString()); }
        catch (NumberFormatException error) { input(R.id.item_quantity).setError("Enter a whole number from 0 to 1,000,000"); return; }
        busy = true; findViewById(R.id.save_item).setEnabled(false); long account = userId();
        work(() -> {
            InventoryDb.Change change = app().database().save(itemId, name, sku, quantity);
            return new StockAlertManager(this).notifyIfNeeded(change, app().database().settings(account));
        }, result -> { message("Item saved." + result); finish(); });
    }
    @Override protected void onWorkError(Exception error) { busy = false; findViewById(R.id.save_item).setEnabled(true); super.onWorkError(error); }
}
