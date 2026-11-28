package com.pharmacy.controller;

import com.pharmacy.db.Database;
import com.pharmacy.model.Medicine;
import com.pharmacy.model.SaleReceipt;
import com.pharmacy.service.MedicineService;
import com.pharmacy.service.SaleService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;

public class SalesController {
    @FXML private ComboBox<Medicine> medicineBox;
    @FXML private TextField quantityField;
    @FXML private Label errorLabel;
    private final MedicineService medicines = new MedicineService();
    private final SaleService sales = new SaleService();

    @FXML private void initialize() {
        medicineBox.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(Medicine medicine) { return medicine == null ? "" : medicine.name(); }
            @Override public Medicine fromString(String value) { return null; }
        });
        refreshMedicines();
    }

    @FXML private void saveSale() {
        errorLabel.setText("");
        try {
            Medicine selected = medicineBox.getValue();
            if (selected == null) throw new IllegalArgumentException("Select a medicine.");
            SaleReceipt receipt = sales.sell(selected.id(), quantityField.getText());
            showBill(receipt);
            quantityField.clear();
            refreshMedicines();
        } catch (Exception e) {
            errorLabel.setText(Database.describeFailure(e));
        }
    }

    private void refreshMedicines() {
        try { medicineBox.setItems(FXCollections.observableArrayList(medicines.find(""))); }
        catch (Exception e) { errorLabel.setText(Database.describeFailure(e)); }
    }

    private static void showBill(SaleReceipt receipt) {
        StringBuilder bill = new StringBuilder("Sale #").append(receipt.saleId()).append(" — ")
                .append(receipt.medicineName()).append("\nDate: ").append(receipt.saleDate()).append("\n\n");
        for (var line : receipt.lines()) {
            bill.append("Batch ").append(line.batchNumber()).append(" | Qty ").append(line.quantity())
                    .append(" | Unit ").append(money(line.unitPricePaise())).append(" | Total ")
                    .append(money(line.totalPaise())).append('\n');
        }
        bill.append("\nGrand total: ").append(money(receipt.totalPaise()));
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Sale saved"); alert.setHeaderText("Bill"); alert.setContentText(bill.toString()); alert.showAndWait();
    }

    private static String money(long paise) { return "₹" + BigDecimal.valueOf(paise, 2).toPlainString(); }
}
