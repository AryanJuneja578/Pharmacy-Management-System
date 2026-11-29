package com.pharmacy.controller;

import com.pharmacy.db.Database;
import com.pharmacy.model.Medicine;
import com.pharmacy.model.Supplier;
import com.pharmacy.service.MedicineService;
import com.pharmacy.service.PurchaseService;
import com.pharmacy.service.SupplierService;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.time.LocalDate;

public class PurchaseController {
    @FXML private ComboBox<Supplier> supplierComboBox;
    @FXML private ComboBox<Medicine> medicineComboBox;
    @FXML private TextField invoiceNumberField, batchNumberField, quantityField, purchasePriceField, sellingPriceField;
    @FXML private DatePicker purchaseDatePicker, mfgDatePicker, expiryDatePicker;
    @FXML private Label statusLabel;

    private final SupplierService suppliers = new SupplierService();
    private final MedicineService medicines = new MedicineService();
    private final PurchaseService purchases = new PurchaseService();

    @FXML private void initialize() {
        supplierComboBox.setConverter(new StringConverter<>() {
            @Override public String toString(Supplier supplier) { return supplier == null ? "" : supplier.name(); }
            @Override public Supplier fromString(String value) { return null; }
        });
        medicineComboBox.setConverter(new StringConverter<>() {
            @Override public String toString(Medicine medicine) { return medicine == null ? "" : medicine.name(); }
            @Override public Medicine fromString(String value) { return null; }
        });
        try {
            supplierComboBox.getItems().setAll(suppliers.find(""));
            medicineComboBox.getItems().setAll(medicines.find(""));
            purchaseDatePicker.setValue(LocalDate.now());
        } catch (Exception e) { showFailure(e); }
    }

    @FXML private void savePurchase() {
        Supplier supplier = supplierComboBox.getValue();
        Medicine medicine = medicineComboBox.getValue();
        try {
            long purchaseId = purchases.create(supplier == null ? 0 : supplier.id(), invoiceNumberField.getText(),
                    purchaseDatePicker.getValue(), medicine == null ? 0 : medicine.id(), batchNumberField.getText(),
                    mfgDatePicker.getValue(), expiryDatePicker.getValue(), quantityField.getText(),
                    purchasePriceField.getText(), sellingPriceField.getText());
            clearFields();
            statusLabel.setText("Purchase recorded successfully (purchase #" + purchaseId + ").");
        } catch (Exception e) { showFailure(e); }
    }

    private void clearFields() {
        invoiceNumberField.clear(); batchNumberField.clear(); quantityField.clear();
        purchasePriceField.clear(); sellingPriceField.clear();
        mfgDatePicker.setValue(null); expiryDatePicker.setValue(null); purchaseDatePicker.setValue(LocalDate.now());
        supplierComboBox.setValue(null); medicineComboBox.setValue(null);
    }

    private void showFailure(Exception error) {
        String message = (error instanceof com.pharmacy.exception.PharmacyException || error instanceof IllegalArgumentException)
                ? error.getMessage() : Database.describeFailure(error);
        statusLabel.setText(message == null ? "The purchase could not be saved." : message);
    }
}
