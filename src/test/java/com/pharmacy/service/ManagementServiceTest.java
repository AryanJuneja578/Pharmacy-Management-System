package com.pharmacy.service;

import com.pharmacy.dao.CustomerDao;
import com.pharmacy.dao.JdbcCustomerDao;
import com.pharmacy.dao.JdbcMedicineDao;
import com.pharmacy.dao.JdbcSupplierDao;
import com.pharmacy.dao.MedicineDao;
import com.pharmacy.dao.SupplierDao;
import com.pharmacy.db.ConnectionProvider;
import com.pharmacy.db.Database;
import com.pharmacy.model.Medicine;
import com.pharmacy.model.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ManagementServiceTest {
    private static final String TEST_PREFIX = "__management_test_";
    private static MedicineService medicines;
    private static SupplierService suppliers;
    private static CustomerService customers;
    private static String testUrl;
    private static String username;
    private static String password;

    private final List<String> medicineNames = new ArrayList<>();
    private final List<String> supplierNames = new ArrayList<>();
    private final List<String> customerNames = new ArrayList<>();

    @BeforeAll
    static void setUpTestDatabase() throws Exception {
        Assumptions.assumeTrue(Database.isTestDatabaseAvailable(),
                "Skipping MySQL management test: db.properties missing or database server unreachable.");
        Properties settings = Database.loadSettings();
        testUrl = Database.requiredSetting(settings, "db.test.url");
        username = Database.requiredSetting(settings, "db.user");
        password = Database.requiredSetting(settings, "db.password");
        assertTrue(testUrl.matches("jdbc:mysql://[^/]+/pharmacy_test(?:\\?.*)?"),
                "db.test.url must explicitly select pharmacy_test; no connection was opened.");

        // Check the actual database before schema initialization or any test writes.
        try (Connection connection = openVerifiedTestConnection()) {
            Database.verifyServerVersion(connection);
        }
        Database.initializeForTests(testUrl, username, password);
        ConnectionProvider verifiedTestConnections = ManagementServiceTest::openVerifiedTestConnection;
        medicines = new MedicineService(new JdbcMedicineDao(verifiedTestConnections));
        suppliers = new SupplierService(new JdbcSupplierDao(verifiedTestConnections));
        customers = new CustomerService(new JdbcCustomerDao(verifiedTestConnections));
    }

    @AfterEach
    void removeOnlyThisTestRows() throws Exception {
        try (Connection connection = openVerifiedTestConnection()) {
            deleteByNames(connection, "medicine", medicineNames);
            deleteByNames(connection, "supplier", supplierNames);
            deleteByNames(connection, "customer", customerNames);
        }
    }

    @Test
    void medicineValidationRequiresTextAndNonnegativeWholeReorderLevel() {
        assertThrows(IllegalArgumentException.class, () -> medicines.add(" ", "Maker", "Tablets", "strip", "0"));
        assertThrows(IllegalArgumentException.class, () -> medicines.add("Drug", " ", "Tablets", "strip", "0"));
        assertThrows(IllegalArgumentException.class, () -> medicines.add("Drug", "Maker", "Tablets", "strip", "-1"));
        assertThrows(IllegalArgumentException.class, () -> medicines.add("Drug", "Maker", "Tablets", "strip", "1.5"));
        assertThrows(IllegalArgumentException.class, () -> medicines.add("x".repeat(201), "Maker", "Tablets", "strip", "0"));
    }

    @Test
    void medicineCanBeAddedEditedSearchedAndDeactivated() throws Exception {
        String name = uniqueName(); medicineNames.add(name);
        long id = medicines.add("  " + name + "  ", " Maker ", " Tablets ", " strip ", " 2 ");
        assertEquals(1, medicines.find(name).size());
        Medicine added = medicines.find(name).getFirst();
        assertEquals(name, added.name());
        assertEquals("Maker", added.manufacturer());

        medicines.edit(id, name, "Maker", "Capsules", "bottle", "5");
        Medicine edited = medicines.find(name).getFirst();
        assertEquals("Capsules", edited.category());
        assertEquals("bottle", edited.unit());
        assertEquals(5, edited.reorderLevel());

        medicines.deactivate(id);
        assertTrue(medicines.find(name).isEmpty());
        assertFalse(medicines.find(name, true).getFirst().active());
        medicines.reactivate(id);
        assertTrue(medicines.find(name).getFirst().active());
    }

    @Test
    void duplicateMedicineIsRejectedEvenWhenExistingRecordIsInactive() throws Exception {
        String name = uniqueName(); medicineNames.add(name);
        long id = medicines.add(name, "Maker", "Tablets", "strip", "0");
        medicines.deactivate(id);
        assertThrows(IllegalArgumentException.class, () -> medicines.add(" " + name.toUpperCase() + " ", " maker ", "Other", "box", "0"));
    }

    @Test
    void supplierValidationChecksRequiredFieldsPhoneAndColumnLengths() {
        assertThrows(IllegalArgumentException.class, () -> suppliers.add(" ", "1234567", "Address"));
        assertThrows(IllegalArgumentException.class, () -> suppliers.add("Supplier", "123456", "Address"));
        assertThrows(IllegalArgumentException.class, () -> suppliers.add("Supplier", "1234567x", "Address"));
        assertThrows(IllegalArgumentException.class, () -> suppliers.add("x".repeat(201), "1234567", "Address"));
        assertThrows(IllegalArgumentException.class, () -> suppliers.add("Supplier", "1234567", "x".repeat(501)));
        assertThrows(IllegalArgumentException.class, () -> suppliers.add("Supplier", "+" + "1".repeat(16), "Address"));
    }

    @Test
    void supplierCanBeAddedEditedSearchedAndDeactivated() throws Exception {
        String name = uniqueName(); supplierNames.add(name);
        long id = suppliers.add(" " + name + " ", " +1 234-567-890 ", " Warehouse ");
        Supplier added = suppliers.find(name).getFirst();
        assertEquals(name, added.name());
        assertEquals("+1 234-567-890", added.phone());
        assertEquals("Warehouse", added.address());

        suppliers.edit(id, name, "987-654-3210", "Main office");
        Supplier edited = suppliers.find(name).getFirst();
        assertEquals("987-654-3210", edited.phone());
        assertEquals("Main office", edited.address());

        suppliers.deactivate(id);
        assertTrue(suppliers.find(name).isEmpty());
        assertFalse(suppliers.find(name, true).getFirst().active());
        suppliers.reactivate(id);
        assertTrue(suppliers.find(name).getFirst().active());
    }

    @Test
    void duplicateSupplierIsRejectedEvenWhenExistingRecordIsInactive() throws Exception {
        String name = uniqueName(); supplierNames.add(name);
        long id = suppliers.add(name, "+1 222-333-4444", "Address");
        suppliers.deactivate(id);
        assertThrows(IllegalArgumentException.class, () -> suppliers.add(" " + name.toUpperCase() + " ", " +1 222-333-4444 ", "Other address"));
    }

    @Test
    void customerValidationRequiresNameAndValidPhone() {
        assertThrows(IllegalArgumentException.class, () -> customers.add(" ", "1234567"));
        assertThrows(IllegalArgumentException.class, () -> customers.add("Customer", " "));
        assertThrows(IllegalArgumentException.class, () -> customers.add("Customer", "123456"));
        assertThrows(IllegalArgumentException.class, () -> customers.add("Customer", "1234567x"));
        assertThrows(IllegalArgumentException.class, () -> customers.add("x".repeat(201), "1234567"));
        assertThrows(IllegalArgumentException.class, () -> customers.add("Customer", "+" + "1".repeat(16)));
    }

    @Test
    void customerCanBeAddedEditedSearchedAndDeactivated() throws Exception {
        String name = uniqueName(); customerNames.add(name);
        long id = customers.add(" " + name + " ", " +1 234-567-890 ");
        assertEquals(name, customers.find(name).getFirst().name());
        assertEquals("+1 234-567-890", customers.find(name).getFirst().phone());
        customers.edit(id, name, "987-654-3210");
        assertEquals("987-654-3210", customers.find(name).getFirst().phone());
        customers.deactivate(id);
        assertTrue(customers.find(name).isEmpty());
        assertFalse(customers.find(name, true).getFirst().active());
        customers.reactivate(id);
        assertTrue(customers.find(name).getFirst().active());
    }

    @Test
    void duplicateCustomerIsRejectedEvenWhenExistingRecordIsInactive() throws Exception {
        String name = uniqueName(); customerNames.add(name);
        long id = customers.add(name, "+1 222-333-4444");
        customers.deactivate(id);
        assertThrows(IllegalArgumentException.class,
                () -> customers.add(" " + name.toUpperCase() + " ", " +1 222-333-4444 "));
    }

    private static String uniqueName() { return TEST_PREFIX + UUID.randomUUID().toString().replace("-", ""); }

    private static Connection openVerifiedTestConnection() throws SQLException {
        Connection connection = Database.connect(testUrl, username, password);
        try {
            Database.verifyDatabase(connection, "pharmacy_test");
            return connection;
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
    }

    private static void deleteByNames(Connection connection, String table, List<String> names) throws SQLException {
        String sql = "DELETE FROM " + table + " WHERE name=?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (String name : names) {
                statement.setString(1, name);
                statement.executeUpdate();
            }
        }
    }
}
