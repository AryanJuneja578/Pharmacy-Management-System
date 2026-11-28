package com.pharmacy;

import com.pharmacy.db.Database;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

public class Main extends Application {
    @Override
    public void start(Stage stage) throws Exception {
        try {
            Database.initialize();
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Database setup failed");
            alert.setHeaderText("Could not connect to or initialize MySQL.");
            alert.setContentText(Database.describeFailure(e));
            alert.showAndWait();
            javafx.application.Platform.exit();
            return;
        }
        FXMLLoader loader = new FXMLLoader(Main.class.getResource("/fxml/main-view.fxml"));
        stage.setTitle("Pharmacy Management System");
        stage.setMinWidth(800);
        stage.setMinHeight(500);
        stage.setScene(new Scene(loader.load(), 1000, 650));
        stage.show();
    }

    public static void main(String[] args) { launch(args); }
}
