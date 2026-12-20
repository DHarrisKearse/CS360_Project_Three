package com.mobile2app.stockroom;

/** Immutable inventory record passed between the database and UI. */
public final class InventoryItem {
    public final long id;
    public final String name;
    public final String sku;
    public final int quantity;
    public InventoryItem(long id, String name, String sku, int quantity) {
        this.id = id; this.name = name; this.sku = sku; this.quantity = quantity;
    }
}
