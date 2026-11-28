package com.pharmacy.controller;

import com.pharmacy.db.Database;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.Parent;
import javafx.scene.layout.StackPane;

import java.io.IOException;

public class MainController {
    @FXML private StackPane contentArea;

    @FXML private void initialize() { showPlaceholder("Dashboard"); }
    @FXML private void showDashboard() { loadScreen("/fxml/dashboard-view.fxml"); }
    @FXML private void showMedicines() { loadScreen("/fxml/medicine-view.fxml"); }
    @FXML private void showSuppliers() { loadScreen("/fxml/supplier-view.fxml"); }
    @FXML private void showCustomers() { showPlaceholder("Customers"); }
    @FXML private void showPurchases() { loadScreen("/fxml/purchase-view.fxml"); }
    @FXML private void showInventory() { loadScreen("/fxml/inventory-view.fxml"); }
    @FXML private void showSales() { loadScreen("/fxml/sales-view.fxml"); }
    @FXML private void showReports() { showPlaceholder("Reports"); }

    private void loadScreen(String resource) {
        try {
            Parent screen = FXMLLoader.load(MainController.class.getResource(resource));
            contentArea.getChildren().clear();
            contentArea.getChildren().add(screen);
        } catch (IOException | RuntimeException e) {
            Label error = new Label("Could not open this screen: " + Database.describeFailure(e));
            error.setWrapText(true);
            contentArea.getChildren().setAll(error);
        }
    }

    private void showPlaceholder(String name) {
        Label placeholder = new Label(name + " screen placeholder");
        placeholder.setStyle("-fx-font-size: 24px; -fx-text-fill: #667085;");
        contentArea.getChildren().setAll(placeholder);
    }
}
