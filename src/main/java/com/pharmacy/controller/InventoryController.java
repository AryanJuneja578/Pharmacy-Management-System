package com.pharmacy.controller;

import com.pharmacy.db.Database;
import com.pharmacy.exception.PharmacyException;
import com.pharmacy.model.InventoryBatch;
import com.pharmacy.service.AuditBackupService;
import com.pharmacy.service.DisposalService;
import com.pharmacy.service.InventoryService;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.io.File;
import java.time.LocalDate;
import java.util.List;

/**
 * Controller for tracking stock inventory, disposing expired/damaged batches,
 * and creating serialized audit backups.
 */
public class InventoryController {
    @FXML private TableView<InventoryBatch> inventoryTable;
    @FXML private TableColumn<InventoryBatch, String> medicineColumn, batchColumn;
    @FXML private TableColumn<InventoryBatch, LocalDate> mfgDateColumn, expiryDateColumn;
    @FXML private TableColumn<InventoryBatch, Number> quantityColumn;
    @FXML private Label statusLabel;

    private final InventoryService inventory = new InventoryService();
    private final DisposalService disposals = new DisposalService();
    private final AuditBackupService backups = new AuditBackupService();

    @FXML
    private void initialize() {
        inventoryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        medicineColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().medicineName()));
        batchColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().batchNumber()));
        mfgDateColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().mfgDate()));
        expiryDateColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().expiryDate()));
        quantityColumn.setCellValueFactory(cell -> new ReadOnlyIntegerWrapper(cell.getValue().quantity()));
        refresh();
    }

    @FXML
    public void refresh() {
        try {
            List<InventoryBatch> batches = inventory.findAll();
            inventoryTable.getItems().setAll(batches);
            statusLabel.setText("Showing " + batches.size() + " active inventory batches.");
        } catch (Exception e) {
            showError(e, "Inventory could not be loaded.");
        }
    }

    @FXML
    private void disposeSelectedBatch() {
        InventoryBatch selected = inventoryTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            statusLabel.setText("Please select a batch from the table to dispose.");
            return;
        }

        Dialog<DisposalInput> dialog = new Dialog<>();
        dialog.setTitle("Dispose Stock Batch");
        dialog.setHeaderText("Dispose damaged or expired stock\nBatch: " + selected.batchNumber() + " (" + selected.medicineName() + ")\nAvailable: " + selected.quantity());

        ButtonType confirmButtonType = new ButtonType("Dispose", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(confirmButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(15, 20, 10, 10));

        TextField quantityField = new TextField();
        quantityField.setPromptText("Max: " + selected.quantity());

        ComboBox<String> reasonBox = new ComboBox<>();
        reasonBox.getItems().addAll("Expired batch", "Damaged packaging / seal broken", "Quality recall", "Contaminated / dropped");
        reasonBox.setValue("Expired batch");

        grid.add(new Label("Quantity to dispose:"), 0, 0);
        grid.add(quantityField, 1, 0);
        grid.add(new Label("Reason:"), 0, 1);
        grid.add(reasonBox, 1, 1);

        dialog.getDialogPane().setContent(grid);
        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == confirmButtonType) {
                return new DisposalInput(quantityField.getText(), reasonBox.getValue());
            }
            return null;
        });

        dialog.showAndWait().ifPresent(input -> {
            try {
                long disposalId = disposals.recordDisposal(selected.id(), input.quantity, LocalDate.now(), input.reason);
                refresh();
                statusLabel.setText("Recorded disposal #" + disposalId + " for batch " + selected.batchNumber() + ".");

                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Disposal Recorded");
                alert.setHeaderText("Stock Disposed Successfully");
                alert.setContentText("Disposal ID #" + disposalId + " logged in database.\nBatch stock decreased by " + input.quantity + " units.");
                alert.showAndWait();
            } catch (Exception e) {
                showError(e, "Disposal operation failed.");
            }
        });
    }

    @FXML
    private void createBackup() {
        try {
            List<InventoryBatch> currentItems = inventoryTable.getItems();
            File backupFile = backups.saveBackup("Inventory", currentItems);

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Backup Created");
            alert.setHeaderText("Serialized Backup Successful");
            alert.setContentText("Successfully serialized " + currentItems.size() + " inventory records to:\n" +
                    backupFile.getAbsolutePath() + "\n\n(Demonstrating Java Object Serialization from Unit 3).");
            alert.showAndWait();

            statusLabel.setText("Backup serialized to: " + backupFile.getName());
        } catch (Exception e) {
            showError(e, "Failed to create serialized backup.");
        }
    }

    private void showError(Exception error, String fallback) {
        String msg = error instanceof PharmacyException || error instanceof IllegalArgumentException
                ? error.getMessage() : Database.describeFailure(error);
        statusLabel.setText(msg != null ? msg : fallback);
    }

    private record DisposalInput(String quantity, String reason) { }
}
