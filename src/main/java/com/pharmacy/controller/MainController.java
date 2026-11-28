package com.pharmacy.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;

public class MainController {
    @FXML private Label screenTitle;
    @FXML private Label screenMessage;
    @FXML private void initialize() { showScreen("Dashboard"); }
    @FXML private void showDashboard() { showScreen("Dashboard"); }
    @FXML private void showMedicines() { showScreen("Medicines"); }
    @FXML private void showSuppliers() { showScreen("Suppliers"); }
    @FXML private void showCustomers() { showScreen("Customers"); }
    @FXML private void showPurchases() { showScreen("Purchases"); }
    @FXML private void showInventory() { showScreen("Inventory"); }
    @FXML private void showSales() { showScreen("Sales"); }
    @FXML private void showReports() { showScreen("Reports"); }
    private void showScreen(String name) {
        screenTitle.setText(name);
        screenMessage.setText(name + " screen placeholder");
    }
}
