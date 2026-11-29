package com.pharmacy.controller;

import com.pharmacy.db.Database;
import com.pharmacy.model.Customer;
import com.pharmacy.service.CustomerService;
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

public class CustomerController {
    @FXML private TableView<Customer> recordsTable;
    @FXML private TableColumn<Customer, String> nameColumn, phoneColumn, statusColumn;
    @FXML private TextField searchField, nameField, phoneField;
    @FXML private Button deactivateButton, reactivateButton;
    @FXML private CheckBox showInactiveCheckBox;
    @FXML private Label statusLabel;
    private final CustomerService service = new CustomerService();

    @FXML private void initialize() {
        recordsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        nameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().name()));
        phoneColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().phone()));
        statusColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().active() ? "Active" : "Inactive"));
        recordsTable.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, selected) -> select(selected));
        refresh();
    }
    @FXML private void search() { refresh(); }
    @FXML private void toggleInactive() { refresh(); }
    @FXML private void add() {
        try { service.add(nameField.getText(), phoneField.getText()); refreshAfterChange("Customer added."); }
        catch (Exception e) { showFailure(e); }
    }
    @FXML private void edit() {
        Customer selected = recordsTable.getSelectionModel().getSelectedItem();
        if (selected == null) { statusLabel.setText("Select a customer to edit."); return; }
        try { service.edit(selected.id(), nameField.getText(), phoneField.getText()); refreshAfterChange("Customer updated."); }
        catch (Exception e) { showFailure(e); }
    }
    @FXML private void deactivate() {
        Customer selected = recordsTable.getSelectionModel().getSelectedItem();
        if (selected == null || !selected.active()) return;
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "Deactivate " + selected.name() + "? It will remain in the database and be hidden from this list.", ButtonType.CANCEL, ButtonType.OK);
        confirmation.setTitle("Confirm deactivation"); confirmation.setHeaderText("Deactivate customer");
        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        try { service.deactivate(selected.id()); refreshAfterChange("Customer deactivated."); }
        catch (Exception e) { showFailure(e); }
    }
    @FXML private void clearForm() {
        recordsTable.getSelectionModel().clearSelection(); clearFields(); statusLabel.setText("Form and selection cleared.");
    }
    @FXML private void reactivate() {
        Customer selected = recordsTable.getSelectionModel().getSelectedItem();
        if (selected == null || selected.active()) return;
        try { service.reactivate(selected.id()); refreshAfterChange("Customer reactivated."); }
        catch (Exception e) { showFailure(e); }
    }
    private boolean refresh() {
        try { recordsTable.getItems().setAll(service.find(searchField.getText(), showInactiveCheckBox.isSelected())); return true; }
        catch (Exception e) { showFailure(e); return false; }
    }
    private void refreshAfterChange(String message) {
        recordsTable.getSelectionModel().clearSelection(); clearFields(); if (refresh()) statusLabel.setText(message);
    }
    private void select(Customer selected) {
        boolean hasSelection = selected != null;
        deactivateButton.setDisable(!hasSelection || !selected.active());
        reactivateButton.setDisable(!hasSelection || selected.active());
        if (selected == null) { clearFields(); return; }
        nameField.setText(selected.name()); phoneField.setText(selected.phone()); statusLabel.setText("Selected customer.");
    }
    private void clearFields() { nameField.clear(); phoneField.clear(); }
    private void showFailure(Exception error) {
        String message = (error instanceof com.pharmacy.exception.PharmacyException || error instanceof IllegalArgumentException)
                ? error.getMessage() : Database.describeFailure(error);
        statusLabel.setText(message == null ? "The operation failed." : message);
    }
}
