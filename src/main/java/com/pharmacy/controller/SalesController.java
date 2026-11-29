package com.pharmacy.controller;

import com.pharmacy.db.Database;
import com.pharmacy.exception.PharmacyException;
import com.pharmacy.exception.ValidationException;
import com.pharmacy.model.CartItem;
import com.pharmacy.model.Customer;
import com.pharmacy.model.Medicine;
import com.pharmacy.model.SaleReceipt;
import com.pharmacy.service.CustomerService;
import com.pharmacy.service.MedicineService;
import com.pharmacy.service.ReceiptExportService;
import com.pharmacy.service.SaleService;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.io.File;
import java.math.BigDecimal;
import java.util.List;

/**
 * Controller for retail counter sales, multi-item shopping cart, and invoice export.
 */
public class SalesController {
    @FXML private ComboBox<Customer> customerBox;
    @FXML private ComboBox<Medicine> medicineBox;
    @FXML private TextField quantityField;
    @FXML private TableView<CartItem> cartTable;
    @FXML private TableColumn<CartItem, String> cartMedicineColumn, cartUnitColumn;
    @FXML private TableColumn<CartItem, Number> cartQuantityColumn;
    @FXML private Label cartCountLabel, errorLabel;

    private final MedicineService medicines = new MedicineService();
    private final CustomerService customers = new CustomerService();
    private final SaleService sales = new SaleService();
    private final ReceiptExportService receiptExporter = new ReceiptExportService();

    private final ObservableList<CartItem> cartItems = FXCollections.observableArrayList();

    @FXML
    private void initialize() {
        // Setup table columns
        cartTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        cartMedicineColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getMedicineName()));
        cartUnitColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getUnit()));
        cartQuantityColumn.setCellValueFactory(cell -> new ReadOnlyIntegerWrapper(cell.getValue().getQuantity()));
        cartTable.setItems(cartItems);

        // Setup Medicine ComboBox converter
        medicineBox.setConverter(new StringConverter<>() {
            @Override public String toString(Medicine medicine) { return medicine == null ? "" : medicine.getName(); }
            @Override public Medicine fromString(String value) { return null; }
        });

        // Setup Customer ComboBox converter
        customerBox.setConverter(new StringConverter<>() {
            @Override public String toString(Customer customer) {
                return customer == null ? "" : customer.getName() + " (" + customer.getPhone() + ")";
            }
            @Override public Customer fromString(String value) { return null; }
        });

        refreshData();
    }

    @FXML
    private void addToCart() {
        errorLabel.setText("");
        try {
            Medicine selected = medicineBox.getValue();
            if (selected == null) {
                throw new ValidationException("Please select a medicine.");
            }
            String qtyStr = quantityField.getText();
            if (qtyStr == null || !qtyStr.trim().matches("[0-9]+")) {
                throw new ValidationException("Enter a valid whole number for quantity.");
            }
            int quantity = Integer.parseInt(qtyStr.trim());
            if (quantity <= 0) {
                throw new ValidationException("Quantity must be at least 1.");
            }

            cartItems.add(new CartItem(selected, quantity));
            quantityField.clear();
            updateCartSummary();
        } catch (Exception e) {
            showError(e);
        }
    }

    @FXML
    private void removeFromCart() {
        CartItem selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            cartItems.remove(selected);
            updateCartSummary();
        }
    }

    @FXML
    private void clearCart() {
        cartItems.clear();
        updateCartSummary();
        errorLabel.setText("");
    }

    @FXML
    private void checkoutCart() {
        errorLabel.setText("");
        if (cartItems.isEmpty()) {
            errorLabel.setText("Cart is empty. Add medicines first.");
            return;
        }

        Customer customer = customerBox.getValue();
        Long customerId = customer != null ? customer.getId() : null;

        try {
            List<SaleReceipt> receipts = sales.checkout(customerId, cartItems);
            cartItems.clear();
            updateCartSummary();
            refreshData();

            StringBuilder sb = new StringBuilder();
            sb.append("Completed checkout for ").append(receipts.size()).append(" medicine(s)!\n\n");
            long grandTotal = 0;
            for (SaleReceipt r : receipts) {
                grandTotal += r.totalPaise();
                sb.append("• Sale #").append(r.saleId()).append(": ").append(r.medicineName())
                        .append(" — Total: ").append(money(r.totalPaise())).append("\n");
                // Export receipt to file
                try {
                    File file = receiptExporter.exportReceipt(r);
                    sb.append("   (Invoice exported: ").append(file.getName()).append(")\n");
                } catch (Exception ex) {
                    sb.append("   (Receipt export skipped: ").append(ex.getMessage()).append(")\n");
                }
            }
            sb.append("\nCheckout Grand Total: ").append(money(grandTotal));

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Sale Completed");
            alert.setHeaderText("Checkout & Invoice Summary");
            alert.setContentText(sb.toString());
            alert.showAndWait();
        } catch (Exception e) {
            showError(e);
        }
    }

    @FXML
    private void saveSale() {
        errorLabel.setText("");
        try {
            Medicine selected = medicineBox.getValue();
            if (selected == null) throw new ValidationException("Select a medicine.");
            Customer customer = customerBox.getValue();
            Long customerId = customer != null ? customer.getId() : null;

            SaleReceipt receipt = sales.sell(customerId, selected.getId(), quantityField.getText());
            quantityField.clear();
            refreshData();

            // Export to file
            File exportedFile = null;
            try {
                exportedFile = receiptExporter.exportReceipt(receipt);
            } catch (Exception ignored) { }

            showBill(receipt, exportedFile);
        } catch (Exception e) {
            showError(e);
        }
    }

    private void refreshData() {
        try {
            medicineBox.setItems(FXCollections.observableArrayList(medicines.find("")));
            customerBox.setItems(FXCollections.observableArrayList(customers.find("")));
        } catch (Exception e) {
            showError(e);
        }
    }

    private void updateCartSummary() {
        cartCountLabel.setText(cartItems.size() + " item(s) in cart");
    }

    private void showError(Exception error) {
        String msg = error instanceof PharmacyException || error instanceof IllegalArgumentException
                ? error.getMessage() : Database.describeFailure(error);
        errorLabel.setText(msg != null ? msg : "An unexpected error occurred.");
    }

    private static void showBill(SaleReceipt receipt, File exportedFile) {
        StringBuilder bill = new StringBuilder("Sale #").append(receipt.saleId())
                .append("\nCustomer: ").append(receipt.customerName())
                .append("\nMedicine: ").append(receipt.medicineName())
                .append("\nDate: ").append(receipt.saleDate()).append("\n\n");

        for (var line : receipt.lines()) {
            bill.append("Batch: ").append(line.batchNumber())
                    .append(" | Qty: ").append(line.quantity())
                    .append(" | Unit: ").append(money(line.unitPricePaise()))
                    .append(" | Line Total: ").append(money(line.totalPaise())).append("\n");
        }
        bill.append("\nGrand Total: ").append(money(receipt.totalPaise()));
        if (exportedFile != null) {
            bill.append("\n\n[Receipt exported to: ").append(exportedFile.getName()).append("]");
        }

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Sale Saved");
        alert.setHeaderText("Tax Invoice / Receipt");
        alert.setContentText(bill.toString());
        alert.showAndWait();
    }

    private static String money(long paise) {
        return "₹" + BigDecimal.valueOf(paise, 2).toPlainString();
    }
}
