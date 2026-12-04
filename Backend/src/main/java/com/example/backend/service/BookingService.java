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
import com.example.backend.model.UlesFoglalas;

import org.springframework.stereotype.Service;

import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@Service
public class BookingService {

    private record HianyzoHely(
            int foglalasId,
            int jaratId,
            String datum,
            String osztaly,
            int darab,
            boolean aktiv
    ) {}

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
                                'KEDVEZMENYES',
                                'DIAK',
                                'NYUGDIJAS'
                            )
                        ),

                    kocsi_osztaly TEXT NOT NULL DEFAULT 'NEM_IC'
                        CHECK (kocsi_osztaly IN (
                            'MASODIK', 'ELSO', 'PREMIUM', 'NEM_IC'
                        )),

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

        jegytipusKorlatozasFrissitese(conn);
        ulesTablaBiztositasa(conn);
    }

    private void ulesTablaBiztositasa(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS foglalas_helyek (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        foglalas_id INTEGER NOT NULL,
                        jarat_id INTEGER NOT NULL,
                        utazas_datuma TEXT NOT NULL,
                        kocsi_osztaly TEXT NOT NULL,
                        kocsi_szam INTEGER NOT NULL,
                        ules_szam INTEGER NOT NULL,
                        aktiv INTEGER NOT NULL DEFAULT 1 CHECK (aktiv IN (0, 1)),
                        FOREIGN KEY (foglalas_id)
                            REFERENCES foglalasok(id) ON DELETE CASCADE,
                        FOREIGN KEY (jarat_id)
                            REFERENCES jaratok(id),
                        UNIQUE (foglalas_id, kocsi_szam, ules_szam)
                    )
                    """);
            stmt.execute("""
                    CREATE UNIQUE INDEX IF NOT EXISTS idx_aktiv_foglalt_ules
                    ON foglalas_helyek (
                        jarat_id, utazas_datuma, kocsi_osztaly,
                        kocsi_szam, ules_szam
                    ) WHERE aktiv = 1
                    """);
        }

        foglalasokHelyeinekPotlasa(conn);
    }

    private synchronized void foglalasokHelyeinekPotlasa(Connection conn)
            throws SQLException {
        String sql = """
                SELECT b.id, b.jarat_id, b.utazas_datuma, b.kocsi_osztaly,
                       b.utasok_szama, b.allapot,
                       (SELECT COUNT(*) FROM foglalas_helyek h
                        WHERE h.foglalas_id = b.id) AS kiosztott
                FROM foglalasok b
                WHERE b.kocsi_osztaly <> 'NEM_IC'
                ORDER BY b.id
                """;

        List<HianyzoHely> hianyzoHelyek = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                int hianyzo = rs.getInt("utasok_szama")
                        - rs.getInt("kiosztott");
                if (hianyzo > 0) {
                    hianyzoHelyek.add(new HianyzoHely(
                            rs.getInt("id"),
                            rs.getInt("jarat_id"),
                            rs.getString("utazas_datuma"),
                            rs.getString("kocsi_osztaly"),
                            hianyzo,
                            "AKTIV".equals(rs.getString("allapot"))
                    ));
                }
            }
        }

        for (HianyzoHely hianyzo : hianyzoHelyek) {
            ulesekKiosztasa(
                    conn,
                    hianyzo.foglalasId(),
                    hianyzo.jaratId(),
                    hianyzo.datum(),
                    hianyzo.osztaly(),
                    hianyzo.darab(),
                    hianyzo.aktiv()
            );
        }
    }

    private void jegytipusKorlatozasFrissitese(Connection conn)
            throws SQLException {
        String tablaSql;
        try (PreparedStatement stmt = conn.prepareStatement(
                "SELECT sql FROM sqlite_master WHERE type='table' AND name='foglalasok'");
             ResultSet rs = stmt.executeQuery()) {
            if (!rs.next()) {
                return;
            }
            tablaSql = rs.getString("sql");
        }

        if (tablaSql != null
                && tablaSql.contains("'DIAK'")
                && tablaSql.contains("'NYUGDIJAS'")
                && tablaSql.contains("kocsi_osztaly")) {
            return;
        }

        boolean autoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("DROP TABLE IF EXISTS foglalasok_uj");
            stmt.execute("""
                    CREATE TABLE foglalasok_uj (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        felhasznalo_id INTEGER NOT NULL,
                        jarat_id INTEGER NOT NULL,
                        utazas_datuma TEXT NOT NULL,
                        jegy_tipus TEXT NOT NULL CHECK (
                            jegy_tipus IN (
                                'TELJES_ARU', 'KEDVEZMENYES',
                                'DIAK', 'NYUGDIJAS'
                            )
                        ),
                        kocsi_osztaly TEXT NOT NULL DEFAULT 'NEM_IC'
                            CHECK (kocsi_osztaly IN (
                                'MASODIK', 'ELSO', 'PREMIUM', 'NEM_IC'
                            )),
                        utasok_szama INTEGER NOT NULL
                            CHECK (utasok_szama BETWEEN 1 AND 6),
                        vegosszeg INTEGER NOT NULL,
                        allapot TEXT NOT NULL DEFAULT 'AKTIV'
                            CHECK (allapot IN ('AKTIV', 'LEMONDVA')),
                        letrehozva TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        indulas_id INTEGER REFERENCES allomasok(id),
                        erkezes_id INTEGER REFERENCES allomasok(id),
                        indulas TEXT,
                        erkezes TEXT,
                        indulas_ido TEXT,
                        erkezes_ido TEXT,
                        alap_ar INTEGER,
                        FOREIGN KEY (felhasznalo_id)
                            REFERENCES felhasznalok(id),
                        FOREIGN KEY (jarat_id)
                            REFERENCES jaratok(id)
                    )
                    """);
            stmt.executeUpdate("""
                    INSERT INTO foglalasok_uj (
                        id, felhasznalo_id, jarat_id, utazas_datuma,
                        jegy_tipus, kocsi_osztaly, utasok_szama,
                        vegosszeg, allapot,
                        letrehozva, indulas_id, erkezes_id, indulas,
                        erkezes, indulas_ido, erkezes_ido, alap_ar
                    )
                    SELECT
                        id, felhasznalo_id, jarat_id, utazas_datuma,
                        jegy_tipus,
                        CASE WHEN EXISTS (
                            SELECT 1 FROM jaratok j
                            WHERE j.id = foglalasok.jarat_id
                              AND lower(j.vonat_megnevezes) LIKE '%intercity%'
                        ) THEN 'MASODIK' ELSE 'NEM_IC' END,
                        utasok_szama, vegosszeg, allapot,
                        letrehozva, indulas_id, erkezes_id, indulas,
                        erkezes, indulas_ido, erkezes_ido, alap_ar
                    FROM foglalasok
                    """);
            stmt.execute("DROP TABLE foglalasok");
            stmt.execute("ALTER TABLE foglalasok_uj RENAME TO foglalasok");
            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(autoCommit);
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
            String kocsiOsztaly,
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
        LocalDate datum = ervenyesDatum(utazasDatuma);

        // Jegytípus ellenőrzése
        if (jegyTipus == null) {

            throw new IllegalArgumentException(
                    "Válassz jegytípust!"
            );
        }

        String tipus =
                jegyTipus.trim().toUpperCase(Locale.ROOT);

        if (!tipus.equals("TELJES_ARU")
                && !tipus.equals("KEDVEZMENYES")
                && !tipus.equals("DIAK")
                && !tipus.equals("NYUGDIJAS")) {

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

        boolean intercity = talalat.vonatMegnevezes() != null
                && talalat.vonatMegnevezes()
                .toLowerCase(Locale.ROOT)
                .contains("intercity");
        String osztaly = osztalyKodEllenorzese(kocsiOsztaly, intercity);
        int alapAr = osztalySzerintiAr(talalat.szakaszAr(), osztaly);

        if (alapAr < 0) {

            throw new IllegalArgumentException(
                    "Érvénytelen jegyár!"
            );
        }

        // Végösszeg kiszámítása
        long osszeg = (long) alapAr * utasokSzama;

        // A kedvezményes, diák- és nyugdíjasjegyek félárúak.
        if (!tipus.equals("TELJES_ARU")) {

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

            conn.setAutoCommit(false);

            try {
                if (intercity) {
                    int foglalt = foglaltHelyek(
                            conn, jaratId, datum.toString(), osztaly
                    );
                    int kapacitas = osztalyKapacitas(osztaly);
                    if (foglalt + utasokSzama > kapacitas) {
                        throw new IllegalArgumentException(
                                "Nincs elegendő szabad hely a kiválasztott osztályon."
                        );
                    }
                }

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
                        kocsi_osztaly,

                        utasok_szama,
                        alap_ar,
                        vegosszeg,

                        allapot
                    )

                    VALUES (
                        ?, ?, ?, ?, ?, ?, ?,
                        ?, ?, ?, ?, ?, ?, ?, 'AKTIV'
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
                stmt.setString(11, osztaly);

                stmt.setInt(12, utasokSzama);
                stmt.setInt(13, alapAr);
                stmt.setInt(14, vegosszeg);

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

                List<UlesFoglalas> helyek = intercity
                        ? ulesekKiosztasa(
                                conn,
                                foglalasId,
                                jaratId,
                                datum.toString(),
                                osztaly,
                                utasokSzama,
                                true
                        )
                        : List.of();

                conn.commit();

                // A létrehozott foglalás visszaadása
                return new Booking(

                        foglalasId,
                        felhasznaloId,
                        jaratId,
                        talalat.vonatMegnevezes(),

                        indulasId,
                        erkezesId,

                        talalat.indulas(),
                        talalat.erkezes(),

                        talalat.indulasIdo(),
                        talalat.erkezesIdo(),

                        datum.toString(),
                        tipus,
                        osztaly,
                        helyek,

                        utasokSzama,
                        alapAr,
                        vegosszeg,

                        "AKTIV"
                );
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    private LocalDate ervenyesDatum(String datumSzoveg) {
        LocalDate datum;
        try {
            datum = LocalDate.parse(datumSzoveg);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new IllegalArgumentException("Érvénytelen utazási dátum!");
        }
        if (datum.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Múltbeli dátumra nem lehet foglalni!"
            );
        }
        return datum;
    }

    private String osztalyKodEllenorzese(
            String kod,
            boolean intercity
    ) {
        String osztaly = kod == null
                ? (intercity ? "MASODIK" : "NEM_IC")
                : kod.trim().toUpperCase(Locale.ROOT);
        boolean ervenyes = intercity
                ? List.of("MASODIK", "ELSO", "PREMIUM").contains(osztaly)
                : "NEM_IC".equals(osztaly);
        if (!ervenyes) {
            throw new IllegalArgumentException(
                    intercity
                            ? "Válassz érvényes InterCity-osztályt!"
                            : "Ezen a vonattípuson nincs osztályválasztás."
            );
        }
        return osztaly;
    }

    private int osztalyKapacitas(String osztaly) {
        return switch (osztaly) {
            case "MASODIK" -> 400;
            case "ELSO" -> 150;
            case "PREMIUM" -> 30;
            default -> 0;
        };
    }

    private int osztalySzerintiAr(int alapAr, String osztaly) {
        return switch (osztaly) {
            case "ELSO" -> (int) Math.round(alapAr * 1.5);
            case "PREMIUM" -> Math.multiplyExact(alapAr, 2);
            default -> alapAr;
        };
    }

    private int foglaltHelyek(
            Connection conn,
            int jaratId,
            String datum,
            String osztaly
    ) throws SQLException {
        String sql = """
                SELECT COUNT(*)
                FROM foglalas_helyek
                WHERE jarat_id = ?
                  AND utazas_datuma = ?
                  AND kocsi_osztaly = ?
                  AND aktiv = 1
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, jaratId);
            stmt.setString(2, datum);
            stmt.setString(3, osztaly);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private List<UlesFoglalas> ulesekKiosztasa(
            Connection conn,
            int foglalasId,
            int jaratId,
            String datum,
            String osztaly,
            int darab,
            boolean aktiv
    ) throws SQLException {
        Set<String> foglaltUlesek = new HashSet<>();
        String foglaltSql = """
                SELECT kocsi_szam, ules_szam
                FROM foglalas_helyek
                WHERE jarat_id = ?
                  AND utazas_datuma = ?
                  AND kocsi_osztaly = ?
                  AND (aktiv = 1 OR foglalas_id = ?)
                """;
        try (PreparedStatement stmt = conn.prepareStatement(foglaltSql)) {
            stmt.setInt(1, jaratId);
            stmt.setString(2, datum);
            stmt.setString(3, osztaly);
            stmt.setInt(4, foglalasId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    foglaltUlesek.add(
                            rs.getInt("kocsi_szam") + ":"
                                    + rs.getInt("ules_szam")
                    );
                }
            }
        }

        int kocsik = switch (osztaly) {
            case "MASODIK" -> 10;
            case "ELSO" -> 5;
            case "PREMIUM" -> 1;
            default -> 0;
        };
        int ulesekKocsinkent = switch (osztaly) {
            case "MASODIK" -> 40;
            case "ELSO", "PREMIUM" -> 30;
            default -> 0;
        };

        List<UlesFoglalas> szabadUlesek = new ArrayList<>();
        for (int kocsi = 1; kocsi <= kocsik; kocsi++) {
            for (int ules = 1; ules <= ulesekKocsinkent; ules++) {
                if (!foglaltUlesek.contains(kocsi + ":" + ules)) {
                    szabadUlesek.add(new UlesFoglalas(kocsi, ules));
                }
            }
        }

        if (szabadUlesek.size() < darab) {
            throw new IllegalArgumentException(
                    "Nincs elegendő szabad hely a kiválasztott osztályon."
            );
        }

        List<UlesFoglalas> kiosztott = kozeliUlesekKivalasztasa(
                szabadUlesek, darab
        );

        String insertSql = """
                INSERT INTO foglalas_helyek (
                    foglalas_id, jarat_id, utazas_datuma,
                    kocsi_osztaly, kocsi_szam, ules_szam, aktiv
                ) VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement stmt = conn.prepareStatement(insertSql)) {
            for (UlesFoglalas hely : kiosztott) {
                stmt.setInt(1, foglalasId);
                stmt.setInt(2, jaratId);
                stmt.setString(3, datum);
                stmt.setString(4, osztaly);
                stmt.setInt(5, hely.kocsiSzam());
                stmt.setInt(6, hely.ulesSzam());
                stmt.setInt(7, aktiv ? 1 : 0);
                stmt.addBatch();
            }
            stmt.executeBatch();
        }

        return List.copyOf(kiosztott);
    }

    private List<UlesFoglalas> kozeliUlesekKivalasztasa(
            List<UlesFoglalas> szabadUlesek,
            int darab
    ) {
        Map<Integer, List<Integer>> kocsik = new TreeMap<>();
        for (UlesFoglalas hely : szabadUlesek) {
            kocsik.computeIfAbsent(hely.kocsiSzam(), kulcs -> new ArrayList<>())
                    .add(hely.ulesSzam());
        }

        // Ha van elég hely egy kocsiban, a legközelebbi üléscsoportot választjuk.
        List<List<UlesFoglalas>> legjobbCsoportok = new ArrayList<>();
        int legkisebbTavolsag = Integer.MAX_VALUE;
        for (Map.Entry<Integer, List<Integer>> kocsi : kocsik.entrySet()) {
            List<Integer> ulesek = kocsi.getValue();
            if (ulesek.size() < darab) {
                continue;
            }

            for (int kezdet = 0; kezdet <= ulesek.size() - darab; kezdet++) {
                int tavolsag = ulesek.get(kezdet + darab - 1) - ulesek.get(kezdet);
                if (tavolsag < legkisebbTavolsag) {
                    legkisebbTavolsag = tavolsag;
                    legjobbCsoportok.clear();
                }
                if (tavolsag == legkisebbTavolsag) {
                    List<UlesFoglalas> csoport = new ArrayList<>();
                    for (int index = kezdet; index < kezdet + darab; index++) {
                        csoport.add(new UlesFoglalas(
                                kocsi.getKey(), ulesek.get(index)
                        ));
                    }
                    legjobbCsoportok.add(csoport);
                }
            }
        }

        if (!legjobbCsoportok.isEmpty()) {
            Collections.shuffle(legjobbCsoportok);
            return legjobbCsoportok.get(0);
        }

        // Ha egy kocsiban nem fér el minden utas, a legtöbb szabad hellyel
        // rendelkező kocsikkal kezdünk, és mindegyikben közeli helyeket keresünk.
        List<Map.Entry<Integer, List<Integer>>> rendezettKocsik =
                new ArrayList<>(kocsik.entrySet());
        rendezettKocsik.sort((a, b) -> Integer.compare(
                b.getValue().size(), a.getValue().size()
        ));

        List<UlesFoglalas> kiosztott = new ArrayList<>();
        int hatralevo = darab;
        for (Map.Entry<Integer, List<Integer>> kocsi : rendezettKocsik) {
            if (hatralevo == 0) {
                break;
            }
            int ebbol = Math.min(hatralevo, kocsi.getValue().size());
            kiosztott.addAll(legkozelebbiUlesAblak(
                    kocsi.getKey(), kocsi.getValue(), ebbol
            ));
            hatralevo -= ebbol;
        }
        return kiosztott;
    }

    private List<UlesFoglalas> legkozelebbiUlesAblak(
            int kocsiSzam,
            List<Integer> elerhetoUlesek,
            int darab
    ) {
        int legjobbKezdet = 0;
        int legkisebbTavolsag = Integer.MAX_VALUE;
        List<Integer> legjobbKezdetek = new ArrayList<>();
        for (int kezdet = 0; kezdet <= elerhetoUlesek.size() - darab; kezdet++) {
            int tavolsag = elerhetoUlesek.get(kezdet + darab - 1)
                    - elerhetoUlesek.get(kezdet);
            if (tavolsag < legkisebbTavolsag) {
                legkisebbTavolsag = tavolsag;
                legjobbKezdetek.clear();
            }
            if (tavolsag == legkisebbTavolsag) {
                legjobbKezdetek.add(kezdet);
            }
        }
        if (!legjobbKezdetek.isEmpty()) {
            Collections.shuffle(legjobbKezdetek);
            legjobbKezdet = legjobbKezdetek.get(0);
        }

        List<UlesFoglalas> eredmeny = new ArrayList<>();
        for (int index = legjobbKezdet; index < legjobbKezdet + darab; index++) {
            eredmeny.add(new UlesFoglalas(
                    kocsiSzam, elerhetoUlesek.get(index)
            ));
        }
        return eredmeny;
    }

    // A felhasználó saját foglalásainak lekérése
    public List<Booking> sajatFoglalasok(
            int felhasznaloId
    ) throws SQLException {

        List<Booking> foglalasok = new ArrayList<>();

        try (Connection conn = Database.connect()) {

            tablaLetrehozasa(conn);

            String sql = """
                    SELECT f.*, j.vonat_megnevezes
                    FROM foglalasok f
                    LEFT JOIN jaratok j ON j.id = f.jarat_id
                    WHERE f.felhasznalo_id = ?
                    ORDER BY f.id DESC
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
                                rs.getString("vonat_megnevezes"),

                                rs.getInt("indulas_id"),
                                rs.getInt("erkezes_id"),

                                rs.getString("indulas"),
                                rs.getString("erkezes"),

                                rs.getString("indulas_ido"),
                                rs.getString("erkezes_ido"),

                                rs.getString("utazas_datuma"),
                                rs.getString("jegy_tipus"),
                                rs.getString("kocsi_osztaly"),
                                foglalashozTartozoUlesek(
                                        conn, rs.getInt("id")
                                ),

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

    private List<UlesFoglalas> foglalashozTartozoUlesek(
            Connection conn,
            int foglalasId
    ) throws SQLException {
        List<UlesFoglalas> helyek = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement("""
                SELECT kocsi_szam, ules_szam
                FROM foglalas_helyek
                WHERE foglalas_id = ?
                ORDER BY kocsi_szam, ules_szam
                """)) {
            stmt.setInt(1, foglalasId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    helyek.add(new UlesFoglalas(
                            rs.getInt("kocsi_szam"),
                            rs.getInt("ules_szam")
                    ));
                }
            }
        }
        return List.copyOf(helyek);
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

                boolean sikeres = stmt.executeUpdate() > 0;
                if (sikeres) {
                    try (PreparedStatement helyStmt = conn.prepareStatement("""
                            UPDATE foglalas_helyek
                            SET aktiv = 0
                            WHERE foglalas_id = ?
                            """)) {
                        helyStmt.setInt(1, foglalasId);
                        helyStmt.executeUpdate();
                    }
                }
                return sikeres;
            }
        }
    }

    public boolean torles(int foglalasId, int felhasznaloId)
            throws SQLException {
        try (Connection conn = Database.connect()) {
            tablaLetrehozasa(conn);
            try (PreparedStatement stmt = conn.prepareStatement("""
                    DELETE FROM foglalasok
                    WHERE id = ?
                      AND felhasznalo_id = ?
                      AND allapot = 'LEMONDVA'
                    """)) {
                stmt.setInt(1, foglalasId);
                stmt.setInt(2, felhasznaloId);
                return stmt.executeUpdate() > 0;
            }
        }
    }
}
