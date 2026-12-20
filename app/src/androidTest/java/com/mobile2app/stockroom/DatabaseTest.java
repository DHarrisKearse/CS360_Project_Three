package com.mobile2app.stockroom;

import android.test.InstrumentationTestCase;
import android.content.Context;
import android.database.Cursor;

/** Uses a separate database; never alters the user's warehouse database. */
public class DatabaseTest extends InstrumentationTestCase {
    private InventoryDb db;
    private Context context;
    @Override protected void setUp() throws Exception {
        super.setUp(); context = getInstrumentation().getTargetContext();
        context.deleteDatabase("stockroom-test.db"); db = new InventoryDb(context, "stockroom-test.db");
    }
    @Override protected void tearDown() throws Exception { db.close(); context.deleteDatabase("stockroom-test.db"); super.tearDown(); }
    public void testEmptyShell() { assertEquals(0, db.allItems().size()); }
    public void testRegistrationAndLogin() throws Exception {
        long id = db.register("worker.one", "Warehouse123!".toCharArray());
        assertTrue(id > 0); assertEquals(id, db.authenticate("WORKER.ONE", "Warehouse123!".toCharArray()));
        assertEquals(0L, db.authenticate("worker.one", "incorrect".toCharArray()));
        assertEquals(0L, db.authenticate("missing", "Warehouse123!".toCharArray()));
        try { db.register("Worker.One", "Warehouse123!".toCharArray()); fail("Duplicate username accepted"); } catch (IllegalArgumentException expected) { }
        try (Cursor c = db.getReadableDatabase().rawQuery("SELECT password_hash,password_salt FROM users", null)) {
            assertTrue(c.moveToFirst()); assertEquals(32, c.getBlob(0).length); assertEquals(16, c.getBlob(1).length);
        }
    }
    public void testValidation() throws Exception {
        try { db.register("ab", "Warehouse123!".toCharArray()); fail(); } catch (IllegalArgumentException expected) { }
        try { db.register("worker", "short".toCharArray()); fail(); } catch (IllegalArgumentException expected) { }
        try { db.save(0, "", "X", 0); fail(); } catch (IllegalArgumentException expected) { }
        try { db.save(0, "Boxes", "X", -1); fail(); } catch (IllegalArgumentException expected) { }
        try { db.save(0, "Boxes", "X", 1000001); fail(); } catch (IllegalArgumentException expected) { }
    }
    public void testCrudAndPersistence() {
        InventoryDb.Change created = db.save(0, "Boxes", "BX-1", 3);
        long id = created.item.id; assertFalse(created.becameEmpty()); assertEquals(1, db.allItems().size());
        InventoryDb.Change updated = db.save(id, "Large boxes", "BX-2", 1);
        assertEquals("Large boxes", db.find(id).name); assertEquals("BX-2", updated.item.sku);
        db.close(); db = new InventoryDb(context, "stockroom-test.db");
        assertEquals(1, db.find(id).quantity);
        InventoryDb.Change empty = db.adjust(id, -1); assertTrue(empty.becameEmpty()); assertEquals(0, db.find(id).quantity);
        try { db.adjust(id, -1); fail(); } catch (IllegalArgumentException expected) { }
        assertFalse(db.save(id, "Large boxes", "BX-2", 0).becameEmpty());
        db.adjust(id, 1); assertTrue(db.adjust(id, -1).becameEmpty());
        db.delete(id); assertEquals(0, db.allItems().size());
    }
    public void testDuplicateSkuAndRollback() {
        long id = db.save(0, "Tape", "T-1", 2).item.id;
        try { db.save(0, "Other tape", "t-1", 1); fail(); } catch (IllegalArgumentException expected) { }
        assertEquals(1, db.allItems().size()); assertEquals(2, db.find(id).quantity);
    }
    public void testSettingsSurviveReopen() throws Exception {
        long id = db.register("settings", "Warehouse123!".toCharArray());
        assertFalse(db.settings(id).enabled);
        db.saveSettings(id, "+1 (214) 555-0123", true);
        db.close(); db = new InventoryDb(context, "stockroom-test.db");
        assertEquals("+12145550123", db.settings(id).phone); assertTrue(db.settings(id).enabled);
        try { db.saveSettings(id, "bad", true); fail(); } catch (IllegalArgumentException expected) { }
        db.saveSettings(id, "", false); assertFalse(db.settings(id).enabled);
    }
}
