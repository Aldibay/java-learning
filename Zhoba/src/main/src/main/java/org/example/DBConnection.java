
package org.example;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DBConnection {

    private static final DBConnection INSTANCE =
            new DBConnection();

    private final String url = System.getenv().getOrDefault(
            "SHOP_DB_URL",
            "jdbc:postgresql://localhost:5432/postgres"
    );

    private final String user = System.getenv().getOrDefault(
            "SHOP_DB_USER", "mac"
    );

    private final String password = System.getenv().getOrDefault(
            "SHOP_DB_PASSWORD", ""
    );

    private DBConnection() {
    }

    public static DBConnection instance() {
        return INSTANCE;
    }

    public static Connection getConnection() throws SQLException {
        DBConnection config = instance();

        return DriverManager.getConnection(
                config.url,
                config.user,
                config.password
        );
    }
}
