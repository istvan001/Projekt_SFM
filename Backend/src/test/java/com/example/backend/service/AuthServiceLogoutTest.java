package com.example.backend.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceLogoutTest {

    @Test
    @SuppressWarnings("unchecked")
    void kijelentkezesCsakAzAktualisTokentErvenyteleniti() {
        AuthService service = new AuthService();
        // Előkészített munkamenetek: a teszt nem módosítja a valódi adatbázist.
        Map<String, Integer> sessions = (Map<String, Integer>)
                ReflectionTestUtils.getField(service, "sessions");
        assertNotNull(sessions);
        sessions.put("aktualis-token", 1);
        sessions.put("masik-token", 2);

        service.logout("Bearer aktualis-token");

        var hiba = assertThrows(ResponseStatusException.class,
                () -> service.felhasznaloIdLekerdezese("Bearer aktualis-token"));
        assertEquals(HttpStatus.UNAUTHORIZED, hiba.getStatusCode());
        assertEquals(2, service.felhasznaloIdLekerdezese("Bearer masik-token"));
        assertDoesNotThrow(() -> service.logout("Bearer aktualis-token"));
    }

    @Test
    void hianyzoTokenElutasitasa() {
        AuthService service = new AuthService();
        var hiba = assertThrows(ResponseStatusException.class,
                () -> service.logout(null));
        assertEquals(HttpStatus.UNAUTHORIZED, hiba.getStatusCode());
    }
}
