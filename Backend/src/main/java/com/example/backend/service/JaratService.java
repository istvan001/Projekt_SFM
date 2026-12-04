
/*
 * JaratService.java
 *
 * Ez az osztály a járatok adatbázisban történő kezeléséért felel.
 *
 * Feladatai:
 * - Az összes járat lekérése.
 * - Az állomások nevének lekérése JOIN segítségével.
 * - Új járatok hozzáadása.
 * - Meglévő járatok módosítása és törlése.
 * - Az állomásazonosítók és egyéb adatok ellenőrzése.
 *
 * A JaratController ezen az osztályon keresztül
 * kommunikál az SQLite-adatbázissal.
 */

package com.example.backend.service;

import com.example.backend.database.Database;
import com.example.backend.model.Allomas;
import com.example.backend.model.Jarat;
import com.example.backend.model.JaratTalalat;
import org.springframework.stereotype.Service;

import java.sql.*;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class JaratService {

    // Az összes járat lekérése az adatbázisból
    public List<Jarat> osszesJarat() throws SQLException {

        // A járatok tárolására szolgáló lista
        List<Jarat> jaratok = new ArrayList<>();

        // A járatok és állomások tábláinak összekapcsolása
        String sql = """
                SELECT
                    j.id,
                    j.indulas_id,
                    j.erkezes_id,
                    a1.nev AS indulas,
                    a2.nev AS erkezes,
                    j.indulas_ido,
                    j.erkezes_ido,
                    j.ar
                FROM jaratok j
                JOIN allomasok a1 ON j.indulas_id = a1.id
                JOIN allomasok a2 ON j.erkezes_id = a2.id
                ORDER BY j.indulas_ido
                """;

        // Kapcsolódás az adatbázishoz
        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            // A lekért járatok feldolgozása
            while (rs.next()) {

                jaratok.add(new Jarat(
                        rs.getInt("id"),
                        rs.getInt("indulas_id"),
                        rs.getInt("erkezes_id"),
                        rs.getString("indulas"),
                        rs.getString("erkezes"),
                        rs.getString("indulas_ido"),
                        rs.getString("erkezes_ido"),
                        rs.getInt("ar")
                ));
            }
        }

        // A járatok listájának visszaadása
        return jaratok;
    }

    // Új járat hozzáadása az adatbázishoz
    public void hozzaadas(
            int indulasId,
            int erkezesId,
            String indulasIdo,
            String erkezesIdo,
            int ar) throws SQLException {

        // A megadott adatok ellenőrzése
        adatokEllenorzese(
                indulasId,
                erkezesId,
                indulasIdo,
                erkezesIdo,
                ar
        );

        // SQL-utasítás az új járat mentéséhez
        String sql = """
                INSERT INTO jaratok
                (indulas_id, erkezes_id,
                 indulas_ido, erkezes_ido, ar)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            // Az állomások létezésének ellenőrzése
            allomasokEllenorzese(
                    conn, indulasId, erkezesId
            );

            // Az új járat adatainak beállítása
            stmt.setInt(1, indulasId);
            stmt.setInt(2, erkezesId);
            stmt.setString(3, indulasIdo);
            stmt.setString(4, erkezesIdo);
            stmt.setInt(5, ar);

            // Az új járat mentése
            stmt.executeUpdate();
        }
    }

    // Meglévő járat adatainak módosítása
    public boolean modositas(
            int id,
            int indulasId,
            int erkezesId,
            String indulasIdo,
            String erkezesIdo,
            int ar) throws SQLException {

        // A módosított adatok ellenőrzése
        adatokEllenorzese(
                indulasId,
                erkezesId,
                indulasIdo,
                erkezesIdo,
                ar
        );

        // SQL-utasítás a járat módosításához
        String sql = """
                UPDATE jaratok
                SET indulas_id = ?,
                    erkezes_id = ?,
                    indulas_ido = ?,
                    erkezes_ido = ?,
                    ar = ?
                WHERE id = ?
                """;

        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            // Az állomások létezésének ellenőrzése
            allomasokEllenorzese(
                    conn, indulasId, erkezesId
            );

            // A módosított adatok beállítása
            stmt.setInt(1, indulasId);
            stmt.setInt(2, erkezesId);
            stmt.setString(3, indulasIdo);
            stmt.setString(4, erkezesIdo);
            stmt.setInt(5, ar);

            // A módosítandó járat azonosítója
            stmt.setInt(6, id);

            // A módosítás végrehajtása
            return stmt.executeUpdate() > 0;
        }
    }

    // Járat törlése azonosító alapján
    public boolean torles(int id) throws SQLException {

        String sql = "DELETE FROM jaratok WHERE id = ?";

        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            // A törlendő járat azonosítója
            stmt.setInt(1, id);

            // A törlés végrehajtása
            return stmt.executeUpdate() > 0;
        }
    }

    // A járat adatainak közös ellenőrzése
    private void adatokEllenorzese(
            int indulasId,
            int erkezesId,
            String indulasIdo,
            String erkezesIdo,
            int ar) {

        // Az állomásazonosítók ellenőrzése
        if (indulasId <= 0 || erkezesId <= 0) {

            throw new IllegalArgumentException(
                    "Érvénytelen állomásazonosító!"
            );
        }

        // Az indulási és célállomás nem lehet azonos
        if (indulasId == erkezesId) {

            throw new IllegalArgumentException(
                    "Az indulási és célállomás nem lehet azonos!"
            );
        }

        // Az időpontok formátumának ellenőrzése
        if (indulasIdo == null || erkezesIdo == null
                || !indulasIdo.matches("[0-9]{2}:[0-9]{2}")
                || !erkezesIdo.matches("[0-9]{2}:[0-9]{2}")) {

            throw new IllegalArgumentException(
                    "Az időpont formátuma HH:mm legyen!"
            );
        }

        // Az időpontok érvényességének ellenőrzése
        try {

            LocalTime.parse(indulasIdo);
            LocalTime.parse(erkezesIdo);

        } catch (DateTimeParseException e) {

            throw new IllegalArgumentException(
                    "Érvénytelen indulási vagy érkezési időpont!"
            );
        }

        // A jegyár ellenőrzése
        if (ar <= 0) {

            throw new IllegalArgumentException(
                    "A jegyárnak pozitívnak kell lennie!"
            );
        }
    }

    // Az indulási és célállomás létezésének ellenőrzése
    private void allomasokEllenorzese(
            Connection conn,
            int indulasId,
            int erkezesId) throws SQLException {

        if (!allomasLetezik(conn, indulasId)) {

            throw new IllegalArgumentException(
                    "Az indulási állomás nem létezik!"
            );
        }

        if (!allomasLetezik(conn, erkezesId)) {

            throw new IllegalArgumentException(
                    "A célállomás nem létezik!"
            );
        }
    }

    // Egy állomás létezésének ellenőrzése
    private boolean allomasLetezik(
            Connection conn,
            int id) throws SQLException {

        String sql = """
                SELECT 1
                FROM allomasok
                WHERE id = ?
                """;

        try (PreparedStatement stmt =
                     conn.prepareStatement(sql)) {

            // A keresett állomás azonosítója
            stmt.setInt(1, id);

            try (ResultSet rs = stmt.executeQuery()) {

                // Igaz, ha létezik az állomás
                return rs.next();
            }
        }
    }

    // Járatok keresése kezdő-, köztes és végállomások alapján
    public List<JaratTalalat> jaratKeresese(
            int indulasId,
            int erkezesId) throws SQLException {

        // Az állomásazonosítók ellenőrzése
        if (indulasId <= 0 || erkezesId <= 0) {

            throw new IllegalArgumentException(
                    "Érvénytelen állomásazonosító!"
            );
        }

        // Az indulási és célállomás nem lehet azonos
        if (indulasId == erkezesId) {

            throw new IllegalArgumentException(
                    "Az indulási és célállomás nem lehet azonos!"
            );
        }

        List<JaratTalalat> talalatok = new ArrayList<>();
        Set<String> egyediMenetrendiTalalatok = new HashSet<>();

        // A teljes útvonal összeállítása és
        // a kiválasztott szakasz árának kiszámítása
        String sql = """
            WITH utvonal AS (

                -- Kezdőállomások
                SELECT
                    j.id AS jarat_id,
                    j.indulas_id AS allomas_id,
                    0 AS sorrend,
                    NULL AS erkezes_ido,
                    j.indulas_ido AS indulas_ido
                FROM jaratok j

                UNION ALL

                -- Köztes megállók
                SELECT
                    m.jarat_id,
                    m.allomas_id,
                    m.sorrend,
                    m.erkezes_ido,
                    m.indulas_ido
                FROM jarat_megallok m

                UNION ALL

                -- Végállomások
                SELECT
                    j.id,
                    j.erkezes_id,
                    COALESCE(
                        (
                            SELECT MAX(m.sorrend)
                            FROM jarat_megallok m
                            WHERE m.jarat_id = j.id
                        ), 0
                    ) + 1,
                    j.erkezes_ido,
                    NULL
                FROM jaratok j
            )

            SELECT
                j.id AS jarat_id,
                u1.allomas_id AS indulas_id,
                u2.allomas_id AS erkezes_id,

                a1.nev AS indulas,
                a2.nev AS erkezes,

                u1.indulas_ido,
                u2.erkezes_ido,
                j.vonat_megnevezes,

                u1.sorrend AS indulas_sorrend,
                u2.sorrend AS erkezes_sorrend,

                j.ar AS teljes_ar,

                CAST(ROUND(
                    j.ar * 1.0 *
                    (
                        SELECT COUNT(*)
                        FROM utvonal u3
                        WHERE u3.jarat_id = j.id
                          AND u3.sorrend > u1.sorrend
                          AND u3.sorrend <= u2.sorrend
                    )
                    /
                    (
                        SELECT COUNT(*) + 1
                        FROM jarat_megallok m
                        WHERE m.jarat_id = j.id
                    )
                ) AS INTEGER) AS szakasz_ar

            FROM utvonal u1

            JOIN utvonal u2
                ON u1.jarat_id = u2.jarat_id

            JOIN jaratok j
                ON j.id = u1.jarat_id

            JOIN allomasok a1
                ON a1.id = u1.allomas_id

            JOIN allomasok a2
                ON a2.id = u2.allomas_id

            WHERE u1.allomas_id = ?
                AND u2.allomas_id = ?
                AND u1.sorrend < u2.sorrend

            ORDER BY u1.indulas_ido, j.id
            """;

        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            // Az állomások létezésének ellenőrzése
            allomasokEllenorzese(
                    conn, indulasId, erkezesId
            );

            // A keresési feltételek beállítása
            stmt.setInt(1, indulasId);
            stmt.setInt(2, erkezesId);

            try (ResultSet rs = stmt.executeQuery()) {

                // A keresési találatok feldolgozása
                while (rs.next()) {

                    // A régi adatbázis azonos menetrendi sorainak
                    // összevonása, a foglalási rekordok megtartása mellett.
                    String egyediKulcs = String.join("|",
                            Integer.toString(rs.getInt("indulas_id")),
                            Integer.toString(rs.getInt("erkezes_id")),
                            rs.getString("indulas_ido"),
                            rs.getString("erkezes_ido"),
                            rs.getString("vonat_megnevezes"),
                            Integer.toString(rs.getInt("indulas_sorrend")),
                            Integer.toString(rs.getInt("erkezes_sorrend")),
                            Integer.toString(rs.getInt("teljes_ar")),
                            Integer.toString(rs.getInt("szakasz_ar"))
                    );

                    if (!egyediMenetrendiTalalatok.add(egyediKulcs)) {
                        continue;
                    }

                    talalatok.add(new JaratTalalat(

                            rs.getInt("jarat_id"),

                            rs.getInt("indulas_id"),
                            rs.getInt("erkezes_id"),

                            rs.getString("indulas"),
                            rs.getString("erkezes"),

                            rs.getString("indulas_ido"),
                            rs.getString("erkezes_ido"),

                            rs.getString("vonat_megnevezes"),

                            rs.getInt("indulas_sorrend"),
                            rs.getInt("erkezes_sorrend"),

                            rs.getInt("teljes_ar"),
                            rs.getInt("szakasz_ar")

                    ));
                }
            }
        }

        return talalatok;
    }

    // Az összes olyan állomás lekérése,
// ahonnan járat indul vagy továbbhalad
    public List<Allomas> indulasiAllomasok() throws SQLException {

        List<Allomas> allomasok = new ArrayList<>();

        String sql = """
            SELECT id, nev, telepules, varmegye
            FROM allomasok
            WHERE id IN (

                SELECT indulas_id
                FROM jaratok

                UNION

                SELECT allomas_id
                FROM jarat_megallok
            )
            ORDER BY nev
            """;

        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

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

    // A kiválasztott indulási állomásról
// közvetlenül elérhető célállomások lekérése
    public List<Allomas> celallomasok(
            int indulasId) throws SQLException {

        if (indulasId <= 0) {

            throw new IllegalArgumentException(
                    "Érvénytelen állomásazonosító!"
            );
        }

        List<Allomas> allomasok = new ArrayList<>();

        String sql = """
            WITH utvonal AS (

                -- Kezdőállomások
                SELECT
                    id AS jarat_id,
                    indulas_id AS allomas_id,
                    0 AS sorrend
                FROM jaratok

                UNION ALL

                -- Köztes megállók
                SELECT
                    jarat_id,
                    allomas_id,
                    sorrend
                FROM jarat_megallok

                UNION ALL

                -- Végállomások
                SELECT
                    j.id,
                    j.erkezes_id,
                    COALESCE(
                        (
                            SELECT MAX(m.sorrend)
                            FROM jarat_megallok m
                            WHERE m.jarat_id = j.id
                        ), 0
                    ) + 1
                FROM jaratok j
            )

            SELECT DISTINCT
                a.id,
                a.nev,
                a.telepules,
                a.varmegye

            FROM utvonal u1

            JOIN utvonal u2
                ON u1.jarat_id = u2.jarat_id

            JOIN allomasok a
                ON a.id = u2.allomas_id

            WHERE u1.allomas_id = ?
                AND u2.sorrend > u1.sorrend
                AND u2.allomas_id <> u1.allomas_id

            ORDER BY a.nev
            """;

        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            // Az indulási állomás ellenőrzése
            if (!allomasLetezik(conn, indulasId)) {

                throw new IllegalArgumentException(
                        "Az indulási állomás nem létezik!"
                );
            }

            stmt.setInt(1, indulasId);

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {

                    allomasok.add(new Allomas(
                            rs.getInt("id"),
                            rs.getString("nev"),
                            rs.getString("telepules"),
                            rs.getString("varmegye")
                    ));
                }
            }
        }

        return allomasok;
    }
}
