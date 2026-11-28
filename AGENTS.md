# Pharmacy Management System

College mini project: a single-user desktop app. Keep code simple and easy to explain.

## Stack
Java 25, JavaFX 25 with FXML, MySQL through JDBC, Maven, JUnit 5.

## Structure
Packages under com.pharmacy: model, dao, service, controller, db, util.
Flow: controller -> service -> dao -> database. Controllers hold UI logic, services hold business rules, DAOs hold SQL.

## Business rules
- A medicine has many batches. Batch numbers are unique per medicine.
- Total stock is calculated from batches, never stored separately.
- Each medicine uses one stock unit (such as strip or bottle). Quantities are whole numbers.
- A batch is sellable through its expiry date and expired from the next day.
- FEFO: sell the earliest-expiring sellable batch first, then continue to the next.
- Reject a sale if sellable stock is insufficient.
- Low stock: sellable stock is at or below the reorder level.
- Near expiry: a sellable batch expires within 60 days.
- Restocking an existing batch requires matching dates and prices.
- Each purchase, sale or disposal runs in one database transaction.
- Each sale item references one batch and saves the unit price at sale time.
- Disposal removes expired stock and records it.
- Mark medicines, suppliers and customers inactive instead of deleting them.
- The customer is optional for a sale.

## Coding rules
- Use PreparedStatement and try-with-resources.
- Enable MySQL foreign key checks (MySQL enforces them for InnoDB tables).
- Store money as integer paise using BIGINT and dates as MySQL DATE values.
- Validate input and show clear error messages. Never silently ignore exceptions.
- Read `db.url`, `db.test.url`, `db.user` and `db.password` from local `db.properties`; never commit or print credentials.
- App data uses database `pharmacy`. Automated database tests use only `pharmacy_test` and must verify the connected database before modifying or cleaning data.
- Startup may create missing tables but must never drop existing data. Report incompatible existing table structures and leave them for manual review.

## Out of scope
Login, multiple roles, barcode scanning, online payments, GST, returns, cloud and multi-branch support.

## Way of working
- Do only the task requested. Do not build later features early.
- Explain your plan briefly before editing.
- Run `mvn clean test-compile` for foundation edits. Run database tests only after test database setup is confirmed.
- Finish with a summary of changed files and how to check them.
