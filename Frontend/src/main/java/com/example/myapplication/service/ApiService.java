
package com.example.myapplication.service;

import com.example.myapplication.model.Jarat;
import com.example.myapplication.model.JaratTalalat;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import com.example.myapplication.model.Allomas;
import java.util.HashMap;
import java.text.Collator;
import java.util.Locale;
import com.example.myapplication.model.Megallo;

/*
 * ApiService.java
 *
 * Ez az osztály a JegyGo JavaFX frontend és a Spring Boot
 * backend közötti kommunikációért felel.
 * HTTP-kéréseket küld a backend API-végpontjaira,
 * és feldolgozza a JSON-formátumban érkező válaszokat.
 * Kezeli a regisztrációt, a bejelentkezést, a munkamenet
 * adatait, valamint a járatok lekérését, hozzáadását és törlését.
 * A frontend ezen az osztályon keresztül éri el a backend
 * szolgáltatásait, közvetlen adatbázis-kapcsolat nélkül.
 */

public class ApiService {

    // A backend API alapértelmezett címe
    private static final String BASE_URL =
            "http://localhost:8080/api";

    // HTTP-kliens létrehozása 5 másodperces kapcsolódási időkorláttal
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    // A JSON-adatok átalakítására és feldolgozására szolgáló objektum
    private static final ObjectMapper JSON = new ObjectMapper();

    // A bejelentkezett felhasználó munkamenetének adatai
    private static String token;
    private static boolean admin;
    private static int userId = -1;

    // Visszaadja, hogy a bejelentkezett felhasználó adminisztrátor-e
    public static boolean isAdmin() {
        return admin;
    }

    // Visszaadja a bejelentkezett felhasználó azonosítóját
    public static int getUserId() {
        return userId;
    }

    // Közös metódus a backendnek küldött HTTP-kérések kezelésére
    private static JsonNode keres(
            String method, String path, Object adat)
            throws IOException, InterruptedException {

        // HTTP-kérés összeállítása a megadott API-végponthoz
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .timeout(Duration.ofSeconds(15));

        // Ha van bejelentkezési token, elküldjük a kérés fejlécében
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }

        if (adat != null) {

            // JSON-adatok küldése esetén beállítjuk a tartalomtípust
            builder.header("Content-Type", "application/json");

            // Az adatokat JSON-szöveggé alakítjuk és a kéréshez csatoljuk
            builder.method(method, HttpRequest.BodyPublishers.ofString(
                    JSON.writeValueAsString(adat),
                    StandardCharsets.UTF_8
            ));

        } else {

            // Ha nincs küldendő adat, üres törzzsel hozzuk létre a kérést
            builder.method(method,
                    HttpRequest.BodyPublishers.noBody());
        }

        // A HTTP-kérés elküldése és a backend válaszának fogadása
        HttpResponse<String> response = CLIENT.send(
                builder.build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );

        // Ellenőrizzük, hogy a kérés sikeres volt-e
        // A 200 és 299 közötti HTTP-státuszkódok sikeres választ jelentenek
        if (response.statusCode() < 200
                || response.statusCode() >= 300) {

            throw new IOException(
                    "Backend hiba (HTTP "
                            + response.statusCode() + ")"
            );
        }

        // Ha a backend nem küldött választörzset,
        // egy üres JSON-objektumot adunk vissza
        if (response.body().isBlank()) {
            return JSON.createObjectNode();
        }

