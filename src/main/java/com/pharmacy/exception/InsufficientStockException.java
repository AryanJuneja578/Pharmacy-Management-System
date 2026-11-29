package com.pharmacy.exception;

/**
 * Thrown when requested medicine quantity exceeds available sellable inventory.
 */
public class InsufficientStockException extends PharmacyException {
    private static final long serialVersionUID = 1L;

    private final long medicineId;
    private final int requested;
    private final long available;

    public InsufficientStockException(long medicineId, int requested, long available) {
        super("Not enough sellable stock. Requested: " + requested + ", Available: " + available + ".");
        this.medicineId = medicineId;
        this.requested = requested;
        this.available = available;
    }

    public long getMedicineId() { return medicineId; }
    public int getRequested() { return requested; }
    public long getAvailable() { return available; }
}
