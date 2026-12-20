package com.mobile2app.stockroom;

import android.test.InstrumentationTestCase;
import android.content.Context;
import android.os.Build;

/** Virtual modem integration only. Explicitly refuses to send from a physical phone. */
public class EmulatorSmsTest extends InstrumentationTestCase {
    public void testVirtualModemSend() throws Exception {
        assertTrue("This test is emulator-only", (Build.HARDWARE.equals("ranchu") || Build.HARDWARE.equals("goldfish")) && Build.PRODUCT.startsWith("sdk"));
        Context context = getInstrumentation().getTargetContext();
        context.getSharedPreferences("sms_delivery",Context.MODE_PRIVATE).edit().clear().commit();
        String result = new StockAlertManager(context).notifyIfNeeded(new InventoryDb.Change(new InventoryItem(998,"Test boxes","TEST-998",0),1),new InventoryDb.AlertSettings("+15555215556",true));
        assertTrue(result.contains("queued"));
        long deadline = System.currentTimeMillis()+20000;
        while(System.currentTimeMillis()<deadline && context.getSharedPreferences("sms_delivery",Context.MODE_PRIVATE).getLong("last_time",0)==0) Thread.sleep(200);
        assertTrue("Virtual modem did not return a send result",context.getSharedPreferences("sms_delivery",Context.MODE_PRIVATE).contains("last_result"));
    }
}