        // A backend JSON-válaszát feldolgozható objektummá alakítjuk
        return JSON.readTree(response.body());
    }

    // Új felhasználó regisztrálása a backend segítségével
    public static void register(
            String nev, String email, String jelszo)
            throws IOException, InterruptedException {

        // A regisztrációs adatok elküldése POST-kéréssel
        keres("POST", "/auth/register",
                Map.of(
                        "nev", nev,
                        "email", email,
                        "jelszo", jelszo
                ));
    }

    // Felhasználó bejelentkeztetése
    public static int login(String nev, String jelszo)
            throws IOException, InterruptedException {

        // A korábbi bejelentkezési munkamenet adatainak törlése
        token = null;
        admin = false;
        userId = -1;

        // A bejelentkezési adatok elküldése a backendnek
        JsonNode valasz = keres(
                "POST", "/auth/login",
                Map.of("nev", nev, "jelszo", jelszo)
        );

        // A backend válaszából kiolvassuk a munkamenet adatait
        token = valasz.path("token").asText();
        admin = valasz.path("admin").asBoolean();
        userId = valasz.path("userId").asInt();

        // Visszaadjuk a bejelentkezett felhasználó azonosítóját
        return userId;
    }

    public record ProfilAdatok(String nev, String email) {}

    public static ProfilAdatok profilLekerdezese() throws IOException, InterruptedException {
        JsonNode valasz = keres("GET", "/auth/profile", null);
        return new ProfilAdatok(valasz.path("nev").asText(), valasz.path("email").asText());
    }

    public static ProfilAdatok profilMentese(String nev, String email,
                                            String aktualisJelszo, String ujJelszo)
            throws IOException, InterruptedException {
        JsonNode valasz = keres("PUT", "/auth/profile", Map.of(
                "nev", nev, "email", email, "aktualisJelszo", aktualisJelszo,
                "ujJelszo", ujJelszo));
        return new ProfilAdatok(valasz.path("nev").asText(), valasz.path("email").asText());
    }

    // Sikeres kijelentkezés után töröljük a helyi munkamenet adatait.
    public static void logout() throws IOException, InterruptedException {
        if (token != null && !token.isBlank()) {
            keres("POST", "/auth/logout", null);
        }
        token = null;
        admin = false;
        userId = -1;
    }

    // Az összes járat lekérése a backendből
    // Az összes járat lekérése a backendből
    public static List<Jarat> osszesJarat()
            throws IOException, InterruptedException {

        JsonNode valasz = keres("GET", "/jaratok", null);

        List<Jarat> jaratok = new ArrayList<>();

        for (JsonNode adat : valasz) {

            jaratok.add(new Jarat(
                    adat.path("id").asInt(),
                    adat.path("indulasId").asInt(),
                    adat.path("erkezesId").asInt(),
                    adat.path("indulas").asText(),
                    adat.path("erkezes").asText(),
                    adat.path("indulasIdo").asText(),
                    adat.path("erkezesIdo").asText(),

                    adat.path("ar").asInt()
            ));
        }

        return jaratok;
    }


    // Új járat hozzáadása a backend segítségével
    public static void jaratHozzaadasa(
            int indulasId,
            int erkezesId,
            String indulasIdo,
            String erkezesIdo,
            int ar)
            throws IOException, InterruptedException {

        // A járat adatainak elküldése POST-kéréssel
        keres("POST", "/jaratok",
                Map.of(
                        "indulasId", indulasId,
                        "erkezesId", erkezesId,
                        "indulasIdo", indulasIdo,
                        "erkezesIdo", erkezesIdo,
                        "ar", ar
                ));
    }




    // Járat törlése az azonosítója alapján
    public static void jaratTorlese(int id)
            throws IOException, InterruptedException {

        // DELETE-kérés küldése a megadott járat törléséhez
        keres("DELETE", "/jaratok/" + id, null);
    }
    // Új jegyfoglalás elküldése a Backendnek
    // Új foglalás létrehozása a kiválasztott szakaszra
    public static JsonNode foglalasLetrehozasa(

            int jaratId,

            int indulasId,
            int erkezesId,

            int indulasSorrend,
            int erkezesSorrend,

            String utazasDatuma,
            String jegyTipus,
            String kocsiOsztaly,
            int utasokSzama

    ) throws IOException, InterruptedException {

        return keres(
                "POST",
                "/foglalasok",

                Map.of(

                        "jaratId", jaratId,

                        "indulasId", indulasId,
                        "erkezesId", erkezesId,

                        "indulasSorrend", indulasSorrend,
                        "erkezesSorrend", erkezesSorrend,

                        "utazasDatuma", utazasDatuma,
                        "jegyTipus", jegyTipus,
                        "kocsiOsztaly", kocsiOsztaly,
                        "utasokSzama", utasokSzama

                )
        );
    }

    // A bejelentkezett felhasználó saját foglalásainak lekérése
    public static JsonNode sajatFoglalasok()
            throws IOException, InterruptedException {

        return keres(
                "GET",
                "/foglalasok/sajat",
                null
        );
    }

    // Foglalás lemondása az azonosító alapján
    public static void foglalasLemondasa(int foglalasId)
            throws IOException, InterruptedException {

        keres(
                "DELETE",
                "/foglalasok/" + foglalasId,
                null
        );
    }

    public static void lemondottFoglalasTorlese(int foglalasId)
            throws IOException, InterruptedException {
        keres(
                "DELETE",
                "/foglalasok/" + foglalasId + "/torles",
                null
        );
    }



    // Meglévő járat módosítása a backend segítségével
    public static void jaratModositasa(
            int id,
            int indulasId,
            int erkezesId,
            String indulasIdo,
            String erkezesIdo,
            int ar)
            throws IOException, InterruptedException {

        // A módosított adatok elküldése PUT-kéréssel
        keres("PUT", "/jaratok/" + id,
                Map.of(
                        "indulasId", indulasId,
                        "erkezesId", erkezesId,
                        "indulasIdo", indulasIdo,
                        "erkezesIdo", erkezesIdo,
                        "ar", ar
                ));
    }


    // Az összes állomás lekérése a backendből
    public static List<Allomas> osszesAllomas()
            throws IOException, InterruptedException {

        JsonNode valasz = keres("GET", "/allomasok", null);

        List<Allomas> allomasok = new ArrayList<>();

        // A JSON-válasz feldolgozása
        for (JsonNode adat : valasz) {

            allomasok.add(new Allomas(
                    adat.path("id").asInt(),
                    adat.path("nev").asText(),
                    adat.path("telepules").asText(),
                    adat.path("varmegye").asText(null)
            ));
        }

        // Állomások rendezése magyar ábécé szerint
        Collator collator = Collator.getInstance(
                Locale.forLanguageTag("hu-HU")
        );

        allomasok.sort((a, b) ->
                collator.compare(a.getNev(), b.getNev()));

        return allomasok;
    }



    // Új állomás hozzáadása
    public static void allomasHozzaadasa(
            String nev, String telepules, String varmegye)
            throws IOException, InterruptedException {

        keres("POST", "/allomasok",
                allomasAdatok(nev, telepules, varmegye));
    }

    // Meglévő állomás módosítása
    public static void allomasModositasa(
            int id, String nev,
            String telepules, String varmegye)
            throws IOException, InterruptedException {

        keres("PUT", "/allomasok/" + id,
                allomasAdatok(nev, telepules, varmegye));
    }

    // Állomás törlése
    public static void allomasTorlese(int id)
            throws IOException, InterruptedException {

        keres("DELETE", "/allomasok/" + id, null);
    }

    // Az állomásadatok összeállítása a HTTP-kérésekhez
    private static Map<String, Object> allomasAdatok(
            String nev, String telepules, String varmegye) {

        Map<String, Object> adatok = new HashMap<>();

        adatok.put("nev", nev);
        adatok.put("telepules", telepules);
        adatok.put("varmegye", varmegye);

        return adatok;
    }

    // ==========================================
