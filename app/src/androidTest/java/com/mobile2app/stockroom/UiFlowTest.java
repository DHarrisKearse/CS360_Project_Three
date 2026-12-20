package com.mobile2app.stockroom;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.test.InstrumentationTestCase;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;

/** End-to-end registration, form save, grid refresh, and logout navigation. */
public class UiFlowTest extends InstrumentationTestCase {
    public void testCreateAndEditThroughScreens() throws Exception {
        Instrumentation inst = getInstrumentation();
        Context context = inst.getTargetContext();
        context.getSharedPreferences("session", Context.MODE_PRIVATE).edit().clear().commit();
        LoginActivity login = (LoginActivity) inst.startActivitySync(new Intent(context, LoginActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        Instrumentation.ActivityMonitor inventoryMonitor = inst.addMonitor(InventoryActivity.class.getName(), null, false);
        shot("login");
        String username = "ui_" + System.currentTimeMillis();
        inst.runOnMainSync(() -> {
            ((EditText)login.findViewById(R.id.username)).setText(username);
            ((EditText)login.findViewById(R.id.password)).setText("Warehouse123!");
            login.findViewById(R.id.create_account).performClick();
        });
        InventoryActivity inventory = (InventoryActivity) inst.waitForMonitorWithTimeout(inventoryMonitor, 120000);
        assertNotNull("Registration did not open inventory", inventory);
        inst.removeMonitor(inventoryMonitor);
        Instrumentation.ActivityMonitor formMonitor = inst.addMonitor(ItemFormActivity.class.getName(), null, false);
        inst.runOnMainSync(() -> inventory.findViewById(R.id.add_item).performClick());
        ItemFormActivity form = (ItemFormActivity) inst.waitForMonitorWithTimeout(formMonitor, 10000);
        assertNotNull(form); inst.removeMonitor(formMonitor);
        String sku = "UI-" + System.currentTimeMillis();
        inst.runOnMainSync(() -> {
            ((EditText)form.findViewById(R.id.item_name)).setText("UI test boxes");
            ((EditText)form.findViewById(R.id.item_sku)).setText(sku);
            ((EditText)form.findViewById(R.id.item_quantity)).setText("1");
            form.findViewById(R.id.save_item).performClick();
        });
        long deadline = System.currentTimeMillis() + 30000;
        while (!form.isFinishing() && System.currentTimeMillis() < deadline) Thread.sleep(200);
        assertTrue("Save did not finish", form.isFinishing());
        StockroomApp app = (StockroomApp) context.getApplicationContext();
        InventoryItem created = null;
        for (InventoryItem item : app.database().allItems()) if (item.sku.equals(sku)) created = item;
        assertNotNull("Saved item absent from database", created); assertEquals(1, created.quantity);
        Thread.sleep(500); inst.waitForIdleSync();
        final int[] count = {0};
        inst.runOnMainSync(() -> count[0] = ((LinearLayout)inventory.findViewById(R.id.inventory_rows)).getChildCount());
        assertTrue("Grid did not display saved rows", count[0] > 0);
        shot("inventory");
        // Edit through the real form; the database checks the positive-to-zero transition.
        InventoryItem selected = created;
        ItemFormActivity edit = (ItemFormActivity) inst.startActivitySync(new Intent(context, ItemFormActivity.class).putExtra("item_id", selected.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        Thread.sleep(600); inst.waitForIdleSync();
        shot("item_form");
        inst.runOnMainSync(() -> { ((EditText)edit.findViewById(R.id.item_quantity)).setText("0"); edit.findViewById(R.id.save_item).performClick(); });
        deadline = System.currentTimeMillis() + 30000;
        while (!edit.isFinishing() && System.currentTimeMillis() < deadline) Thread.sleep(200);
        assertEquals(0, app.database().find(selected.id).quantity);
        SmsPermissionActivity sms = (SmsPermissionActivity) inst.startActivitySync(new Intent(context, SmsPermissionActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        Thread.sleep(600); inst.waitForIdleSync(); shot("sms");
        inst.runOnMainSync(() -> sms.finish());
        app.database().delete(selected.id);
        inst.runOnMainSync(() -> inventory.findViewById(R.id.logout).performClick());
        assertEquals(0L, context.getSharedPreferences("session", Context.MODE_PRIVATE).getLong("user_id", 0));
    }
    private void shot(String name) throws Exception {
        Thread.sleep(400);
        android.graphics.Bitmap image = getInstrumentation().getUiAutomation().takeScreenshot();
        assertNotNull(image);
        java.io.File output = new java.io.File(getInstrumentation().getTargetContext().getFilesDir(), name + ".png");
        try (java.io.FileOutputStream stream = new java.io.FileOutputStream(output)) { image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream); }
        image.recycle();
    }
}
