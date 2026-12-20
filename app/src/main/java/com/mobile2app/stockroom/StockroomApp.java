package com.mobile2app.stockroom;

import android.app.Application;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** One serial worker keeps database operations and quantity transitions ordered. */
public class StockroomApp extends Application {
    public final ExecutorService worker = Executors.newSingleThreadExecutor();
    private InventoryDb database;
    public synchronized InventoryDb database() {
        if (database == null) database = new InventoryDb(this);
        return database;
    }
}
