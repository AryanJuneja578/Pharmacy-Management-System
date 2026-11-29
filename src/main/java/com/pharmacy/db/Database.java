package com.pharmacy.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.util.Map;

/** Reads local connection settings and initializes the app schema without dropping data. */
public final class Database {
    private static final Path CONFIG_FILE = Path.of("db.properties");
    private static final String APP_DATABASE = "pharmacy";
    private Database() { }

    public static void initialize() throws SQLException, IOException {
        Properties settings = loadSettings();
        String url = requiredSetting(settings, "db.url");
        try (Connection connection = connect(url, requiredSetting(settings, "db.user"), requiredSetting(settings, "db.password"))) {
            verifyDatabase(connection, APP_DATABASE);
            verifyServerVersion(connection);
            applySchema(connection);
            verifySchema(connection);
        }
    }

    /** Test-only initializer: refuses to make schema changes outside pharmacy_test. */
    public static void initializeForTests(String url, String username, String password) throws SQLException, IOException {
        try (Connection connection = connect(url, username, password)) {
            verifyDatabase(connection, "pharmacy_test");
            verifyServerVersion(connection);
            applySchema(connection);
            verifySchema(connection);
        }
    }

    /**
     * Checks if db.properties exists and the test database is accessible.
     * Allows integration tests to skip cleanly in environments without a local MySQL instance.
     */
    public static boolean isTestDatabaseAvailable() {
        if (!Files.isRegularFile(CONFIG_FILE)) {
            return false;
        }
        try {
            Properties settings = loadSettings();
            String url = requiredSetting(settings, "db.test.url");
            String user = requiredSetting(settings, "db.user");
            String pass = requiredSetting(settings, "db.password");
            try (Connection conn = connect(url, user, pass)) {
                return true;
            }
        } catch (Exception e) {
            return false;
        }
    }

    public static Properties loadSettings() throws IOException {
        if (!Files.isRegularFile(CONFIG_FILE)) {
            throw new IOException("Missing db.properties. Copy db.properties.example to db.properties and set both local MySQL URLs and credentials.");
        }
        Properties settings = new Properties();
        try (InputStream input = Files.newInputStream(CONFIG_FILE)) { settings.load(input); }
        return settings;
    }

    public static String requiredSetting(Properties settings, String key) throws IOException {
        String value = settings.getProperty(key);
        if (value == null || value.isBlank() || (key.equals("db.password") && value.startsWith("REPLACE_"))) {
            throw new IOException("Set a valid '" + key + "' value in db.properties.");
        }
        return value.trim();
    }

