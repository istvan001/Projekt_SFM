package com.example.backend.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceLoginTest {
    private final AuthService service = new AuthService();
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    private Connection tesztAdatbazis() throws SQLException {
        Connection conn = DriverManager.getConnection("jdbc:sqlite::memory:");
        try (var stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE felhasznalok (id INTEGER PRIMARY KEY, nev TEXT NOT NULL, "
                    + "email TEXT NOT NULL UNIQUE, jelszo TEXT NOT NULL, admin INTEGER NOT NULL)");
        }
        try (var stmt = conn.prepareStatement("INSERT INTO felhasznalok VALUES (?, ?, ?, ?, ?)")) {
            stmt.setInt(1, 1);
            stmt.setString(2, "Azonos Nev");
            stmt.setString(3, "elso@example.com");
            stmt.setString(4, encoder.encode("Tesztjelszo1"));
            stmt.setInt(5, 0);
            stmt.executeUpdate();
            stmt.setInt(1, 2);
            stmt.setString(3, "masodik@example.com");
            stmt.setInt(5, 1);
            stmt.executeUpdate();
            stmt.setInt(1, 3);
            stmt.setString(2, "Regi Nev");
            stmt.setString(3, "regi@example.com");
            stmt.setString(4, "RegiJelszo1");
            stmt.setInt(5, 0);
            stmt.executeUpdate();
        }
        return conn;
    }

    @Test
    void emailAlapjanAzonosNevuFiokokElkulonitese() throws SQLException {
        try (var conn = tesztAdatbazis()) {
            var elso = service.login(conn, " ELSO@example.com ", "Tesztjelszo1");
            var masodik = service.login(conn, "masodik@example.com", "Tesztjelszo1");
            assertEquals(1, elso.userId());
            assertFalse(elso.admin());
            assertEquals(2, masodik.userId());
            assertTrue(masodik.admin());
            assertNotEquals(elso.token(), masodik.token());
            assertEquals(1, service.felhasznaloIdLekerdezese("Bearer " + elso.token()));
            assertEquals(2, service.felhasznaloIdLekerdezese("Bearer " + masodik.token()));
        }
    }

    @Test
    void azonosNevvelNemLehetBelepni() throws SQLException {
        try (var conn = tesztAdatbazis()) {
            var hiba = assertThrows(ResponseStatusException.class,
                    () -> service.login(conn, "Azonos Nev", "Tesztjelszo1"));
            assertEquals(HttpStatus.UNAUTHORIZED, hiba.getStatusCode());
        }
    }

    @Test
    void egyediNevEsRegiJelszoMigracioja() throws SQLException {
        try (var conn = tesztAdatbazis()) {
            assertEquals(3, service.login(conn, "regi nev", "RegiJelszo1").userId());
            try (var stmt = conn.createStatement(); var rs = stmt.executeQuery(
                    "SELECT jelszo FROM felhasznalok WHERE id = 3")) {
                assertTrue(rs.next());
                assertTrue(encoder.matches("RegiJelszo1", rs.getString("jelszo")));
            }
            assertEquals(3, service.login(conn, "regi@example.com", "RegiJelszo1").userId());
        }
    }

    @Test
    void hibasEsHianyzoAdatokElutasitasa() throws SQLException {
        try (var conn = tesztAdatbazis()) {
            assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                    () -> service.login(conn, "elso@example.com", "rossz")).getStatusCode());
            assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                    () -> service.login(conn, "nincs@example.com", "Tesztjelszo1")).getStatusCode());
            assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                    () -> service.login(conn, null, "Tesztjelszo1")).getStatusCode());
        }
    }
}
