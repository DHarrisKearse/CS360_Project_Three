package com.mobile2app.stockroom;

import android.content.Context;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteConstraintException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Persistent empty database shell. All accounts share this device's warehouse. */
public class InventoryDb extends SQLiteOpenHelper {
    public InventoryDb(Context context) { this(context, "stockroom.db"); }
    public InventoryDb(Context context, String name) { super(context.getApplicationContext(), name, null, 1); }
    @Override public void onConfigure(SQLiteDatabase db) { db.setForeignKeyConstraintsEnabled(true); }
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users (user_id INTEGER PRIMARY KEY, username TEXT NOT NULL UNIQUE COLLATE NOCASE, password_hash BLOB NOT NULL, password_salt BLOB NOT NULL, iterations INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE inventory_items (item_id INTEGER PRIMARY KEY, name TEXT NOT NULL, sku TEXT NOT NULL UNIQUE COLLATE NOCASE, quantity INTEGER NOT NULL CHECK(quantity >= 0 AND quantity <= 1000000), updated_at INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE alert_settings (user_id INTEGER PRIMARY KEY REFERENCES users(user_id) ON DELETE CASCADE, phone TEXT NOT NULL DEFAULT '', enabled INTEGER NOT NULL DEFAULT 0 CHECK(enabled IN (0,1)))");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Add explicit ALTER TABLE migrations when a future schema version is introduced.
        throw new IllegalStateException("A database migration is required.");
    }
    public static String cleanUsername(String value) {
        String username = value.trim().toLowerCase(Locale.ROOT);
        if (!username.matches("[a-z0-9_.-]{3,40}")) throw new IllegalArgumentException("Use 3–40 letters, numbers, underscores, dots, or hyphens for the username.");
        return username;
    }
    public long register(String name, char[] password) throws Exception {
        try {
            String username = cleanUsername(name);
            if (password.length < 8 || password.length > 128) throw new IllegalArgumentException("Use a password with 8–128 characters.");
            byte[] salt = PasswordHasher.newSalt();
            ContentValues values = new ContentValues();
            values.put("username", username); values.put("password_salt", salt);
            values.put("password_hash", PasswordHasher.derive(password, salt, PasswordHasher.ITERATIONS)); values.put("iterations", PasswordHasher.ITERATIONS);
            try { return getWritableDatabase().insertOrThrow("users", null, values); }
            catch (SQLiteConstraintException error) { throw new IllegalArgumentException("That username already exists. Choose another or log in."); }
        } finally { Arrays.fill(password, '\0'); }
    }
    public long authenticate(String name, char[] password) throws Exception {
        try (Cursor cursor = getReadableDatabase().query("users", null, "username = ?", new String[]{name.trim()}, null, null, null)) {
            if (!cursor.moveToFirst()) return 0;
            boolean valid = PasswordHasher.matches(password, cursor.getBlob(cursor.getColumnIndexOrThrow("password_salt")), cursor.getInt(cursor.getColumnIndexOrThrow("iterations")), cursor.getBlob(cursor.getColumnIndexOrThrow("password_hash")));
            return valid ? cursor.getLong(cursor.getColumnIndexOrThrow("user_id")) : 0;
        } finally { Arrays.fill(password, '\0'); }
    }
    private InventoryItem item(Cursor c) {
        return new InventoryItem(c.getLong(c.getColumnIndexOrThrow("item_id")), c.getString(c.getColumnIndexOrThrow("name")), c.getString(c.getColumnIndexOrThrow("sku")), c.getInt(c.getColumnIndexOrThrow("quantity")));
    }
    public List<InventoryItem> allItems() {
        List<InventoryItem> result = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query("inventory_items", null, null, null, null, null, "name COLLATE NOCASE, item_id")) { while (c.moveToNext()) result.add(item(c)); }
        return result;
    }
    public InventoryItem find(long id) {
        try (Cursor c = getReadableDatabase().query("inventory_items", null, "item_id = ?", new String[]{Long.toString(id)}, null, null, null)) { return c.moveToFirst() ? item(c) : null; }
    }
    public static final class Change {
        public final InventoryItem item;
        public final int oldQuantity;
        public Change(InventoryItem item, int oldQuantity) { this.item = item; this.oldQuantity = oldQuantity; }
        public boolean becameEmpty() { return oldQuantity > 0 && item.quantity == 0; }
    }
    public Change save(long id, String name, String sku, int quantity) {
        name = name.trim(); sku = sku.trim().toUpperCase(Locale.ROOT);
        if (name.isEmpty() || name.length() > 60 || sku.isEmpty() || sku.length() > 30) throw new IllegalArgumentException("Enter an item name (up to 60 characters) and SKU (up to 30). ");
        if (quantity < 0 || quantity > 1000000) throw new IllegalArgumentException("Quantity must be a whole number from 0 to 1,000,000.");
        SQLiteDatabase db = getWritableDatabase(); db.beginTransaction();
        try {
            InventoryItem old = id > 0 ? find(id) : null;
            if (id > 0 && old == null) throw new IllegalArgumentException("This item no longer exists.");
            ContentValues values = new ContentValues(); values.put("name", name); values.put("sku", sku); values.put("quantity", quantity); values.put("updated_at", System.currentTimeMillis());
            if (id == 0) id = db.insertOrThrow("inventory_items", null, values);
            else db.update("inventory_items", values, "item_id = ?", new String[]{Long.toString(id)});
            db.setTransactionSuccessful(); return new Change(new InventoryItem(id, name, sku, quantity), old == null ? 0 : old.quantity);
        } catch (SQLiteConstraintException error) { throw new IllegalArgumentException("That SKU already exists. Use a unique SKU."); }
        finally { db.endTransaction(); }
    }
    public Change adjust(long id, int delta) {
        SQLiteDatabase db = getWritableDatabase(); db.beginTransaction();
        try {
            InventoryItem old = find(id);
            if (old == null) throw new IllegalArgumentException("This item no longer exists.");
            long quantity = (long) old.quantity + delta;
            if (quantity < 0 || quantity > 1000000) throw new IllegalArgumentException("Quantity must stay between 0 and 1,000,000.");
            ContentValues values = new ContentValues(); values.put("quantity", quantity); values.put("updated_at", System.currentTimeMillis());
            db.update("inventory_items", values, "item_id = ?", new String[]{Long.toString(id)});
            db.setTransactionSuccessful(); return new Change(new InventoryItem(id, old.name, old.sku, (int) quantity), old.quantity);
        } finally { db.endTransaction(); }
    }
    public void delete(long id) { getWritableDatabase().delete("inventory_items", "item_id = ?", new String[]{Long.toString(id)}); }
    public static final class AlertSettings {
        public final String phone; public final boolean enabled;
        AlertSettings(String phone, boolean enabled) { this.phone = phone; this.enabled = enabled; }
    }
    public AlertSettings settings(long userId) {
        try (Cursor c = getReadableDatabase().query("alert_settings", null, "user_id = ?", new String[]{Long.toString(userId)}, null, null, null)) {
            return c.moveToFirst() ? new AlertSettings(c.getString(c.getColumnIndexOrThrow("phone")), c.getInt(c.getColumnIndexOrThrow("enabled")) == 1) : new AlertSettings("", false);
        }
    }
    public void saveSettings(long userId, String phone, boolean enabled) {
        String normalized = phone.replaceAll("[ ()-]", "");
        if ((!normalized.isEmpty() || enabled) && !normalized.matches("\\+?[0-9]{3,15}")) throw new IllegalArgumentException("Enter a valid phone number before enabling SMS alerts.");
        ContentValues values = new ContentValues(); values.put("user_id", userId); values.put("phone", normalized); values.put("enabled", enabled ? 1 : 0);
        getWritableDatabase().insertWithOnConflict("alert_settings", null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }
}