    /** Opens a connection only when the configured app URL selects the production app schema. */
    public static Connection connectApplication() throws SQLException, IOException {
        Properties settings = loadSettings();
        Connection connection = connect(requiredSetting(settings, "db.url"),
                requiredSetting(settings, "db.user"), requiredSetting(settings, "db.password"));
        try {
            verifyDatabase(connection, "pharmacy");
            return connection;
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
    }

    public static Connection connect(String url, String username, String password) throws SQLException {
        Connection connection = DriverManager.getConnection(url, username, password);
        try (Statement statement = connection.createStatement()) {
            statement.execute("SET SESSION FOREIGN_KEY_CHECKS = 1");
            return connection;
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
    }

    public static void verifyDatabase(Connection connection, String expected) throws SQLException {
        try (Statement statement = connection.createStatement(); var result = statement.executeQuery("SELECT DATABASE()")) {
            if (!result.next() || !expected.equals(result.getString(1))) {
                throw new SQLException("Connected database must be '" + expected + "'. No database changes were made.");
            }
        }
    }

    public static String describeFailure(Exception error) {
        if (error instanceof SQLException sqlError) {
            String state = sqlError.getSQLState();
            if (state != null && state.startsWith("08")) return "MySQL is unavailable. Check that the server is running and db.url points to it.";
            if (state != null && state.startsWith("28")) return "MySQL rejected the login. Check db.user and db.password in db.properties.";
            String message = sqlError.getMessage();
            if (message != null && (message.startsWith("Existing MySQL schema is incompatible:")
                    || message.startsWith("MySQL 8.0.16 or newer is required;")
                    || message.startsWith("Could not interpret MySQL server version:"))) return message;
            if (state != null && state.startsWith("23")) return "MySQL rejected the change because of a database constraint. Check the record values and related records.";
            return "Database operation failed" + (state == null ? ". Check the database schema and user permissions." : " (SQL state " + state + "). Check the database schema and user permissions.");
        }
        return error.getMessage();
    }

    public static void verifyServerVersion(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement(); var result = statement.executeQuery("SELECT VERSION()")) {
            if (!result.next()) throw new SQLException("Could not read MySQL server version.");
            String reportedVersion = result.getString(1);
            if (reportedVersion.toLowerCase().contains("mariadb")) {
                throw new SQLException("MySQL 8.0.16 or newer is required; detected a MariaDB server.");
            }
            String version = reportedVersion.split("-")[0];
            String[] parts = version.split("\\.");
            try {
                int major = Integer.parseInt(parts[0]);
                int minor = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
                int patch = parts.length > 2 ? Integer.parseInt(parts[2].replaceAll("\\D.*$", "")) : 0;
                if (major < 8 || (major == 8 && minor == 0 && patch < 16)) {
                    throw new SQLException("MySQL 8.0.16 or newer is required; detected " + version + ".");
                }
            } catch (NumberFormatException e) {
                throw new SQLException("Could not interpret MySQL server version: " + version, e);
            }
        }
    }

    private static void applySchema(Connection connection) throws SQLException, IOException {
        String schema;
        try (InputStream input = Database.class.getResourceAsStream("/schema.sql")) {
            if (input == null) throw new IOException("schema.sql is missing from the application resources.");
            schema = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        try (Statement statement = connection.createStatement()) {
            for (String sql : schema.split(";")) if (!sql.isBlank()) statement.execute(sql);
        }
    }

    private static void verifySchema(Connection connection) throws SQLException {
        Map<String, Map<String, String>> expected = Map.of(
                "medicine", types("id", "bigint", "name", "varchar", "manufacturer", "varchar", "category", "varchar", "unit", "varchar", "reorder_level", "int", "active", "tinyint"),
                "batch", types("id", "bigint", "medicine_id", "bigint", "batch_number", "varchar", "mfg_date", "date", "expiry_date", "date", "quantity", "int", "purchase_price", "bigint", "selling_price", "bigint"),
                "supplier", types("id", "bigint", "name", "varchar", "phone", "varchar", "address", "varchar", "active", "tinyint"),
                "customer", types("id", "bigint", "name", "varchar", "phone", "varchar", "active", "tinyint"),
                "purchase", types("id", "bigint", "supplier_id", "bigint", "invoice_number", "varchar", "purchase_date", "date", "total", "bigint"),
                "purchase_item", types("id", "bigint", "purchase_id", "bigint", "batch_id", "bigint", "quantity", "int", "unit_price", "bigint"),
                "sale", types("id", "bigint", "customer_id", "bigint", "sale_date", "date", "total", "bigint"),
                "sale_item", types("id", "bigint", "sale_id", "bigint", "batch_id", "bigint", "quantity", "int", "unit_price", "bigint"),
                "stock_disposal", types("id", "bigint", "batch_id", "bigint", "quantity", "int", "disposal_date", "date", "reason", "varchar"));
        try (var query = connection.prepareStatement("SELECT table_name, engine FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = ?");
             var columns = connection.prepareStatement("SELECT column_name, data_type, column_key, extra FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = ?")) {
            for (var table : expected.entrySet()) {
                query.setString(1, table.getKey());
                try (var result = query.executeQuery()) {
                    if (!result.next()) throw schemaMismatch(table.getKey(), "table is missing");
                    if (!"InnoDB".equalsIgnoreCase(result.getString("engine"))) throw schemaMismatch(table.getKey(), "table must use InnoDB");
                }
                columns.setString(1, table.getKey());
                Map<String, String> actual = new java.util.HashMap<>();
                boolean primaryAutoIncrementId = false;
                try (var result = columns.executeQuery()) {
                    while (result.next()) {
                        String column = result.getString("column_name");
                        actual.put(column, result.getString("data_type").toLowerCase());
                        String extra = result.getString("extra");
                        if (column.equals("id") && "PRI".equals(result.getString("column_key"))
                                && extra != null && extra.contains("auto_increment")) primaryAutoIncrementId = true;
                    }
                }
                if (!actual.equals(table.getValue())) throw schemaMismatch(table.getKey(), "expected column types " + table.getValue() + " but found " + actual);
                if (!primaryAutoIncrementId) throw schemaMismatch(table.getKey(), "must have an auto-increment primary key named id");
                verifyConstraintCounts(connection, table.getKey());
            }
        }
    }

    private static void verifyConstraintCounts(Connection connection, String table) throws SQLException {
        Map<String, Map<String, Integer>> expected = Map.of(
                "medicine", Map.of("CHECK", 2), "batch", Map.of("FOREIGN KEY", 1, "UNIQUE", 1, "CHECK", 4),
                "supplier", Map.of("CHECK", 1), "customer", Map.of("CHECK", 1),
                "purchase", Map.of("FOREIGN KEY", 1, "CHECK", 1),
                "purchase_item", Map.of("FOREIGN KEY", 2, "CHECK", 2),
                "sale", Map.of("FOREIGN KEY", 1, "CHECK", 1),
                "sale_item", Map.of("FOREIGN KEY", 2, "CHECK", 2),
                "stock_disposal", Map.of("FOREIGN KEY", 1, "CHECK", 1));
        Map<String, Integer> actual = new java.util.HashMap<>();
        try (var query = connection.prepareStatement("SELECT constraint_type, COUNT(*) AS total FROM information_schema.table_constraints WHERE table_schema = DATABASE() AND table_name = ? AND constraint_type IN ('FOREIGN KEY', 'UNIQUE', 'CHECK') GROUP BY constraint_type")) {
            query.setString(1, table);
            try (var result = query.executeQuery()) { while (result.next()) actual.put(result.getString("constraint_type"), result.getInt("total")); }
        }
        if (!actual.equals(expected.get(table))) throw schemaMismatch(table, "has constraints " + actual + " but expected " + expected.get(table));
    }

    private static Map<String, String> types(String... columnAndTypePairs) {
        Map<String, String> result = new java.util.HashMap<>();
        for (int i = 0; i < columnAndTypePairs.length; i += 2) result.put(columnAndTypePairs[i], columnAndTypePairs[i + 1]);
        return Map.copyOf(result);
    }

    private static SQLException schemaMismatch(String table, String problem) {
        return new SQLException("Existing MySQL schema is incompatible: table '" + table + "' " + problem + ". No tables were dropped; review or migrate this database manually.");
    }
}
