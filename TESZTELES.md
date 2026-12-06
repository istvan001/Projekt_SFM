# JegyGo – Tesztelési dokumentáció

**Tesztelés dátuma:** 2026. december 6.  
**Fejlesztési ág:** `SS`  
**Környezet:** Windows, IntelliJ IDEA, OpenJDK 23.0.2, JavaFX frontend, Spring Boot backend, SQLite adatbázis.

## 1. A tesztelés célja

A felhasználói fiókkezelés, a jegyfoglalási folyamat és az adminisztrátori adatkezelés ellenőrzése, valamint a fejlesztések után az automatizált backendtesztek együttes futtatása.

## 2. Kézi funkcionális tesztek

A táblázat a fejlesztés során végrehajtott és sikeresként visszajelzett próbákat foglalja össze.

| Azonosító | Tesztelt funkció | Ellenőrzött eredmény | Minősítés |
|---|---|---|---|
| K01 | Állomáskereső találati listája | A találati lista méretezési hibájának javítása | Sikeres |
| K02 | Kijelentkezés | Visszatérés a bejelentkezési felületre | Sikeres |
| K03 | Profil megnyitása | A saját név és e-mail-cím megjelenik | Sikeres |
| K04 | Profiladatok mentése | A módosítás menthető, visszajelzés jelenik meg | Sikeres |
| K05 | Jelszómódosítás | Az új jelszó hosszának ellenőrzése és a módosítás működése | Sikeres |
| K06 | Változatlan profil mentése | Nem jelenik meg megtévesztő sikeres mentési üzenet | Sikeres |
| K07 | E-mail-alapú bejelentkezés | Bejelentkezés e-mail-címmel | Sikeres |
| K08 | Hibás bejelentkezés | Általános hibaüzenet jelenik meg | Sikeres |
| K09 | Foglalt e-mail-cím regisztrációkor | A backend elutasítja a regisztrációt (HTTP 409) | Sikeres |
| K10 | Járatkeresés és jegyfoglalás | A kiválasztott járatra létrejön a foglalás | Sikeres |
| K11 | Kedvezmény és utasszám | Két 50%-os kedvezményű, 3950 Ft alapárú jegy összesen 3950 Ft | Sikeres |
| K12 | Saját foglalások | A foglalási adatok és az aktív állapot megjelennek | Sikeres |
| K13 | Foglalás lemondása | Az állapot LEMONDVA értékre változik | Sikeres |
| K14 | Lemondott foglalás törlése | A foglalás eltűnik a listából | Sikeres |
| K15 | InterCity ülőhelykiosztás | Két utas külön ülőhelyet kap, a vizsgált foglalások helyei nem ütköznek | Sikeres |
| K16 | Ülőhelyek felszabadítása | Lemondáskor az érintett helyek `aktiv` értéke 0 lesz; a másik aktív foglalás változatlan | Sikeres |
| K17 | Felhasználói foglalások elkülönítése | Másik normál felhasználó nem látja az előző fiók foglalásait | Sikeres |
| K18 | Adminisztrátori járatkezelés | Tesztjárat hozzáadása, módosítása és törlése | Sikeres |
| K19 | Adminisztrátori állomáskezelés | Tesztállomás hozzáadása, módosítása és törlése | Sikeres |
| K20 | Adminisztrátori megállókezelés | Tesztmegálló hozzáadása, módosítása és törlése | Sikeres |
| K21 | Adminisztrátori navigáció | A korábban hiányzó Profilom és Kijelentkezés gombok megjelennek a másik két adminoldalon is | Sikeres |

## 3. Automatizált backendtesztek

A Backend modul tesztjeinek együttes IntelliJ-futtatása során **14 tesztből 14 sikeres** volt, a kijelzett futási idő 5 másodperc 49 ezredmásodperc.

| Tesztosztály | Tesztek száma | Eredmény |
|---|---:|---|
| `AuthServiceLogoutTest` | 2 | Sikeres |
| `AuthServiceProfilTest` | 3 | Sikeres |
| `AuthServiceLoginTest` | 4 | Sikeres |
| `AuthServiceAdminTest` | 4 | Sikeres |
| További backendteszt (neve a rendelkezésre álló képen nem látható) | 1 | Sikeres |
| **Összesen** | **14** | **14 sikeres, 0 sikertelen** |

A hitelesítési és fiókkezelési tesztek lefedik többek között az aktuális munkamenet érvénytelenítését, a hiányzó token kezelését, a profilmentést és jelszócserét, a hibás jelszó és foglalt e-mail-cím elutasítását, az e-mail-alapú bejelentkezést, az azonos nevű fiókok kezelését és a régi jelszó migrációját.

### 3.1. Adminisztrátori jogosultsági tesztek

| Eset | Elvárt eredmény | Teszteredmény |
|---|---|---|
| Hiányzó token | HTTP 401 Unauthorized | Sikeres |
| Érvénytelen token | HTTP 401 Unauthorized | Sikeres |
| Normál felhasználó | HTTP 403 Forbidden | Sikeres |
| Adminisztrátor | Hozzáférés engedélyezése | Sikeres |

A kód áttekintésekor az `adminEllenorzes` metódus kilenc hivatkozása látható: három-három az `AllomasController`, a `JaratController` és a `MegalloController` osztályban. Az automatizált jogosultsági tesztek a szolgáltatás ellenőrzését igazolják; nem helyettesítik mind a kilenc HTTP-végpont külön integrációs tesztelését.

### 3.2. A tesztek megismétlése

Az IntelliJ IDEA Project paneljén a `Backend/src/test/java` mappára jobb egérgombbal kattintva az összes teszt futtatása választható. A futtatás során megjelenő Mockito/Java agent figyelmeztetések a vizsgált futást nem akadályozták meg.

## 4. Összegzés és korlátok

Az elvégzett kézi próbák és a 14 sikeres automatizált teszt alapján a vizsgált funkciók működtek. Ez nem igazolja az összes lehetséges bemenet, párhuzamos foglalás vagy jogosultsági végpont hibamentességét. Az inaktív ülőhelyek újbóli automatikus kioszthatóságát a kézi próba nem bizonyította közvetlenül; az adatbázisbeli inaktívvá válás igazolt.

A tesztelés helyi adatbázison történt. A tesztadatokat tartalmazó adatbázisfájl módosítását nem kell a dokumentációval együtt commitolni. A végleges egyesítés előtt célszerű ellenőrizni az SS és a main ág eltéréseit, majd az egyesítés után ismét lefuttatni a teszteket.
