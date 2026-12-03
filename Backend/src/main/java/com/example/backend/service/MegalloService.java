/*
 * MegalloService.java
 *
 * Ez az osztály a járatokhoz tartozó köztes
 * megállók adatbázisban történő kezeléséért felel.
 *
 * Feladatai:
 * - Egy járat megállóinak lekérése.
 * - Új megállók hozzáadása.
 * - Meglévő megállók módosítása.
 * - Megállók törlése.
 * - A megadott adatok ellenőrzése.
 */

package com.example.backend.service;

import com.example.backend.database.Database;
import com.example.backend.model.Megallo;
import org.springframework.stereotype.Service;

import java.sql.*;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

@Service
public class MegalloService {

    // Egy adott járat köztes megállóinak lekérése
    public List<Megallo> jaratMegalloi(int jaratId)
            throws SQLException {

        List<Megallo> megallok = new ArrayList<>();

        String sql = """
                SELECT
                    m.id,
                    m.jarat_id,
                    m.allomas_id,
                    a.nev AS allomas_nev,
                    m.sorrend,
                    m.erkezes_ido,
                    m.indulas_ido
                FROM jarat_megallok m
                JOIN allomasok a ON m.allomas_id = a.id
                WHERE m.jarat_id = ?
                ORDER BY m.sorrend
                """;

        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, jaratId);

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {

                    megallok.add(new Megallo(
                            rs.getInt("id"),
                            rs.getInt("jarat_id"),
                            rs.getInt("allomas_id"),
                            rs.getString("allomas_nev"),
                            rs.getInt("sorrend"),
                            rs.getString("erkezes_ido"),
                            rs.getString("indulas_ido")
                    ));
                }
            }
        }

        return megallok;
    }

    // Új köztes megálló hozzáadása
    public void hozzaadas(
            int jaratId,
            int allomasId,
            int sorrend,
            String erkezesIdo,
            String indulasIdo) throws SQLException {

        adatokEllenorzese(
                jaratId, allomasId, sorrend,
                erkezesIdo, indulasIdo
        );

        String sql = """
                INSERT INTO jarat_megallok
                (jarat_id, allomas_id, sorrend,
                 erkezes_ido, indulas_ido)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            allomasEllenorzese(conn, jaratId, allomasId);

            stmt.setInt(1, jaratId);
            stmt.setInt(2, allomasId);
            stmt.setInt(3, sorrend);
            stmt.setString(4, erkezesIdo);
            stmt.setString(5, indulasIdo);

            stmt.executeUpdate();
        }
    }

    // Meglévő köztes megálló módosítása
    public boolean modositas(
            int id,
            int jaratId,
            int allomasId,
            int sorrend,
            String erkezesIdo,
            String indulasIdo) throws SQLException {

        adatokEllenorzese(
                jaratId, allomasId, sorrend,
                erkezesIdo, indulasIdo
        );

        String sql = """
                UPDATE jarat_megallok
                SET allomas_id = ?,
                    sorrend = ?,
                    erkezes_ido = ?,
                    indulas_ido = ?
                WHERE id = ? AND jarat_id = ?
                """;

        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            allomasEllenorzese(conn, jaratId, allomasId);

            stmt.setInt(1, allomasId);
            stmt.setInt(2, sorrend);
            stmt.setString(3, erkezesIdo);
            stmt.setString(4, indulasIdo);
            stmt.setInt(5, id);
            stmt.setInt(6, jaratId);

            return stmt.executeUpdate() > 0;
        }
    }

    // Köztes megálló törlése
    public boolean torles(int jaratId, int id)
            throws SQLException {

        String sql = """
                DELETE FROM jarat_megallok
                WHERE id = ? AND jarat_id = ?
                """;

        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            stmt.setInt(2, jaratId);

            return stmt.executeUpdate() > 0;
        }
    }

    // A megadott adatok ellenőrzése
    private void adatokEllenorzese(
            int jaratId,
            int allomasId,
            int sorrend,
            String erkezesIdo,
            String indulasIdo) {

        if (jaratId <= 0 || allomasId <= 0) {

            throw new IllegalArgumentException(
                    "Érvénytelen járat- vagy állomásazonosító!"
            );
        }

        if (sorrend <= 0) {

            throw new IllegalArgumentException(
                    "A sorrendnek pozitívnak kell lennie!"
            );
        }

        if (erkezesIdo == null || indulasIdo == null
                || !erkezesIdo.matches("[0-9]{2}:[0-9]{2}")
                || !indulasIdo.matches("[0-9]{2}:[0-9]{2}")) {

            throw new IllegalArgumentException(
                    "Az időpont formátuma HH:mm legyen!"
            );
        }

        try {

            LocalTime.parse(erkezesIdo);
            LocalTime.parse(indulasIdo);

        } catch (DateTimeParseException e) {

            throw new IllegalArgumentException(
                    "Érvénytelen időpont!"
            );
        }
    }

    // A járat és a kiválasztott állomás ellenőrzése
    private void allomasEllenorzese(
            Connection conn,
            int jaratId,
            int allomasId) throws SQLException {

        String sql = """
                SELECT indulas_id, erkezes_id
                FROM jaratok
                WHERE id = ?
                """;

        try (PreparedStatement stmt =
                     conn.prepareStatement(sql)) {

            stmt.setInt(1, jaratId);

            try (ResultSet rs = stmt.executeQuery()) {

                if (!rs.next()) {

                    throw new IllegalArgumentException(
                            "A járat nem létezik!"
                    );
                }

                // A végállomások nem lehetnek köztes megállók
                if (allomasId == rs.getInt("indulas_id")
                        || allomasId == rs.getInt("erkezes_id")) {

                    throw new IllegalArgumentException(
                            "Az indulási vagy célállomás "
                                    + "nem lehet köztes megálló!"
                    );
                }
            }
        }

        // Ellenőrizzük, hogy az állomás létezik-e
        String allomasSql = """
                SELECT 1 FROM allomasok WHERE id = ?
                """;

        try (PreparedStatement stmt =
                     conn.prepareStatement(allomasSql)) {

            stmt.setInt(1, allomasId);

            try (ResultSet rs = stmt.executeQuery()) {

                if (!rs.next()) {

                    throw new IllegalArgumentException(
                            "Az állomás nem létezik!"
                    );
                }
            }
        }
    }
}