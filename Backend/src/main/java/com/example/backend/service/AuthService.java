package com.example.backend.service;

import com.example.backend.database.Database;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.sql.*;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/*
 * AuthService.java
 *
 * Ez az osztály a felhasználók regisztrációjáért,
 * bejelentkezéséért és jogosultságainak ellenőrzéséért felel.
 * Kezeli a jelszavak biztonságos tárolását, létrehozza
 * a bejelentkezési tokeneket, és ellenőrzi, hogy a
 * felhasználó rendelkezik-e adminisztrátori jogosultsággal.
 */

@Service
public class AuthService {

    // A jelszavak titkosítás helyetti biztonságos hash-elésére szolgál
    private final BCryptPasswordEncoder encoder =
            new BCryptPasswordEncoder();

    // Biztonságos véletlenszám-generátor a tokenek létrehozásához
    private final SecureRandom random = new SecureRandom();

    // A bejelentkezett felhasználók tokenjeit és azonosítóit tárolja
    private final Map<String, Integer> sessions =
            new ConcurrentHashMap<>();

    // A sikeres bejelentkezéskor visszaküldött adatok
    public record LoginResult(int userId, boolean admin, String token) {}

    // Új felhasználó regisztrálása
    public void register(String nev, String email, String jelszo)
            throws SQLException {

        // A felesleges szóközök eltávolítása és az e-mail normalizálása
        nev = nev.trim();
        email = email.trim().toLowerCase(Locale.ROOT);

        // Kötelező mezők ellenőrzése
        if (nev.isBlank() || email.isBlank() || jelszo.isBlank()) {
            throw new IllegalArgumentException(
                    "Minden mező kitöltése kötelező!");
        }

        // E-mail-cím formátumának ellenőrzése
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("Érvénytelen e-mail-cím!");
        }

        // Minimum 8 karakteres jelszó megkövetelése
        if (jelszo.length() < 8) {
            throw new IllegalArgumentException(
                    "A jelszó legalább 8 karakter legyen!");
        }

