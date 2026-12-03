/*
 * MegalloController.java
 *
 * Ez az osztály a köztes megállók kezeléséhez
 * szükséges REST API-végpontokért felel.
 *
 * A lekérdezés mindenki számára elérhető,
 * de a hozzáadás, módosítás és törlés
 * adminisztrátori jogosultsághoz kötött.
 */

package com.example.backend.controller;

import com.example.backend.model.Megallo;
import com.example.backend.service.MegalloService;
import com.example.backend.service.AuthService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/jaratok/{jaratId}/megallok")
public class MegalloController {

    private final MegalloService megalloService;
    private final AuthService authService;

    // Konstruktor
    public MegalloController(
            MegalloService megalloService,
            AuthService authService) {

        this.megalloService = megalloService;
        this.authService = authService;
    }

    // A frontendtől érkező megállóadatok
    public record MegalloRequest(
            int allomasId,
            int sorrend,
            String erkezesIdo,
            String indulasIdo
    ) {}

    // Egy járat megállóinak lekérése
    @GetMapping
    public List<Megallo> jaratMegalloi(
            @PathVariable int jaratId)
            throws SQLException {

        return megalloService.jaratMegalloi(jaratId);
    }

    // Új köztes megálló hozzáadása
    @PostMapping
    public void hozzaadas(
            @RequestHeader(
                    value = "Authorization",
                    required = false) String token,
            @PathVariable int jaratId,
            @RequestBody MegalloRequest request)
            throws SQLException {

        authService.adminEllenorzes(token);

        try {

            megalloService.hozzaadas(
                    jaratId,
                    request.allomasId(),
                    request.sorrend(),
                    request.erkezesIdo(),
                    request.indulasIdo()
            );

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );

        } catch (SQLException e) {

            adatbazisHiba(e);
        }
    }

    // Meglévő köztes megálló módosítása
    @PutMapping("/{id}")
    public void modositas(
            @RequestHeader(
                    value = "Authorization",
                    required = false) String token,
            @PathVariable int jaratId,
            @PathVariable int id,
            @RequestBody MegalloRequest request)
            throws SQLException {

        authService.adminEllenorzes(token);

        try {

            boolean sikeres = megalloService.modositas(
                    id,
                    jaratId,
                    request.allomasId(),
                    request.sorrend(),
                    request.erkezesIdo(),
                    request.indulasIdo()
            );

            if (!sikeres) {

                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "A megálló nem található!"
                );
            }

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );

        } catch (SQLException e) {

            adatbazisHiba(e);
        }
    }

    // Köztes megálló törlése
    @DeleteMapping("/{id}")
    public void torles(
            @RequestHeader(
                    value = "Authorization",
                    required = false) String token,
            @PathVariable int jaratId,
            @PathVariable int id)
            throws SQLException {

        authService.adminEllenorzes(token);

        if (!megalloService.torles(jaratId, id)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "A megálló nem található!"
            );
        }
    }

    // Adatbázisbeli megszorítások kezelése
    private void adatbazisHiba(SQLException e)
            throws SQLException {

        if (e.getErrorCode() == 19) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A sorrend már foglalt, vagy "
                            + "érvénytelen adatot adtál meg!"
            );
        }

        throw e;
    }
}