package com.pharmacy.controller;

import com.pharmacy.db.Database;
import com.pharmacy.model.Medicine;
import com.pharmacy.service.MedicineService;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;

public class MedicineController {
    @FXML private TableView<Medicine> recordsTable;
    @FXML private TableColumn<Medicine, String> nameColumn, manufacturerColumn, categoryColumn, unitColumn, statusColumn;
    @FXML private TableColumn<Medicine, Number> reorderLevelColumn;
    @FXML private TextField searchField, nameField, manufacturerField, categoryField, unitField, reorderLevelField;
    @FXML private Button deactivateButton, reactivateButton;
    @FXML private CheckBox showInactiveCheckBox;
    @FXML private Label statusLabel;

    private final MedicineService service = new MedicineService();

    @FXML private void initialize() {
        recordsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        nameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().name()));
        manufacturerColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().manufacturer()));
        categoryColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().category()));
        unitColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().unit()));
        reorderLevelColumn.setCellValueFactory(cell -> new javafx.beans.property.ReadOnlyIntegerWrapper(cell.getValue().reorderLevel()));
        statusColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().active() ? "Active" : "Inactive"));
        recordsTable.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, selected) -> select(selected));
        refresh();
    }

    @FXML private void search() { refresh(); }
    @FXML private void toggleInactive() { refresh(); }

    @FXML private void add() {
        try {
            service.add(nameField.getText(), manufacturerField.getText(), categoryField.getText(), unitField.getText(), reorderLevelField.getText());
            refreshAfterChange("Medicine added.");
        } catch (Exception e) { showFailure(e); }
    }

    @FXML private void edit() {
        Medicine selected = recordsTable.getSelectionModel().getSelectedItem();
        if (selected == null) { statusLabel.setText("Select a medicine to edit."); return; }
        try {
            service.edit(selected.id(), nameField.getText(), manufacturerField.getText(), categoryField.getText(), unitField.getText(), reorderLevelField.getText());
            refreshAfterChange("Medicine updated.");
        } catch (Exception e) { showFailure(e); }
    }

    @FXML private void deactivate() {
        Medicine selected = recordsTable.getSelectionModel().getSelectedItem();
        if (selected == null || !selected.active()) return;
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "Deactivate " + selected.name() + "? It will remain in the database and be hidden from this list.", ButtonType.CANCEL, ButtonType.OK);
        confirmation.setTitle("Confirm deactivation");
        confirmation.setHeaderText("Deactivate medicine");
        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        try { service.deactivate(selected.id()); refreshAfterChange("Medicine deactivated."); }
        catch (Exception e) { showFailure(e); }
    }

    @FXML private void clearForm() {
        recordsTable.getSelectionModel().clearSelection();
        clearFields();
        statusLabel.setText("Form and selection cleared.");
    }

    @FXML private void reactivate() {
        Medicine selected = recordsTable.getSelectionModel().getSelectedItem();
        if (selected == null || selected.active()) return;
        try { service.reactivate(selected.id()); refreshAfterChange("Medicine reactivated."); }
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

    private void select(Medicine selected) {
        boolean hasSelection = selected != null;
        deactivateButton.setDisable(!hasSelection || !selected.active());
        reactivateButton.setDisable(!hasSelection || selected.active());
        if (!hasSelection) { clearFields(); return; }
        nameField.setText(selected.name()); manufacturerField.setText(selected.manufacturer());
        categoryField.setText(selected.category()); unitField.setText(selected.unit());
        reorderLevelField.setText(Integer.toString(selected.reorderLevel()));
        statusLabel.setText("Selected medicine.");
    }

    private void clearFields() {
        nameField.clear(); manufacturerField.clear(); categoryField.clear(); unitField.clear(); reorderLevelField.clear();
    }

    private void showFailure(Exception error) {
        String message = (error instanceof com.pharmacy.exception.PharmacyException || error instanceof IllegalArgumentException)
                ? error.getMessage() : Database.describeFailure(error);
        statusLabel.setText(message == null ? "The operation failed." : message);
    }
}