// KÖZTES MEGÁLLÓK KEZELÉSE
// ==========================================

    // Egy adott járat köztes megállóinak lekérése
    public static List<Megallo> jaratMegalloi(int jaratId)
            throws IOException, InterruptedException {

        // GET-kérés küldése a backendnek
        JsonNode valasz = keres(
                "GET",
                "/jaratok/" + jaratId + "/megallok",
                null
        );

        List<Megallo> megallok = new ArrayList<>();

        // A JSON-válasz feldolgozása
        for (JsonNode adat : valasz) {

            megallok.add(new Megallo(
                    adat.path("id").asInt(),
                    adat.path("jaratId").asInt(),
                    adat.path("allomasId").asInt(),
                    adat.path("allomasNev").asText(),
                    adat.path("sorrend").asInt(),
                    adat.path("erkezesIdo").asText(),
                    adat.path("indulasIdo").asText()
            ));
        }

        return megallok;
    }

    // Új köztes megálló hozzáadása
    public static void megalloHozzaadasa(
            int jaratId,
            int allomasId,
            int sorrend,
            String erkezesIdo,
            String indulasIdo)
            throws IOException, InterruptedException {

        // A megálló adatainak elküldése POST-kéréssel
        keres(
                "POST",
                "/jaratok/" + jaratId + "/megallok",
                Map.of(
                        "allomasId", allomasId,
                        "sorrend", sorrend,
                        "erkezesIdo", erkezesIdo,
                        "indulasIdo", indulasIdo
                )
        );
    }

    // Meglévő köztes megálló módosítása
    public static void megalloModositasa(
            int jaratId,
            int megalloId,
            int allomasId,
            int sorrend,
            String erkezesIdo,
            String indulasIdo)
            throws IOException, InterruptedException {

        // A módosított adatok elküldése PUT-kéréssel
        keres(
                "PUT",
                "/jaratok/" + jaratId
                        + "/megallok/" + megalloId,
                Map.of(
                        "allomasId", allomasId,
                        "sorrend", sorrend,
                        "erkezesIdo", erkezesIdo,
                        "indulasIdo", indulasIdo
                )
        );
    }

    // Köztes megálló törlése
    public static void megalloTorlese(
            int jaratId,
            int megalloId)
            throws IOException, InterruptedException {

        // DELETE-kérés küldése a backendnek
        keres(
                "DELETE",
                "/jaratok/" + jaratId
                        + "/megallok/" + megalloId,
                null
        );
    }

    // ==========================================
