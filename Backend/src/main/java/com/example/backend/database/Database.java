/*
 * Database.java
 *
 * Ez az osztály az SQLite-adatbázissal való
 * kapcsolat létrehozásáért és beállításáért felel.
 */

package com.example.backend.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {

    // Az SQLite-adatbázis elérési útvonala
    private static final String URL =
            "jdbc:sqlite:" + System.getProperty(
                    "jegygo.db.path",
                    "../jegyfoglalo.db"
            );

    // Kapcsolat létrehozása az adatbázissal
    public static Connection connect() throws SQLException {

        Connection conn = DriverManager.getConnection(URL);

        try (Statement stmt = conn.createStatement()) {

            // Várakozási idő zárolt adatbázis esetén
            stmt.execute("PRAGMA busy_timeout = 5000");

            // Idegen kulcsok ellenőrzésének engedélyezése
            stmt.execute("PRAGMA foreign_keys = ON");

        } catch (SQLException e) {

            conn.close();
            throw e;
        }

        return conn;
    }
}