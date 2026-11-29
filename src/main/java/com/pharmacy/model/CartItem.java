package com.pharmacy.model;

/**
 * Represents an item in the sales cart before checkout.
 */
public class CartItem {
    private final Medicine medicine;
    private final int quantity;

    public CartItem(Medicine medicine, int quantity) {
        this.medicine = medicine;
        this.quantity = quantity;
    }

    public Medicine getMedicine() {
        return medicine;
    }

    public long getMedicineId() {
        return medicine != null ? medicine.getId() : 0;
    }

    public String getMedicineName() {
        return medicine != null ? medicine.getName() : "";
    }

    public String getUnit() {
        return medicine != null ? medicine.getUnit() : "";
    }

    public int getQuantity() {
        return quantity;
    }
}
