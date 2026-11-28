package com.pharmacy;

import com.pharmacy.dao.DaoFactory;
import com.pharmacy.db.Database;
import com.pharmacy.util.AppLogger;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

import java.util.logging.Logger;

/**
 * Entry point for the Pharmacy Management System JavaFX application.
 * Manages database initialization with a graceful fallback to Demo/Offline mode.
 */
public class Main extends Application {
    private static final Logger logger = AppLogger.getLogger(Main.class);

    @Override
    public void start(Stage stage) throws Exception {
        AppLogger.init();
        try {
            Database.initialize();
            DaoFactory.setDemoMode(false);
            logger.info("Connected to MySQL database successfully.");
        } catch (Exception e) {
            logger.warning("Could not connect to MySQL: " + e.getMessage());
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Database Notice");
            alert.setHeaderText("MySQL server is not accessible.");
            alert.setContentText("Could not connect to MySQL:\n" + Database.describeFailure(e) +
                    "\n\nWould you like to start in Offline / Demo Mode with sample pharmacy data?");

            ButtonType demoButton = new ButtonType("Launch Demo Mode", ButtonBar.ButtonData.OK_DONE);
            ButtonType exitButton = new ButtonType("Exit Application", ButtonBar.ButtonData.CANCEL_CLOSE);
            alert.getButtonTypes().setAll(demoButton, exitButton);

            var choice = alert.showAndWait().orElse(exitButton);
            if (choice == demoButton) {
                DaoFactory.setDemoMode(true);
            } else {
                javafx.application.Platform.exit();
                return;
            }
        }

        FXMLLoader loader = new FXMLLoader(Main.class.getResource("/fxml/main-view.fxml"));
        stage.setTitle(DaoFactory.isDemoMode()
                ? "Pharmacy Management System (Demo / Offline Mode)"
                : "Pharmacy Management System");
        stage.setMinWidth(800);
        stage.setMinHeight(500);
        stage.setScene(new Scene(loader.load(), 1000, 650));
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
