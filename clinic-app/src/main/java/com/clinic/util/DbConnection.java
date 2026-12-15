package com.clinic.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

// Opens connections to the MySQL database.
// The URL, user and password come from db.properties, so they are not hard-coded.
public class DbConnection {

    private static final Properties settings = new Properties();

    // Runs once, the first time this class is used: load db.properties.
    static {
        try (InputStream in = DbConnection.class.getResourceAsStream("/db.properties")) {
            if (in == null) {
                throw new RuntimeException("db.properties not found in src/main/resources");
            }
            settings.load(in);
        } catch (IOException e) {
            throw new RuntimeException("Could not read db.properties", e);
        }
    }

    // Returns a new connection. The caller must close it (use try-with-resources).
    public static Connection getConnection() throws SQLException {
        String url = settings.getProperty("db.url");
        String user = settings.getProperty("db.user");
        String password = settings.getProperty("db.password");
        return DriverManager.getConnection(url, user, password);
    }
}