        // Az új felhasználó mentése alapértelmezett (nem admin) jogosultsággal
        String sql = """
                INSERT INTO felhasznalok
                (nev, email, jelszo, admin)
                VALUES (?, ?, ?, 0)
                """;

        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, nev);
            stmt.setString(2, email);

            // A jelszót BCrypt-hash formájában tároljuk
            stmt.setString(3, encoder.encode(jelszo));

            stmt.executeUpdate();
        }
    }

    // Felhasználó bejelentkeztetése
    public LoginResult login(String nev, String jelszo)
            throws SQLException {

        // Felhasználó keresése név alapján, kis- és nagybetűktől függetlenül
        String sql = """
                SELECT id, jelszo, admin
                FROM felhasznalok
                WHERE nev = ? COLLATE NOCASE
                """;

        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, nev.trim());

            try (ResultSet rs = stmt.executeQuery()) {

                // Ha nem létezik a felhasználó, elutasítjuk a bejelentkezést
                if (!rs.next()) {
                    throw new ResponseStatusException(
                            HttpStatus.UNAUTHORIZED,
                            "Hibás bejelentkezési adatok!");
                }

                // Felhasználói adatok kiolvasása
                int id = rs.getInt("id");
                boolean admin = rs.getInt("admin") == 1;
                String taroltJelszo = rs.getString("jelszo");

                // Megállapítjuk, hogy a jelszó régi, egyszerű szöveges formátumú-e
                boolean regiJelszo = taroltJelszo != null
                        && !taroltJelszo.startsWith("$2");

                // Ellenőrizzük a megadott jelszót
                boolean helyes = taroltJelszo != null
                        && (regiJelszo
                        ? taroltJelszo.equals(jelszo)
                        : encoder.matches(jelszo, taroltJelszo));

                if (!helyes) {
                    throw new ResponseStatusException(
                            HttpStatus.UNAUTHORIZED,
                            "Hibás bejelentkezési adatok!");
                }

                // A régi jelszót sikeres bejelentkezés után BCrypt-hashre cseréljük
                if (regiJelszo) {
                    try (PreparedStatement update = conn.prepareStatement(
                            "UPDATE felhasznalok SET jelszo = ? WHERE id = ?")) {

                        update.setString(1, encoder.encode(jelszo));
                        update.setInt(2, id);
                        update.executeUpdate();
                    }
                }

                // Véletlenszerű, 32 bájtos belépési token létrehozása
                byte[] bytes = new byte[32];
                random.nextBytes(bytes);

                String token = Base64.getUrlEncoder()
                        .withoutPadding()
                        .encodeToString(bytes);

                // A tokent összekapcsoljuk a felhasználó azonosítójával
                sessions.put(token, id);

                // Visszaadjuk a bejelentkezett felhasználó adatait
                return new LoginResult(id, admin, token);
            }
        }
    }

    // A profil soha nem tartalmazza a jelszó hash-ét.
    public record ProfilAdatok(String nev, String email) {}

    public ProfilAdatok profilLekerdezese(String authorization) throws SQLException {
        int id = felhasznaloIdLekerdezese(authorization);
        try (Connection conn = Database.connect()) {
            return profilLekerdezese(conn, id);
        }
    }

    ProfilAdatok profilLekerdezese(Connection conn, int id) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(
                "SELECT nev, email FROM felhasznalok WHERE id = ?")) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                            "A felhasználó nem található!");
                }
                return new ProfilAdatok(rs.getString("nev"), rs.getString("email"));
            }
        }
    }

    public ProfilAdatok profilMentese(String authorization, String nev, String email,
                                     String aktualisJelszo, String ujJelszo) throws SQLException {
        int id = felhasznaloIdLekerdezese(authorization);
        ProfilAdatok profil;
        try (Connection conn = Database.connect()) {
            profil = profilMentese(conn, id, nev, email, aktualisJelszo, ujJelszo);
        }
        if (ujJelszo != null && !ujJelszo.isEmpty()) {
            String aktualisToken = authorization.substring(7);
            // A jelszó módosítása után a többi munkamenetet lezárjuk.
            sessions.entrySet().removeIf(e -> e.getValue() == id
                    && !e.getKey().equals(aktualisToken));
        }
        return profil;
    }

    // Külön kapcsolatot fogad, így a teszt nem érinti az éles adatbázist.
    ProfilAdatok profilMentese(Connection conn, int id, String nev, String email,
                               String aktualisJelszo, String ujJelszo) throws SQLException {
        nev = nev == null ? "" : nev.trim();
        email = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (nev.isBlank() || nev.length() > 100 || email.length() > 254
                || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Érvénytelen név vagy e-mail-cím!");
        }
        boolean jelszoCsere = ujJelszo != null && !ujJelszo.isEmpty();
        if (jelszoCsere && (ujJelszo.isBlank() || ujJelszo.length() < 8
                || ujJelszo.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Az új jelszó legalább 8 karakter és legfeljebb 72 UTF-8 bájt legyen!");
        }
        String tarolt;
        String regiNev;
        try (PreparedStatement stmt = conn.prepareStatement(
                "SELECT nev, jelszo FROM felhasznalok WHERE id = ?")) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                            "A felhasználó nem található!");
                }
                tarolt = rs.getString("jelszo");
                regiNev = rs.getString("nev");
            }
        }
        // A bejelentkezés a régi jelszavakat már BCrypt-re alakítja.
        if (aktualisJelszo == null || tarolt == null || !tarolt.startsWith("$2")
                || aktualisJelszo.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72
                || !encoder.matches(aktualisJelszo, tarolt)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Hibás jelenlegi jelszó!");
        }
        String ujHash = jelszoCsere ? encoder.encode(ujJelszo) : tarolt;
        // A név alapú belépés miatt új, más által használt nevet nem engedünk.
        // A régi hash ellenőrzése megakadályozza egy időközbeni jelszócsere felülírását.
        String sql = """
                UPDATE felhasznalok SET nev = ?, email = ?, jelszo = ?
                WHERE id = ? AND jelszo = ?
                  AND (? = ? COLLATE NOCASE OR NOT EXISTS (
                      SELECT 1 FROM felhasznalok WHERE id <> ? AND nev = ? COLLATE NOCASE))
                  AND NOT EXISTS (SELECT 1 FROM felhasznalok
                      WHERE id <> ? AND email = ? COLLATE NOCASE)
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, nev);
            stmt.setString(2, email);
            stmt.setString(3, ujHash);
            stmt.setInt(4, id);
            stmt.setString(5, tarolt);
            stmt.setString(6, nev);
            stmt.setString(7, regiNev);
            stmt.setInt(8, id);
            stmt.setString(9, nev);
            stmt.setInt(10, id);
            stmt.setString(11, email);
            if (stmt.executeUpdate() != 1) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "A név vagy e-mail foglalt, vagy az adatok időközben változtak!");
            }
        } catch (SQLException e) {
            if (e.getErrorCode() == 19) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "A megadott e-mail-cím már használatban van!");
            }
            throw e;
        }
        return new ProfilAdatok(nev, email);
    }

    // A kijelentkezés érvényteleníti az aktuális belépési tokent.
    public void logout(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")
                || authorization.substring(7).isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Bejelentkezés szükséges!");
        }

        // Ismételt kijelentkezés esetén sincs szükség újabb műveletre.
        sessions.remove(authorization.substring(7));
    }

    // Adminisztrátori jogosultság ellenőrzése
    public void adminEllenorzes(String authorization)
            throws SQLException {

        // Ellenőrizzük, hogy érkezett-e megfelelő hitelesítési token
        if (authorization == null
                || !authorization.startsWith("Bearer ")) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Bejelentkezés szükséges!");
        }

        // A Bearer előtag eltávolítása után kinyerjük a tokent
        String token = authorization.substring(7);

        // Megkeressük a tokenhez tartozó felhasználót
        Integer userId = sessions.get(token);

        if (userId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Érvénytelen munkamenet!");
        }

        // Az adatbázisban ellenőrizzük az adminjogosultságot
        try (Connection conn = Database.connect();
             PreparedStatement stmt = conn.prepareStatement(
                     "SELECT admin FROM felhasznalok WHERE id = ?")) {

            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {

                // Csak adminisztrátor hajthat végre védett műveleteket
                if (!rs.next() || rs.getInt("admin") != 1) {
                    throw new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "Nincs admin jogosultság!");
                }
            }
        }
    }
    // A bejelentkezett felhasználó azonosítójának lekérése
    public int felhasznaloIdLekerdezese(String authorization) {

        // Ellenőrizzük, hogy van-e érvényes Authorization fejléc
        if (authorization == null
                || !authorization.startsWith("Bearer ")) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Bejelentkezés szükséges!"
            );
        }

        // A token kinyerése
        String token = authorization.substring(7);

        // A tokenhez tartozó felhasználó azonosítójának lekérése
        Integer userId = sessions.get(token);

        // Érvénytelen vagy lejárt munkamenet ellenőrzése
        if (userId == null) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Érvénytelen munkamenet!"
            );
        }

        return userId;
    }
}
