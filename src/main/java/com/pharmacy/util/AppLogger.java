package com.pharmacy.util;

import java.io.File;
import java.io.IOException;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Centralized logging utility using standard java.util.logging (JUL)
 * as taught in Unit 3 of UCS553.
 */
public final class AppLogger {
    private static boolean initialized = false;

    private AppLogger() {}

    public static synchronized void init() {
        if (initialized) return;
        try {
            File logDir = new File("logs");
            if (!logDir.exists()) {
                logDir.mkdirs();
            }
            FileHandler fileHandler = new FileHandler("logs/pharmacy.log", true);
            fileHandler.setFormatter(new SimpleFormatter());
            fileHandler.setLevel(Level.ALL);

            Logger rootLogger = Logger.getLogger("com.pharmacy");
            rootLogger.setLevel(Level.INFO);
            rootLogger.addHandler(fileHandler);
            initialized = true;
            rootLogger.info("Pharmacy Management System logger initialized successfully.");
        } catch (IOException e) {
            System.err.println("Could not initialize file logger: " + e.getMessage());
        }
    }

    public static Logger getLogger(Class<?> clazz) {
        if (!initialized) {
            init();
        }
        return Logger.getLogger(clazz.getName());
    }
}
