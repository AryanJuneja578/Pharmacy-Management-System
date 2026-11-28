package com.pharmacy.controller;

import com.pharmacy.db.Database;
import com.pharmacy.model.DashboardBatch;
import com.pharmacy.model.LowStockMedicine;
import com.pharmacy.service.DashboardService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.beans.property.ReadOnlyObjectWrapper;

public class DashboardController {
    @FXML private TableView<LowStockMedicine> lowStockTable;
    @FXML private TableColumn<LowStockMedicine, String> lowNameColumn;
    @FXML private TableColumn<LowStockMedicine, String> lowUnitColumn;
    @FXML private TableColumn<LowStockMedicine, Integer> reorderColumn;
    @FXML private TableColumn<LowStockMedicine, Long> stockColumn;
    @FXML private TableView<DashboardBatch> expiredTable;
    @FXML private TableColumn<DashboardBatch, String> expiredMedicineColumn;
    @FXML private TableColumn<DashboardBatch, String> expiredBatchColumn;
    @FXML private TableColumn<DashboardBatch, java.time.LocalDate> expiredDateColumn;
    @FXML private TableColumn<DashboardBatch, Integer> expiredQuantityColumn;
    @FXML private TableView<DashboardBatch> expiringTable;
    @FXML private TableColumn<DashboardBatch, String> soonMedicineColumn;
    @FXML private TableColumn<DashboardBatch, String> soonBatchColumn;
    @FXML private TableColumn<DashboardBatch, java.time.LocalDate> soonDateColumn;
    @FXML private TableColumn<DashboardBatch, Integer> soonQuantityColumn;
    @FXML private Label errorLabel;
    private final DashboardService dashboard = new DashboardService();

    @FXML private void initialize() {
        lowNameColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().name()));
        lowUnitColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().unit()));
        reorderColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().reorderLevel()));
        stockColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().sellableQuantity()));
        setBatchColumns(expiredMedicineColumn, expiredBatchColumn, expiredDateColumn, expiredQuantityColumn);
        setBatchColumns(soonMedicineColumn, soonBatchColumn, soonDateColumn, soonQuantityColumn);
        refresh();
    }

    @FXML private void refresh() {
        try {
            var data = dashboard.load();
            lowStockTable.setItems(FXCollections.observableArrayList(data.lowStock()));
            expiredTable.setItems(FXCollections.observableArrayList(data.expired()));
            expiringTable.setItems(FXCollections.observableArrayList(data.expiringSoon()));
            errorLabel.setText("");
        } catch (Exception e) { errorLabel.setText(Database.describeFailure(e)); }
    }

    private static void setBatchColumns(TableColumn<DashboardBatch, String> medicine,
            TableColumn<DashboardBatch, String> batch, TableColumn<DashboardBatch, java.time.LocalDate> expiry,
            TableColumn<DashboardBatch, Integer> quantity) {
        medicine.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().medicineName()));
        batch.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().batchNumber()));
        expiry.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().expiryDate()));
        quantity.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().quantity()));
    }
}
