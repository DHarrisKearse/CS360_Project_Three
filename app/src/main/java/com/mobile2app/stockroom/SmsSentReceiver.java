package com.mobile2app.stockroom;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

/** Reports the platform send result; a send failure never rolls back inventory. */
public class SmsSentReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        context.getSharedPreferences("sms_delivery", Context.MODE_PRIVATE).edit().putInt("last_result", getResultCode()).putLong("last_time", System.currentTimeMillis()).apply();
        Toast.makeText(context, getResultCode() == Activity.RESULT_OK ? "Zero-stock SMS sent." : "Inventory saved. SMS delivery could not be confirmed; check your SIM and carrier.", Toast.LENGTH_LONG).show();
    }
}
