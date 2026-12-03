
/*
 * AllomasService.java
 *
 * Ez az osztály az állomásokhoz kapcsolódó
 * adatbázis-műveletek végrehajtásáért felel.
 * Kezeli az állomások lekérését, hozzáadását,
 * módosítását és törlését.
 */

package com.example.backend.service;

import com.example.backend.database.Database;
import com.example.backend.model.Allomas;
import org.springframework.stereotype.Service;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Service
public class AllomasService {

    // Az összes állomás lekérése
    public List<Allomas> osszesAllomas() throws SQLException {

        List<Allomas> allomasok = new ArrayList<>();

        String sql = """
                SELECT id, nev, telepules, varmegye
                FROM allomasok
                ORDER BY nev
                """;

        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            // Az adatbázisból érkező rekordok feldolgozása
            while (rs.next()) {

                allomasok.add(new Allomas(
                        rs.getInt("id"),
                        rs.getString("nev"),
                        rs.getString("telepules"),
                        rs.getString("varmegye")
                ));
            }
        }

        return allomasok;
    }

    // Új állomás hozzáadása
    public void hozzaadas(String nev, String telepules,
                          String varmegye) throws SQLException {

        adatokEllenorzese(nev, telepules);

        String sql = """
                INSERT INTO allomasok
                (nev, telepules, varmegye)
                VALUES (?, ?, ?)
                """;

        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            adatokBeallitasa(stmt, nev, telepules, varmegye);

            stmt.executeUpdate();
        }
    }

    // Meglévő állomás módosítása
    public boolean modositas(int id, String nev,
                             String telepules, String varmegye)
            throws SQLException {

        adatokEllenorzese(nev, telepules);

        String sql = """
                UPDATE allomasok
                SET nev = ?,
                    telepules = ?,
                    varmegye = ?
                WHERE id = ?
                """;

        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            adatokBeallitasa(stmt, nev, telepules, varmegye);

            stmt.setInt(4, id);

            return stmt.executeUpdate() > 0;
        }
    }

    // Állomás törlése az azonosítója alapján
    public boolean torles(int id) throws SQLException {

        String sql = "DELETE FROM allomasok WHERE id = ?";

        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);

            return stmt.executeUpdate() > 0;
        }
    }

    // A kötelező mezők ellenőrzése
    private void adatokEllenorzese(String nev,
                                   String telepules) {

        if (nev == null || nev.isBlank()) {

            throw new IllegalArgumentException(
                    "Az állomás nevének megadása kötelező!"
            );
        }

        if (telepules == null || telepules.isBlank()) {

            throw new IllegalArgumentException(
                    "A település megadása kötelező!"
            );
        }
    }

    // Az SQL-lekérdezés paramétereinek beállítása
    private void adatokBeallitasa(PreparedStatement stmt,
                                  String nev,
                                  String telepules,
                                  String varmegye)
            throws SQLException {

        stmt.setString(1, nev.trim());
        stmt.setString(2, telepules.trim());

        // A vármegye opcionális mező
        if (varmegye == null || varmegye.isBlank()) {

            stmt.setNull(3, Types.VARCHAR);

        } else {

            stmt.setString(3, varmegye.trim());
        }
    }
}
