
/*
 * JaratController.java
 *
 * Ez az osztály a járatok kezeléséhez tartozó API-kérésekért felel.
 * Lehetővé teszi a járatok lekérését, hozzáadását,
 * módosítását és törlését.
 *
 * Az állomásokat az adatbázisbeli azonosítójuk alapján kezeli.
 * A kéréseket a JaratService felé továbbítja,
 * az adminisztrátori jogosultságokat pedig az AuthService
 * segítségével ellenőrzi.
 */

package com.example.backend.controller;

import com.example.backend.model.Allomas;
import com.example.backend.model.Jarat;
import com.example.backend.model.JaratTalalat;
import com.example.backend.service.AuthService;
import com.example.backend.service.JaratService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/jaratok")
public class JaratController {

    // A szükséges szolgáltatások
    private final JaratService jaratService;
    private final AuthService authService;

    // Konstruktor
    public JaratController(
            JaratService jaratService,
            AuthService authService) {

        this.jaratService = jaratService;
        this.authService = authService;
    }

    // Hozzáadáskor és módosításkor érkező adatok
    public record JaratRequest(
            int indulasId,
            int erkezesId,
            String indulasIdo,
            String erkezesIdo,
            int ar) {}

    // Az összes járat lekérése
    @GetMapping
    public List<Jarat> osszesJarat() throws SQLException {

        return jaratService.osszesJarat();
    }

    // Új járat hozzáadása
    @PostMapping
    public void hozzaadas(
            @RequestHeader(value = "Authorization", required = false)
            String token,
            @RequestBody JaratRequest request) throws SQLException {

        // Adminisztrátori jogosultság ellenőrzése
        authService.adminEllenorzes(token);

        try {

            // A járat adatainak továbbítása
            jaratService.hozzaadas(
                    request.indulasId(),
                    request.erkezesId(),
                    request.indulasIdo(),
                    request.erkezesIdo(),
                    request.ar()
            );

        } catch (IllegalArgumentException e) {

            // Hibás adatok esetén HTTP 400 válasz
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );
        }
    }

    // Meglévő járat módosítása
    @PutMapping("/{id}")
    public void modositas(
            @RequestHeader(value = "Authorization", required = false)
            String token,
            @PathVariable int id,
            @RequestBody JaratRequest request)
            throws SQLException {

        // Adminisztrátori jogosultság ellenőrzése
        authService.adminEllenorzes(token);

        try {

            // A járat módosítása azonosító alapján
            boolean sikeres = jaratService.modositas(
                    id,
                    request.indulasId(),
                    request.erkezesId(),
                    request.indulasIdo(),
                    request.erkezesIdo(),
                    request.ar()
            );

            // Ha a járat nem található
            if (!sikeres) {

                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "A járat nem található!"
                );
            }

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );
        }
    }

    // Járat törlése
    @DeleteMapping("/{id}")
    public void torles(
            @RequestHeader(value = "Authorization", required = false)
            String token,
            @PathVariable int id) throws SQLException {

        // Adminisztrátori jogosultság ellenőrzése
        authService.adminEllenorzes(token);

        // A járat törlése azonosító alapján
        if (!jaratService.torles(id)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "A járat nem található!"
            );
        }
    }

    // Tesztvégpont a backend működésének ellenőrzésére
    @GetMapping("/teszt")
    public String teszt() {

        return "A JegyGo backend sikeresen működik!";
    }

    // Az elérhető indulási állomások lekérése
    @GetMapping("/indulasi-allomasok")
    public List<Allomas> indulasiAllomasok()
            throws SQLException {

        return jaratService.indulasiAllomasok();
    }


    // Az elérhető célállomások lekérése
    @GetMapping("/celallomasok")
    public List<Allomas> celallomasok(

            @RequestParam("indulasId") int indulasId

    ) throws SQLException {

        try {

            return jaratService.celallomasok(indulasId);

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );
        }
    }

    // Járatok keresése köztes megállók alapján
    @GetMapping("/kereses")
    public List<JaratTalalat> jaratKeresese(
            @RequestParam("indulasId") int indulasId,
            @RequestParam("erkezesId") int erkezesId
    ) throws SQLException {

        try {

            return jaratService.jaratKeresese(
                    indulasId,
                    erkezesId
            );

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );
        }
    }
}
