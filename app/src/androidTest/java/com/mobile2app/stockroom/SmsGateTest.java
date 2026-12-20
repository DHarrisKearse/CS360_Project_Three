package com.mobile2app.stockroom;

import android.test.InstrumentationTestCase;
import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;

/** Run once with SEND_SMS granted and again revoked. Gateway prevents real messages. */
public class SmsGateTest extends InstrumentationTestCase {
    public void testPermissionAndTransitionGate() {
        Context context = getInstrumentation().getTargetContext();
        final int[] sends = {0};
        StockAlertManager alerts = new StockAlertManager(context, (phone, body) -> { sends[0]++; assertEquals("5556", phone); assertTrue(body.contains("has reached 0")); });
        InventoryDb.AlertSettings enabled = new InventoryDb.AlertSettings("5556", true);
        InventoryDb.Change trigger = new InventoryDb.Change(new InventoryItem(1, "Gloves", "SF-8", 0), 1);
        alerts.notifyIfNeeded(trigger, enabled);
        boolean allowed = context.checkSelfPermission(Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED && context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_TELEPHONY);
        assertEquals(allowed ? 1 : 0, sends[0]);
        alerts.notifyIfNeeded(new InventoryDb.Change(trigger.item, 0), enabled);
        alerts.notifyIfNeeded(trigger, new InventoryDb.AlertSettings("5556", false));
        assertEquals(allowed ? 1 : 0, sends[0]);
        InventoryDb database = new InventoryDb(context, "permission-test.db");
        try { long id = database.save(0, "Permission test", "PERM-1", 1).item.id; database.adjust(id,-1); assertEquals(0, database.find(id).quantity); database.delete(id); }
        finally { database.close(); context.deleteDatabase("permission-test.db"); }
    }
}
