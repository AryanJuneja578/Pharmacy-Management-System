# Pharmacy Management System

Java 25, JavaFX 25, Maven, and MySQL 8.0.16 or newer. Startup creates missing InnoDB tables without dropping or replacing data; an incompatible older table is reported for manual review. Money is stored as integer paise (`BIGINT`), and dates use MySQL `DATE`.

## MySQL setup

Run as a MySQL administrator. Replace the example password locally before executing. The account receives privileges only on the two project databases.

```sql
CREATE DATABASE pharmacy CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE pharmacy_test CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'pharmacy_app'@'localhost' IDENTIFIED BY 'choose_a_local_password';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
    ON pharmacy.* TO 'pharmacy_app'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
    ON pharmacy_test.* TO 'pharmacy_app'@'localhost';
```

For a remote server, set the MySQL account host appropriately and use that server address in both JDBC URLs.

Copy `db.properties.example` to `db.properties` and fill in both URLs, the account name, and the password you chose:

```properties
db.url=jdbc:mysql://localhost:3306/pharmacy?serverTimezone=UTC
db.test.url=jdbc:mysql://localhost:3306/pharmacy_test?serverTimezone=UTC
db.user=pharmacy_app
db.password=your_local_password
```

`db.properties` is ignored by Git. The application checks that it is connected to `pharmacy` and that the MySQL server is at least 8.0.16. Database tests require `db.test.url` to explicitly select `pharmacy_test`, then verify the actual connected database before schema setup or test writes. No test connects to the app database.

## Build and run

```sh
mvn clean test-compile
mvn clean javafx:run
```

Once the test schema exists and credentials are configured, run the database tests with:

```sh
mvn test
```

The repeat-startup test checks that an existing row remains, then removes only its unique test row after re-verifying the active schema is `pharmacy_test`. Constraint fixtures are rolled back.
