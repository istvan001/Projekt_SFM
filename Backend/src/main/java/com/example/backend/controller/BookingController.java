/*
 * BookingController.java
 *
 * A jegyfoglalások API-műveleteinek kezelése.
 */

package com.example.backend.controller;

import com.example.backend.model.Booking;
import com.example.backend.service.AuthService;
import com.example.backend.service.BookingService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/foglalasok")
public class BookingController {

    private final BookingService bookingService;
    private final AuthService authService;

    public BookingController(
            BookingService bookingService,
            AuthService authService
    ) {

        this.bookingService = bookingService;
        this.authService = authService;
    }

    // Az új foglalás során érkező adatok
    public record BookingRequest(

            int jaratId,

            int indulasId,
            int erkezesId,

            int indulasSorrend,
            int erkezesSorrend,

            String utazasDatuma,
            String jegyTipus,
            String kocsiOsztaly,
            int utasokSzama

    ) {}

    // Új foglalás létrehozása
    @PostMapping
    public Booking foglalasLetrehozasa(
            @RequestHeader(
                    value = "Authorization",
                    required = false
            ) String token,

            @RequestBody BookingRequest request

    ) throws SQLException {

        int felhasznaloId =
                authService.felhasznaloIdLekerdezese(token);

        try {

            return bookingService.foglalasLetrehozasa(

                    felhasznaloId,
                    request.jaratId(),

                    request.indulasId(),
                    request.erkezesId(),

                    request.indulasSorrend(),
                    request.erkezesSorrend(),

                    request.utazasDatuma(),
                    request.jegyTipus(),
                    request.kocsiOsztaly(),
                    request.utasokSzama()

            );

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );
        }
    }

    // Saját foglalások lekérése
    @GetMapping("/sajat")
    public List<Booking> sajatFoglalasok(
            @RequestHeader(
                    value = "Authorization",
                    required = false
            ) String token

    ) throws SQLException {

        int felhasznaloId =
                authService.felhasznaloIdLekerdezese(token);

        return bookingService.sajatFoglalasok(felhasznaloId);
    }

    // Foglalás lemondása
    @DeleteMapping("/{id}")
    public void lemondas(
            @RequestHeader(
                    value = "Authorization",
                    required = false
            ) String token,

            @PathVariable int id

    ) throws SQLException {

        int felhasznaloId =
                authService.felhasznaloIdLekerdezese(token);

        boolean sikeres = bookingService.lemondas(
                id,
                felhasznaloId
        );

        if (!sikeres) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "A foglalás nem található vagy már lemondták!"
            );
        }
    }

    @DeleteMapping("/{id}/torles")
    public void torles(
            @RequestHeader(value = "Authorization", required = false)
            String token,
            @PathVariable int id
    ) throws SQLException {
        int felhasznaloId = authService.felhasznaloIdLekerdezese(token);
        boolean sikeres = bookingService.torles(id, felhasznaloId);
        if (!sikeres) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "A lemondott foglalás nem található."
            );
        }
    }
}
