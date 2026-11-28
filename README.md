# Pharmacy Management System

A desktop application built in Core Java and JavaFX for managing medicine inventory, supplier purchases, multi-item retail sales, stock disposals, and financial records. Developed as an enterprise Java semester project for UCS553.

The project connects to a MySQL database using JDBC, stores monetary amounts as integer paise (`BIGINT`) to avoid floating-point errors, and enforces strict relational integrity (such as batch expiry dates and foreign keys).

---

## Key Features

- **Medicine & Supplier Management:** Add, update, search, deactivate, and reactivate medicines and suppliers.
- **Customer Records:** Track customer names and phone numbers, with full support for associating customers with retail sales.
- **Purchase & Stock Inwarding:** Record inward medicine batches from suppliers with batch numbers, manufacturing dates, expiry dates, purchase prices, and selling prices.
- **Multi-Item Sales & Billing Counter:** Add multiple medicines to a shopping cart, associate an optional customer, calculate totals, and complete sales with atomic stock depletion.
- **FEFO Inventory Depletion:** Uses First-Expiry, First-Out (FEFO) logic to automatically deduct stock from the earliest expiring batches first.
- **Invoice & Bill Printing:** Automatically exports itemized tax invoices to the `receipts/` directory using Java Character Streams (`BufferedWriter` / `FileWriter`).
- **Expired & Damaged Stock Disposal:** Track and write off expired or damaged batches to the database `stock_disposal` table, decrementing batch stock atomically.
- **Serialized Audit Backups:** Create binary backup snapshots of inventory data to the `backups/` directory using Java Object Serialization (`ObjectOutputStream`).
- **Dashboard Alerts:** Real-time visibility into low-stock medicines, expired batches, and batches nearing expiry (within 30 days).
- **Audit Logging:** System operations and database transactions are automatically logged to `logs/pharmacy.log` using standard `java.util.logging`.

---

## Course Concepts Demonstrated (UCS553)

| Concept | Implementation in Project |
| :--- | :--- |
| **Object-Oriented Design** | Abstract `BaseEntity` and `Person` classes inherited by `Customer`, `Supplier`, and `Medicine`. Encapsulation with private fields and validated accessors. |
| **DAO Design Pattern** | DAO interfaces (`MedicineDao`, `CustomerDao`, etc.) implemented by `JdbcMedicineDao`, `JdbcCustomerDao`, etc., promoting loose coupling. |
| **Generics & Interfaces** | `GenericDao<T, ID>` defining generic CRUD contracts with type safety. |
| **Custom Checked Exceptions** | `PharmacyException` hierarchy (`ValidationException`, `InsufficientStockException`, `DuplicateEntityException`, `EntityNotFoundException`) instead of generic exceptions. |
| **File Handling (Character Streams)** | `ReceiptExportService` formats and writes customer bills to disk using `BufferedWriter` and `FileWriter`. |
| **Object Serialization** | `AuditBackupService` serializes and restores inventory snapshots to `.ser` files using `ObjectOutputStream` and `ObjectInputStream`. |
| **Collections & Comparators** | `ArrayList` for datasets, `ObservableList` for JavaFX tables, and custom `Comparator` for FEFO batch sorting. |
| **JDBC & Transactions** | Multi-step purchase and sale operations managed with `setAutoCommit(false)`, `commit()`, and `rollback()` inside `PreparedStatement`. |
| **Logging Framework** | `AppLogger` using standard `java.util.logging` (JUL) writing to rolling log files. |
| **JavaFX Event-Driven UI** | Multi-screen application built using FXML, `TableView`, listeners, and dialogs. |

---

## Setup and Database Configuration

### 1. MySQL Setup
Run the following SQL commands in your MySQL client (version 8.0.16 or newer):

```sql
CREATE DATABASE pharmacy CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE pharmacy_test CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE USER 'pharmacy_app'@'localhost' IDENTIFIED BY 'your_local_password';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES ON pharmacy.* TO 'pharmacy_app'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES ON pharmacy_test.* TO 'pharmacy_app'@'localhost';
```

### 2. Configure Properties
Copy `db.properties.example` to `db.properties` in the root folder and update your credentials:

```properties
db.url=jdbc:mysql://localhost:3306/pharmacy?serverTimezone=UTC
db.test.url=jdbc:mysql://localhost:3306/pharmacy_test?serverTimezone=UTC
db.user=pharmacy_app
db.password=your_local_password
```

Note: `db.properties` is ignored by git to protect local passwords.

---

## Build and Run

To compile and launch the JavaFX application:

```sh
mvn clean test-compile
mvn javafx:run
```

To execute unit and integration tests against `pharmacy_test`:

```sh
mvn test
```

---

## Project Structure

```
src/main/java/com/pharmacy/
├── Main.java               # JavaFX Application entry point
├── controller/             # UI controllers for each FXML screen
├── dao/                    # DAO interfaces and JDBC implementations
├── db/                     # Database connection provider and schema setup
├── exception/              # Custom checked and unchecked exception hierarchy
├── model/                  # Domain entities (BaseEntity, Person, Medicine, etc.)
├── service/                # Business logic, validations, and file exports
└── util/                   # Logging utility (java.util.logging)
```
