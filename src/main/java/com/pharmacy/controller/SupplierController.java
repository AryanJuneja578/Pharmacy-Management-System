package com.pharmacy.controller;

import com.pharmacy.db.Database;
import com.pharmacy.model.Supplier;
import com.pharmacy.service.SupplierService;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.CheckBox;

public class SupplierController {
    @FXML private TableView<Supplier> recordsTable;
    @FXML private TableColumn<Supplier, String> nameColumn, phoneColumn, addressColumn, statusColumn;
    @FXML private TextField searchField, nameField, phoneField, addressField;
    @FXML private Button deactivateButton, reactivateButton;
    @FXML private CheckBox showInactiveCheckBox;
    @FXML private Label statusLabel;

    private final SupplierService service = new SupplierService();

    @FXML private void initialize() {
        recordsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        nameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().name()));
        phoneColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().phone()));
        addressColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().address()));
        statusColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().active() ? "Active" : "Inactive"));
        recordsTable.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, selected) -> select(selected));
        refresh();
    }

    @FXML private void search() { refresh(); }
    @FXML private void toggleInactive() { refresh(); }

    @FXML private void add() {
        try {
            service.add(nameField.getText(), phoneField.getText(), addressField.getText());
            refreshAfterChange("Supplier added.");
        } catch (Exception e) { showFailure(e); }
    }

    @FXML private void edit() {
        Supplier selected = recordsTable.getSelectionModel().getSelectedItem();
        if (selected == null) { statusLabel.setText("Select a supplier to edit."); return; }
        try {
            service.edit(selected.id(), nameField.getText(), phoneField.getText(), addressField.getText());
            refreshAfterChange("Supplier updated.");
        } catch (Exception e) { showFailure(e); }
    }

    @FXML private void deactivate() {
        Supplier selected = recordsTable.getSelectionModel().getSelectedItem();
        if (selected == null || !selected.active()) return;
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "Deactivate " + selected.name() + "? It will remain in the database and be hidden from this list.", ButtonType.CANCEL, ButtonType.OK);
        confirmation.setTitle("Confirm deactivation");
        confirmation.setHeaderText("Deactivate supplier");
        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        try { service.deactivate(selected.id()); refreshAfterChange("Supplier deactivated."); }
        catch (Exception e) { showFailure(e); }
    }

    @FXML private void clearForm() {
        recordsTable.getSelectionModel().clearSelection();
        clearFields();
        statusLabel.setText("Form and selection cleared.");
    }

    @FXML private void reactivate() {
        Supplier selected = recordsTable.getSelectionModel().getSelectedItem();
        if (selected == null || selected.active()) return;
        try { service.reactivate(selected.id()); refreshAfterChange("Supplier reactivated."); }
        catch (Exception e) { showFailure(e); }
    }

    private boolean refresh() {
        try {
            recordsTable.getItems().setAll(service.find(searchField.getText(), showInactiveCheckBox.isSelected()));
            return true;
        } catch (Exception e) { showFailure(e); return false; }
    }

    private void refreshAfterChange(String message) {
        recordsTable.getSelectionModel().clearSelection();
        clearFields();
        if (refresh()) statusLabel.setText(message);
    }

    private void select(Supplier selected) {
        boolean hasSelection = selected != null;
        deactivateButton.setDisable(!hasSelection || !selected.active());
        reactivateButton.setDisable(!hasSelection || selected.active());
        if (!hasSelection) { clearFields(); return; }
        nameField.setText(selected.name()); phoneField.setText(selected.phone()); addressField.setText(selected.address());
        statusLabel.setText("Selected supplier.");
    }

    private void clearFields() { nameField.clear(); phoneField.clear(); addressField.clear(); }

    private void showFailure(Exception error) {
        String message = (error instanceof com.pharmacy.exception.PharmacyException || error instanceof IllegalArgumentException)
                ? error.getMessage() : Database.describeFailure(error);
        statusLabel.setText(message == null ? "The operation failed." : message);
    }
}
