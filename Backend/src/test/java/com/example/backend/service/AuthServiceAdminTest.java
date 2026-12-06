package com.example.backend.service;

import com.example.backend.database.Database;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mockStatic;

class AuthServiceAdminTest {

    @Test
    void hianyzoTokenElutasitasa() {
        AuthService service = new AuthService();
        var hiba = assertThrows(ResponseStatusException.class,
                () -> service.adminEllenorzes(null));
        assertEquals(HttpStatus.UNAUTHORIZED, hiba.getStatusCode());
    }

    @Test
    void ervenytelenTokenElutasitasa() {
        AuthService service = new AuthService();
        var hiba = assertThrows(ResponseStatusException.class,
                () -> service.adminEllenorzes("Bearer nem-letezo-token"));
        assertEquals(HttpStatus.UNAUTHORIZED, hiba.getStatusCode());
    }

    @Test
    void normalFelhasznaloElutasitasa() throws Exception {
        jogosultsagTeszt(0);
    }

    @Test
    void adminFelhasznaloEngedelyezese() throws Exception {
        jogosultsagTeszt(1);
    }

    @SuppressWarnings("unchecked")
    private void jogosultsagTeszt(int admin) throws Exception {
        AuthService service = new AuthService();
        Field mezo = AuthService.class.getDeclaredField("sessions");
        mezo.setAccessible(true);
        Map<String, Integer> sessions = (Map<String, Integer>) mezo.get(service);
        sessions.put("admin-teszt-token", 1);

        // Kulon, memoriaban letezo SQLite adatbazis; a projekt .db fajlja erintetlen.
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("CREATE TABLE felhasznalok (id INTEGER PRIMARY KEY, admin INTEGER)");
                stmt.executeUpdate("INSERT INTO felhasznalok VALUES (1, " + admin + ")");
            }
            try (MockedStatic<Database> adatbazis = mockStatic(Database.class)) {
                adatbazis.when(Database::connect).thenReturn(conn);
                if (admin == 0) {
                    var hiba = assertThrows(ResponseStatusException.class,
                            () -> service.adminEllenorzes("Bearer admin-teszt-token"));
                    assertEquals(HttpStatus.FORBIDDEN, hiba.getStatusCode());
                } else {
                    assertDoesNotThrow(() -> service.adminEllenorzes("Bearer admin-teszt-token"));
                }
            }
        } finally {
            sessions.remove("admin-teszt-token");
        }
    }
}
