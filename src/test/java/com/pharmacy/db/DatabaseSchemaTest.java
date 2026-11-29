package com.pharmacy.db;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseSchemaTest {
    private static String testUrl;
    private static String username;
    private static String password;

    @BeforeAll
    static void connectOnlyToTestDatabase() throws Exception {
        Assumptions.assumeTrue(Database.isTestDatabaseAvailable(),
                "Skipping MySQL schema test: db.properties missing or database server unreachable.");
        Properties properties = Database.loadSettings();
        testUrl = Database.requiredSetting(properties, "db.test.url");
        username = Database.requiredSetting(properties, "db.user");
        password = Database.requiredSetting(properties, "db.password");
        assertTrue(testUrl.matches("jdbc:mysql://[^/]+/pharmacy_test(?:\\?.*)?"),
                "db.test.url must explicitly select pharmacy_test; no connection was opened.");

        // Verify the actual connected schema before schema setup or any test data changes.
        try (Connection connection = Database.connect(testUrl, username, password)) {
            Database.verifyDatabase(connection, "pharmacy_test");
            Database.verifyServerVersion(connection);
        }
        Database.initializeForTests(testUrl, username, password);
    }

    @Test
    void createsSchemaAndRepeatStartupPreservesExistingRows() throws Exception {
        String marker = "foundation-test-" + UUID.randomUUID();
        try (Connection connection = testConnection()) {
            try (var insert = connection.prepareStatement("INSERT INTO supplier(name, phone, address) VALUES (?, 'test', 'test')")) {
                insert.setString(1, marker);
                insert.executeUpdate();
            }
            connection.commit();
        }
        Database.initializeForTests(testUrl, username, password);
        try (Connection connection = testConnection();
             var query = connection.prepareStatement("SELECT COUNT(*) FROM supplier WHERE name = ?")) {
            query.setString(1, marker);
            try (var result = query.executeQuery()) { assertTrue(result.next()); assertEquals(1, result.getInt(1)); }
        }
        // Cleanup is allowed only after confirming the live connection is pharmacy_test.
        try (Connection connection = testConnection(); Statement statement = connection.createStatement()) {
            Database.verifyDatabase(connection, "pharmacy_test");
            try (var delete = connection.prepareStatement("DELETE FROM supplier WHERE name = ?")) {
                delete.setString(1, marker);
                delete.executeUpdate();
            }
            connection.commit();
        }
        assertTablesExist();
    }

    @Test
    void foreignKeysRejectMissingParents() throws Exception {
        try (Connection connection = testConnection(); Statement statement = connection.createStatement()) {
            assertThrows(SQLException.class, () -> statement.executeUpdate(
                    "INSERT INTO batch(medicine_id,batch_number,mfg_date,expiry_date,quantity,purchase_price,selling_price) " +
                    "VALUES (-999999,'fk-check','2026-01-01','2027-01-01',0,0,0)"));
        }
    }

    @Test
    void batchQuantityAndDateConstraintsAreEnforced() throws Exception {
        try (Connection connection = testConnection()) {
            long medicineId;
            try (var insert = connection.prepareStatement("INSERT INTO medicine(name,manufacturer,category,unit,reorder_level) VALUES ('Test','Test','Test','unit',0)", Statement.RETURN_GENERATED_KEYS)) {
                insert.executeUpdate();
                try (var keys = insert.getGeneratedKeys()) { assertTrue(keys.next()); medicineId = keys.getLong(1); }
            }
            String insertSql = "INSERT INTO batch(medicine_id,batch_number,mfg_date,expiry_date,quantity,purchase_price,selling_price) VALUES (?,?,?,?,?,?,?)";
            try (var insert = connection.prepareStatement(insertSql)) {
                insert.setLong(1, medicineId); insert.setString(2, "negative"); insert.setDate(3, java.sql.Date.valueOf("2026-01-01"));
                insert.setDate(4, java.sql.Date.valueOf("2027-01-01")); insert.setInt(5, -1); insert.setLong(6, 0); insert.setLong(7, 0);
                assertThrows(SQLException.class, insert::executeUpdate);
            }
            try (var insert = connection.prepareStatement(insertSql)) {
                insert.setLong(1, medicineId); insert.setString(2, "bad-date"); insert.setDate(3, java.sql.Date.valueOf("2027-01-01"));
                insert.setDate(4, java.sql.Date.valueOf("2026-01-01")); insert.setInt(5, 0); insert.setLong(6, 0); insert.setLong(7, 0);
                assertThrows(SQLException.class, insert::executeUpdate);
            }
            // Transaction rollback removes the parent row and any accidental inserts.
            connection.rollback();
        }
    }

    @Test
    void itemAndDisposalQuantitiesMustBePositive() throws Exception {
        try (Connection connection = testConnection(); Statement statement = connection.createStatement()) {
            long medicineId;
            try (var insert = connection.prepareStatement("INSERT INTO medicine(name,manufacturer,category,unit,reorder_level) VALUES ('ItemTest','Test','Test','unit',0)", Statement.RETURN_GENERATED_KEYS)) {
                insert.executeUpdate(); try (var keys = insert.getGeneratedKeys()) { assertTrue(keys.next()); medicineId = keys.getLong(1); }
            }
            long batchId;
            try (var insert = connection.prepareStatement("INSERT INTO batch(medicine_id,batch_number,mfg_date,expiry_date,quantity,purchase_price,selling_price) VALUES (?, 'item-test', '2026-01-01','2027-01-01',1,0,0)", Statement.RETURN_GENERATED_KEYS)) {
                insert.setLong(1, medicineId); insert.executeUpdate();
                try (var keys = insert.getGeneratedKeys()) { assertTrue(keys.next()); batchId = keys.getLong(1); }
            }
            long supplierId;
            try (var insert = connection.prepareStatement("INSERT INTO supplier(name,phone,address) VALUES ('ItemTest','test','test')", Statement.RETURN_GENERATED_KEYS)) {
                insert.executeUpdate(); try (var keys = insert.getGeneratedKeys()) { assertTrue(keys.next()); supplierId = keys.getLong(1); }
            }
            long purchaseId;
            try (var insert = connection.prepareStatement("INSERT INTO purchase(supplier_id,invoice_number,purchase_date,total) VALUES (?, 'test', '2026-01-01',0)", Statement.RETURN_GENERATED_KEYS)) {
                insert.setLong(1, supplierId); insert.executeUpdate(); try (var keys = insert.getGeneratedKeys()) { assertTrue(keys.next()); purchaseId = keys.getLong(1); }
            }
            long saleId;
            try (var insert = connection.prepareStatement("INSERT INTO sale(customer_id,sale_date,total) VALUES (NULL,'2026-01-01',0)", Statement.RETURN_GENERATED_KEYS)) {
                insert.executeUpdate(); try (var keys = insert.getGeneratedKeys()) { assertTrue(keys.next()); saleId = keys.getLong(1); }
            }
            try (var insert = connection.prepareStatement("INSERT INTO purchase_item(purchase_id,batch_id,quantity,unit_price) VALUES (?, ?, 0, 0)")) {
                insert.setLong(1, purchaseId); insert.setLong(2, batchId); assertThrows(SQLException.class, insert::executeUpdate);
            }
            try (var insert = connection.prepareStatement("INSERT INTO sale_item(sale_id,batch_id,quantity,unit_price) VALUES (?, ?, -1, 0)")) {
                insert.setLong(1, saleId); insert.setLong(2, batchId); assertThrows(SQLException.class, insert::executeUpdate);
            }
            try (var insert = connection.prepareStatement("INSERT INTO stock_disposal(batch_id,quantity,disposal_date,reason) VALUES (?, 0,'2026-01-01','test')")) {
                insert.setLong(1, batchId); assertThrows(SQLException.class, insert::executeUpdate);
            }
            connection.rollback();
        }
    }

    private static Connection testConnection() throws Exception {
        Connection connection = Database.connect(testUrl, username, password);
        Database.verifyDatabase(connection, "pharmacy_test");
        connection.setAutoCommit(false);
        return connection;
    }

    private static void assertTablesExist() throws Exception {
        try (Connection connection = testConnection(); var query = connection.prepareStatement(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name IN " +
                        "('medicine','batch','supplier','customer','purchase','purchase_item','sale','sale_item','stock_disposal')");
             var result = query.executeQuery()) {
            assertTrue(result.next());
            assertEquals(9, result.getInt(1));
        }
    }
}
