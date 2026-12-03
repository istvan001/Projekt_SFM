/*
 * BookingService.java
 *
 * A jegyfoglalások létrehozása, ellenőrzése,
 * árkalkulációja, lekérése és lemondása.
 */

package com.example.backend.service;

import com.example.backend.database.Database;
import com.example.backend.model.Booking;
import com.example.backend.model.JaratTalalat;

import org.springframework.stereotype.Service;

import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class BookingService {

    private final JaratService jaratService;

    public BookingService(JaratService jaratService) {

        this.jaratService = jaratService;
    }

    // A foglalások táblájának létrehozása új adatbázis esetén
    private void tablaLetrehozasa(
            Connection conn
    ) throws SQLException {

        String sql = """
                CREATE TABLE IF NOT EXISTS foglalasok (

                    id INTEGER PRIMARY KEY AUTOINCREMENT,

                    felhasznalo_id INTEGER NOT NULL,
                    jarat_id INTEGER NOT NULL,

                    indulas_id INTEGER NOT NULL,
                    erkezes_id INTEGER NOT NULL,

                    indulas TEXT NOT NULL,
                    erkezes TEXT NOT NULL,

                    indulas_ido TEXT NOT NULL,
                    erkezes_ido TEXT NOT NULL,

                    utazas_datuma TEXT NOT NULL,

                    jegy_tipus TEXT NOT NULL
                        CHECK (
                            jegy_tipus IN (
                                'TELJES_ARU',
                                'KEDVEZMENYES'
                            )
                        ),

                    utasok_szama INTEGER NOT NULL
                        CHECK (utasok_szama BETWEEN 1 AND 6),

                    alap_ar INTEGER NOT NULL,
                    vegosszeg INTEGER NOT NULL,

                    allapot TEXT NOT NULL DEFAULT 'AKTIV'
                        CHECK (
                            allapot IN ('AKTIV', 'LEMONDVA')
                        ),

                    letrehozva TEXT NOT NULL
                        DEFAULT CURRENT_TIMESTAMP,

                    FOREIGN KEY (felhasznalo_id)
                        REFERENCES felhasznalok(id),

                    FOREIGN KEY (jarat_id)
                        REFERENCES jaratok(id),

                    FOREIGN KEY (indulas_id)
                        REFERENCES allomasok(id),

                    FOREIGN KEY (erkezes_id)
                        REFERENCES allomasok(id)
                )
                """;

        try (Statement stmt = conn.createStatement()) {

            stmt.execute("PRAGMA foreign_keys = ON");
            stmt.execute(sql);
        }
    }

    // Új foglalás létrehozása
    public Booking foglalasLetrehozasa(

            int felhasznaloId,
            int jaratId,

            int indulasId,
            int erkezesId,

            int indulasSorrend,
            int erkezesSorrend,

            String utazasDatuma,
            String jegyTipus,
            int utasokSzama

    ) throws SQLException {

        // Felhasználó ellenőrzése
        if (felhasznaloId <= 0) {

            throw new IllegalArgumentException(
                    "Érvénytelen felhasználói azonosító!"
            );
        }

        // Járat ellenőrzése
        if (jaratId <= 0) {

            throw new IllegalArgumentException(
                    "Érvénytelen járatazonosító!"
            );
        }

        // Állomások ellenőrzése
        if (indulasId <= 0 || erkezesId <= 0
                || indulasId == erkezesId) {

            throw new IllegalArgumentException(
                    "Érvénytelen indulási vagy célállomás!"
            );
        }

        // Megállók sorrendjének ellenőrzése
        if (indulasSorrend < 0
                || erkezesSorrend <= indulasSorrend) {

            throw new IllegalArgumentException(
                    "Érvénytelen utazási szakasz!"
            );
        }

        // Utasszám ellenőrzése
        if (utasokSzama < 1 || utasokSzama > 6) {

            throw new IllegalArgumentException(
                    "1 és 6 közötti utasszám adható meg!"
            );
        }

        // Utazási dátum ellenőrzése
        LocalDate datum;

        try {

            datum = LocalDate.parse(utazasDatuma);

        } catch (DateTimeParseException
                 | NullPointerException e) {

            throw new IllegalArgumentException(
                    "Érvénytelen utazási dátum!"
            );
        }

        if (datum.isBefore(LocalDate.now())) {

            throw new IllegalArgumentException(
                    "Múltbeli dátumra nem lehet foglalni!"
            );
        }

        // Jegytípus ellenőrzése
        if (jegyTipus == null) {

            throw new IllegalArgumentException(
                    "Válassz jegytípust!"
            );
        }

        String tipus =
                jegyTipus.trim().toUpperCase(Locale.ROOT);

        if (!tipus.equals("TELJES_ARU")
                && !tipus.equals("KEDVEZMENYES")) {

            throw new IllegalArgumentException(
                    "Érvénytelen jegytípus!"
            );
        }

        // A megfelelő utazási szakasz megkeresése
        JaratTalalat talalat = jaratService
                .jaratKeresese(indulasId, erkezesId)
                .stream()
                .filter(jarat ->
                        jarat.jaratId() == jaratId
                                && jarat.indulasSorrend()
                                == indulasSorrend
                                && jarat.erkezesSorrend()
                                == erkezesSorrend
                )
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "A kiválasztott utazási "
                                        + "szakasz nem található!"
                        )
                );

        // A szakasz árát a backend határozza meg
        int alapAr = talalat.szakaszAr();

        if (alapAr < 0) {

            throw new IllegalArgumentException(
                    "Érvénytelen jegyár!"
            );
        }

        // Végösszeg kiszámítása
        long osszeg = (long) alapAr * utasokSzama;

        // Tesztjellegű 50%-os kedvezmény
        if (tipus.equals("KEDVEZMENYES")) {

            osszeg = Math.round(osszeg * 0.5);
        }

        if (osszeg > Integer.MAX_VALUE) {

            throw new IllegalArgumentException(
                    "A foglalás összege túl magas!"
            );
        }

        int vegosszeg = (int) osszeg;

        // Foglalás mentése
        try (Connection conn = Database.connect()) {

            tablaLetrehozasa(conn);

            String sql = """
                    INSERT INTO foglalasok (

                        felhasznalo_id,
                        jarat_id,

                        indulas_id,
                        erkezes_id,

                        indulas,
                        erkezes,

                        indulas_ido,
                        erkezes_ido,

                        utazas_datuma,
                        jegy_tipus,

                        utasok_szama,
                        alap_ar,
                        vegosszeg,

                        allapot
                    )

                    VALUES (
                        ?, ?, ?, ?, ?, ?, ?,
                        ?, ?, ?, ?, ?, ?, 'AKTIV'
                    )
                    """;

            int foglalasId;

            try (PreparedStatement stmt =
                         conn.prepareStatement(sql)) {

                stmt.setInt(1, felhasznaloId);
                stmt.setInt(2, jaratId);

                stmt.setInt(3, indulasId);
                stmt.setInt(4, erkezesId);

                stmt.setString(5, talalat.indulas());
                stmt.setString(6, talalat.erkezes());

                stmt.setString(7, talalat.indulasIdo());
                stmt.setString(8, talalat.erkezesIdo());

                stmt.setString(9, datum.toString());
                stmt.setString(10, tipus);

                stmt.setInt(11, utasokSzama);
                stmt.setInt(12, alapAr);
                stmt.setInt(13, vegosszeg);

                stmt.executeUpdate();
            }

            // A létrehozott foglalás azonosítója
            try (Statement stmt = conn.createStatement();

                 ResultSet rs = stmt.executeQuery(
                         "SELECT last_insert_rowid()"
                 )) {

                rs.next();
                foglalasId = rs.getInt(1);
            }

            // A létrehozott foglalás visszaadása
            return new Booking(

                    foglalasId,
                    felhasznaloId,
                    jaratId,

                    indulasId,
                    erkezesId,

                    talalat.indulas(),
                    talalat.erkezes(),

                    talalat.indulasIdo(),
                    talalat.erkezesIdo(),

                    datum.toString(),
                    tipus,

                    utasokSzama,
                    alapAr,
                    vegosszeg,

                    "AKTIV"
            );
        }
    }

    // A felhasználó saját foglalásainak lekérése
    public List<Booking> sajatFoglalasok(
            int felhasznaloId
    ) throws SQLException {

        List<Booking> foglalasok = new ArrayList<>();

        try (Connection conn = Database.connect()) {

            tablaLetrehozasa(conn);

            String sql = """
                    SELECT *
                    FROM foglalasok
                    WHERE felhasznalo_id = ?
                    ORDER BY id DESC
                    """;

            try (PreparedStatement stmt =
                         conn.prepareStatement(sql)) {

                stmt.setInt(1, felhasznaloId);

                try (ResultSet rs = stmt.executeQuery()) {

                    while (rs.next()) {

                        // Az alapár lekérése, a régi foglalásoknál NULL is lehet
                        Integer alapAr = rs.getInt("alap_ar");

                        if (rs.wasNull()) {
                            alapAr = null;
                        }

                        foglalasok.add(new Booking(

                                rs.getInt("id"),
                                rs.getInt("felhasznalo_id"),
                                rs.getInt("jarat_id"),

                                rs.getInt("indulas_id"),
                                rs.getInt("erkezes_id"),

                                rs.getString("indulas"),
                                rs.getString("erkezes"),

                                rs.getString("indulas_ido"),
                                rs.getString("erkezes_ido"),

                                rs.getString("utazas_datuma"),
                                rs.getString("jegy_tipus"),

                                rs.getInt("utasok_szama"),
                                alapAr,

                                rs.getInt("vegosszeg"),
                                rs.getString("allapot")

                        ));

                    }
                }
            }
        }

        return foglalasok;
    }

    // Foglalás lemondása
    public boolean lemondas(
            int foglalasId,
            int felhasznaloId
    ) throws SQLException {

        try (Connection conn = Database.connect()) {

            tablaLetrehozasa(conn);

            String sql = """
                    UPDATE foglalasok
                    SET allapot = 'LEMONDVA'
                    WHERE id = ?
                      AND felhasznalo_id = ?
                      AND allapot = 'AKTIV'
                    """;

            try (PreparedStatement stmt =
                         conn.prepareStatement(sql)) {

                stmt.setInt(1, foglalasId);
                stmt.setInt(2, felhasznaloId);

                return stmt.executeUpdate() > 0;
            }
        }
    }
}