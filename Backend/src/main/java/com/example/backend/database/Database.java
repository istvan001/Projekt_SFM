/*
 * Database.java
 *
 * Ez az osztály az SQLite-adatbázissal való
 * kapcsolat létrehozásáért és beállításáért felel.
 */

package com.example.backend.database;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.ResultSet;

public class Database {

    private static volatile boolean menetrendSchemaBiztositva;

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

            menetrendSchemaBiztositasa(conn);

        } catch (SQLException e) {

            conn.close();
            throw e;
        }

        return conn;
    }

    private static void menetrendSchemaBiztositasa(Connection conn)
            throws SQLException {
        if (menetrendSchemaBiztositva) {
            return;
        }

        synchronized (Database.class) {
            if (menetrendSchemaBiztositva) {
                return;
            }

            boolean vanVonatNevOszlop = false;
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("PRAGMA table_info(jaratok)")) {
                while (rs.next()) {
                    if ("vonat_megnevezes".equalsIgnoreCase(rs.getString("name"))) {
                        vanVonatNevOszlop = true;
                        break;
                    }
                }
            }

            if (!vanVonatNevOszlop) {
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute("ALTER TABLE jaratok ADD COLUMN vonat_megnevezes TEXT NOT NULL DEFAULT 'Személyvonat'");
                }
            }

            menetrendiVonatnevekBetoltese(conn);
            menetrendSchemaBiztositva = true;
        }
    }

    private static void menetrendiVonatnevekBetoltese(Connection conn)
            throws SQLException {
        InputStream adat = Database.class.getResourceAsStream(
                "/vonat_nevek.csv"
        );
        if (adat == null) {
            return;
        }

        String sql = """
                UPDATE jaratok
                SET vonat_megnevezes = ?
                WHERE indulas_id = (SELECT id FROM allomasok WHERE nev = ?)
                  AND erkezes_id = (SELECT id FROM allomasok WHERE nev = ?)
                  AND indulas_ido = ?
                  AND vonat_megnevezes = 'Személyvonat'
                """;

        try (BufferedReader reader = new BufferedReader(
                     new InputStreamReader(adat, StandardCharsets.UTF_8));
             var stmt = conn.prepareStatement(sql)) {
            String sor;
            while ((sor = reader.readLine()) != null) {
                if (sor.isBlank()) {
                    continue;
                }
                if (sor.charAt(0) == '\uFEFF') {
                    sor = sor.substring(1);
                }

                String[] mezok = sor.split(";", 4);
                if (mezok.length != 4) {
                    continue;
                }

                stmt.setString(1, mezok[3]);
                stmt.setString(2, mezok[0]);
                stmt.setString(3, mezok[1]);
                stmt.setString(4, mezok[2]);
                stmt.addBatch();
            }
            stmt.executeBatch();
        } catch (java.io.IOException e) {
            throw new SQLException("A vonatnevek betöltése nem sikerült.", e);
        }
    }
}
