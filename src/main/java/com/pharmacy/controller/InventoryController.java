package com.pharmacy.controller;

import com.pharmacy.db.Database;
import com.pharmacy.model.InventoryBatch;
import com.pharmacy.service.InventoryService;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.time.LocalDate;

public class InventoryController {
    @FXML private TableView<InventoryBatch> inventoryTable;
    @FXML private TableColumn<InventoryBatch, String> medicineColumn, batchColumn;
    @FXML private TableColumn<InventoryBatch, LocalDate> mfgDateColumn, expiryDateColumn;
    @FXML private TableColumn<InventoryBatch, Number> quantityColumn;
    @FXML private Label statusLabel;

    private final InventoryService inventory = new InventoryService();

    @FXML private void initialize() {
        inventoryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        medicineColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().medicineName()));
        batchColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().batchNumber()));
        mfgDateColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().mfgDate()));
        expiryDateColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().expiryDate()));
        quantityColumn.setCellValueFactory(cell -> new ReadOnlyIntegerWrapper(cell.getValue().quantity()));
        refresh();
    }

    private void refresh() {
        try {
            inventoryTable.getItems().setAll(inventory.findAll());
            statusLabel.setText(inventoryTable.getItems().size() + " batches.");
        } catch (Exception e) {
            String message = Database.describeFailure(e);
            statusLabel.setText(message == null ? "Inventory could not be loaded." : message);
        }
    }
}
