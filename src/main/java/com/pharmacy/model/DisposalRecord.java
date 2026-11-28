package com.pharmacy.model;

import java.time.LocalDate;

/**
 * Represents a disposed medicine batch (expired or damaged stock write-off).
 * Maps directly to the stock_disposal table in schema.sql.
 */
public class DisposalRecord extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private long batchId;
    private String medicineName;
    private String batchNumber;
    private int quantity;
    private LocalDate disposalDate;
    private String reason;

    public DisposalRecord() {
        super();
    }

    public DisposalRecord(long id, long batchId, String medicineName, String batchNumber,
                          int quantity, LocalDate disposalDate, String reason) {
        super(id, true);
        this.batchId = batchId;
        this.medicineName = medicineName == null ? "" : medicineName.trim();
        this.batchNumber = batchNumber == null ? "" : batchNumber.trim();
        this.quantity = quantity;
        this.disposalDate = disposalDate;
        this.reason = reason == null ? "" : reason.trim();
    }

    public long getBatchId() { return batchId; }
    public void setBatchId(long batchId) { this.batchId = batchId; }

    public String getMedicineName() { return medicineName; }
    public void setMedicineName(String medicineName) { this.medicineName = medicineName; }

    public String getBatchNumber() { return batchNumber; }
    public void setBatchNumber(String batchNumber) { this.batchNumber = batchNumber; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public LocalDate getDisposalDate() { return disposalDate; }
    public void setDisposalDate(LocalDate disposalDate) { this.disposalDate = disposalDate; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    // Compatibility accessors
    public long batchId() { return getBatchId(); }
    public String medicineName() { return getMedicineName(); }
    public String batchNumber() { return getBatchNumber(); }
    public int quantity() { return getQuantity(); }
    public LocalDate disposalDate() { return getDisposalDate(); }
    public String reason() { return getReason(); }

    @Override
    public String getDisplaySummary() {
        return "Disposed " + quantity + " units of " + medicineName + " (" + batchNumber + "): " + reason;
    }
}
