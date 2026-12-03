
/*
 * AllomasController.java
 *
 * Ez az osztály az állomásokhoz kapcsolódó
 * REST API-végpontok kezeléséért felel.
 * Biztosítja a frontend és a backend közötti
 * kommunikációt és az adminisztrátori jogosultságok
 * ellenőrzését.
 */

package com.example.backend.controller;

import com.example.backend.model.Allomas;
import com.example.backend.service.AllomasService;
import com.example.backend.service.AuthService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/allomasok")
public class AllomasController {

    private final AllomasService allomasService;
    private final AuthService authService;

    // A szükséges service osztályok átadása
    public AllomasController(AllomasService allomasService,
                             AuthService authService) {

        this.allomasService = allomasService;
        this.authService = authService;
    }

    // A frontendtől érkező állomásadatok szerkezete
    public record AllomasRequest(
            String nev,
            String telepules,
            String varmegye
    ) {}

    // Az összes állomás lekérése
    @GetMapping
    public List<Allomas> osszesAllomas() throws SQLException {

        return allomasService.osszesAllomas();
    }

    // Új állomás hozzáadása
    @PostMapping
    public void hozzaadas(
            @RequestHeader(value = "Authorization",
                    required = false) String token,
            @RequestBody AllomasRequest request)
            throws SQLException {

        authService.adminEllenorzes(token);

        try {

            allomasService.hozzaadas(
                    request.nev(),
                    request.telepules(),
                    request.varmegye()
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

    // Meglévő állomás módosítása
    @PutMapping("/{id}")
    public void modositas(
            @RequestHeader(value = "Authorization",
                    required = false) String token,
            @PathVariable int id,
            @RequestBody AllomasRequest request)
            throws SQLException {

        authService.adminEllenorzes(token);

        try {

            boolean sikeres = allomasService.modositas(
                    id,
                    request.nev(),
                    request.telepules(),
                    request.varmegye()
            );

            if (!sikeres) {

                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Az állomás nem található!"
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

    // Állomás törlése
    @DeleteMapping("/{id}")
    public void torles(
            @RequestHeader(value = "Authorization",
                    required = false) String token,
            @PathVariable int id)
            throws SQLException {

        authService.adminEllenorzes(token);

        try {

            if (!allomasService.torles(id)) {

                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Az állomás nem található!"
                );
            }

        } catch (SQLException e) {

            adatbazisHiba(e);
        }
    }

    // Adatbázisbeli megszorítások megsértésének kezelése
    private void adatbazisHiba(SQLException e)
            throws SQLException {

        if (e.getErrorCode() == 19) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Az állomás már létezik, vagy a művelet "
                            + "adatbázisbeli megszorításba ütközik!"
            );
        }

        throw e;
    }
}
