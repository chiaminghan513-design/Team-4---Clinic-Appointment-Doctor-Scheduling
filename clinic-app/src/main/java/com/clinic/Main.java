package com.clinic;

import com.clinic.menu.MainMenu;
import com.clinic.util.DbConnection;

import java.sql.Connection;
import java.sql.SQLException;

public class Main {
    public static void main(String[] args) {
        // Check the database first, so a wrong setting gives a clear message instead of a crash
        try (Connection conn = DbConnection.getConnection()) {
            System.out.println("Connected to database: " + conn.getCatalog());
        } catch (SQLException e) {
            System.out.println("Could not connect to the database: " + e.getMessage());
            System.out.println("Check src/main/resources/db.properties and that MySQL is running.");
            return;
        }

        new MainMenu().show();
    }
}