// FELHASZNÁLÓI JÁRATKERESÉS
// ==========================================

    // Az elérhető indulási állomások lekérése
    public static List<Allomas> indulasiAllomasok()
            throws IOException, InterruptedException {

        JsonNode valasz = keres(
                "GET",
                "/jaratok/indulasi-allomasok",
                null
        );

        return allomasListaFeldolgozasa(valasz);
    }


    // A kiválasztott állomásról elérhető célállomások
    public static List<Allomas> celallomasok(int indulasId)
            throws IOException, InterruptedException {

        JsonNode valasz = keres(
                "GET",
                "/jaratok/celallomasok?indulasId=" + indulasId,
                null
        );

        return allomasListaFeldolgozasa(valasz);
    }


    // A backendből érkező állomáslista feldolgozása
    private static List<Allomas> allomasListaFeldolgozasa(
            JsonNode valasz) {

        List<Allomas> allomasok = new ArrayList<>();

        for (JsonNode adat : valasz) {

            allomasok.add(new Allomas(
                    adat.path("id").asInt(),
                    adat.path("nev").asText(),
                    adat.path("telepules").asText(),
                    adat.path("varmegye").asText(null)
            ));
        }

        // Magyar ábécé szerinti rendezés
        Collator collator = Collator.getInstance(
                Locale.forLanguageTag("hu-HU")
        );

        allomasok.sort((a, b) ->
                collator.compare(a.getNev(), b.getNev()));

        return allomasok;
    }


    // Járatok keresése köztes megállók alapján
    public static List<JaratTalalat> jaratKeresese(
            int indulasId,
            int erkezesId)
            throws IOException, InterruptedException {

        JsonNode valasz = keres(
                "GET",
                "/jaratok/kereses?indulasId=" + indulasId
                        + "&erkezesId=" + erkezesId,
                null
        );

        List<JaratTalalat> talalatok = new ArrayList<>();

        for (JsonNode adat : valasz) {

            talalatok.add(new JaratTalalat(

                    adat.path("jaratId").asInt(),

                    adat.path("indulasId").asInt(),
                    adat.path("erkezesId").asInt(),

                    adat.path("indulas").asText(),
                    adat.path("erkezes").asText(),

                    adat.path("indulasIdo").asText(),
                    adat.path("erkezesIdo").asText(),

                    adat.path("vonatMegnevezes").asText("Személyvonat"),

                    adat.path("indulasSorrend").asInt(),
                    adat.path("erkezesSorrend").asInt(),

                    adat.path("teljesAr").asInt(),
                    adat.path("szakaszAr").asInt()
            ));
        }

        return talalatok;
    }


}
