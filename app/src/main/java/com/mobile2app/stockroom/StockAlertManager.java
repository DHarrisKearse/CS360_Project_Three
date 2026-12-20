package com.mobile2app.stockroom;

import android.Manifest;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.telephony.SmsManager;
import java.util.ArrayList;

/** Sends only for a committed positive-to-zero transition and an opted-in user. */
public class StockAlertManager {
    public interface Gateway { void send(String phone, String message); }
    private final Context context;
    private final Gateway gateway;
    public StockAlertManager(Context context) { this(context, null); }
    public StockAlertManager(Context context, Gateway gateway) { this.context = context.getApplicationContext(); this.gateway = gateway; }
    public String notifyIfNeeded(InventoryDb.Change change, InventoryDb.AlertSettings settings) {
        if (!change.becameEmpty() || !settings.enabled) return "";
        // Permission is checked at the moment of sending, including after a revocation.
        if (context.checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) return " SMS alerts are off: permission is not granted.";
        if (!context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_TELEPHONY)) return " SMS is unavailable on this device.";
        String body = "Stockroom: " + change.item.name + " (" + change.item.sku + ") has reached 0. Please review stock.";
        try {
            if (gateway != null) gateway.send(settings.phone, body);
            else {
                SmsManager sms = Build.VERSION.SDK_INT >= 31 ? context.getSystemService(SmsManager.class) : SmsManager.getDefault();
                Intent result = new Intent(context, SmsSentReceiver.class);
                PendingIntent sent = PendingIntent.getBroadcast(context, (int) (change.item.id & 0x7fffffff), result, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                // Split using the platform encoder so non-ASCII item names remain valid.
                ArrayList<String> parts = sms.divideMessage(body);
                if (parts.size() == 1) sms.sendTextMessage(settings.phone, null, body, sent, null);
                else {
                    ArrayList<PendingIntent> results = new ArrayList<>();
                    for (int i = 0; i < parts.size(); i++) results.add(sent);
                    sms.sendMultipartTextMessage(settings.phone, null, parts, results, null);
                }
            }
            return " Zero-stock SMS queued.";
        } catch (RuntimeException error) { return " Inventory saved, but SMS could not be sent. Check the SIM and SMS settings."; }
    }
}
