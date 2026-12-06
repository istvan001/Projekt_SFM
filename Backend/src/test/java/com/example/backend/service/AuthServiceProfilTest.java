package com.example.backend.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceProfilTest {
    private final AuthService service = new AuthService();
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    // Minden teszt saját, memóriában lévő adatbázist használ.
    private Connection tesztAdatbazis() throws SQLException {
        Connection conn = DriverManager.getConnection("jdbc:sqlite::memory:");
        try (var stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE felhasznalok (id INTEGER PRIMARY KEY, nev TEXT NOT NULL, "
                    + "email TEXT NOT NULL UNIQUE, jelszo TEXT NOT NULL, admin INTEGER NOT NULL)");
        }
        try (var stmt = conn.prepareStatement("INSERT INTO felhasznalok VALUES (?, ?, ?, ?, ?)")) {
            stmt.setInt(1, 1);
            stmt.setString(2, "Teszt Elek");
            stmt.setString(3, "teszt@example.com");
            stmt.setString(4, encoder.encode("Tesztjelszo1"));
            stmt.setInt(5, 0);
            stmt.executeUpdate();
            stmt.setInt(1, 2);
            stmt.setString(2, "Masik Elek");
            stmt.setString(3, "masik@example.com");
            stmt.setInt(5, 1);
            stmt.executeUpdate();
        }
        return conn;
    }

    @Test
    void profilMenteseEsJelszocsere() throws SQLException {
        try (Connection conn = tesztAdatbazis()) {
            var profil = service.profilLekerdezese(conn, 1);
            assertEquals("Teszt Elek", profil.nev());
            service.profilMentese(conn, 1, "Uj Elek", "UJ@example.com", "Tesztjelszo1", "UjJelszo123");
            assertEquals(new AuthService.ProfilAdatok("Uj Elek", "uj@example.com"),
                    service.profilLekerdezese(conn, 1));
            assertEquals("Masik Elek", service.profilLekerdezese(conn, 2).nev());
            try (var stmt = conn.createStatement(); var rs = stmt.executeQuery(
                    "SELECT jelszo, admin FROM felhasznalok WHERE id = 1")) {
                assertTrue(rs.next());
                assertTrue(encoder.matches("UjJelszo123", rs.getString("jelszo")));
                assertFalse(encoder.matches("Tesztjelszo1", rs.getString("jelszo")));
                assertEquals(0, rs.getInt("admin"));
            }
        }
    }

    @Test
    void hibasJelszoEsFoglaltEmailElutasitasa() throws SQLException {
        try (Connection conn = tesztAdatbazis()) {
            var hiba = assertThrows(ResponseStatusException.class,
                    () -> service.profilMentese(conn, 1, "Uj Elek", "uj@example.com", "rossz", ""));
            assertEquals(HttpStatus.FORBIDDEN, hiba.getStatusCode());
            var foglalt = assertThrows(ResponseStatusException.class,
                    () -> service.profilMentese(conn, 1, "Uj Elek", "masik@example.com", "Tesztjelszo1", ""));
            assertEquals(HttpStatus.CONFLICT, foglalt.getStatusCode());
            var nevFoglalt = assertThrows(ResponseStatusException.class,
                    () -> service.profilMentese(conn, 1, "masik elek", "uj@example.com", "Tesztjelszo1", ""));
            assertEquals(HttpStatus.CONFLICT, nevFoglalt.getStatusCode());
            assertEquals("Teszt Elek", service.profilLekerdezese(conn, 1).nev());
        }
    }

    @Test
    void tokenNelkulNemErhetoEl() {
        var hiba = assertThrows(ResponseStatusException.class, () -> service.profilLekerdezese(null));
        assertEquals(HttpStatus.UNAUTHORIZED, hiba.getStatusCode());
        var mentesHiba = assertThrows(ResponseStatusException.class,
                () -> service.profilMentese(null, "Nev", "nev@example.com", "jelszo123", ""));
        assertEquals(HttpStatus.UNAUTHORIZED, mentesHiba.getStatusCode());
    }
}
