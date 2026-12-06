# JegyGo – Vasúti jegyfoglaló rendszer

A JegyGo egy négyfős egyetemi csapatprojekt, amely a Szoftverfejlesztés tantárgy keretében készült. Az asztali alkalmazás célja a vasúti járatok keresése, a jegyárak kiszámítása, a jegyfoglalások kezelése és a menetrendi adatok adminisztrálása.

## 1. Főbb funkciók

### Járatok és menetrendek
- Járatok, állomások és köztes megállók nyilvántartása SQLite-adatbázisban.
- Indulási és érkezési időpontok, menetrendi adatok megjelenítése.
- Adminisztrátori felületen járatok, állomások és megállók hozzáadása, módosítása és törlése.

### Útvonaltervezés és keresés
- Indulási és érkezési állomás kiválasztása kereshető állomáslistából.
- Közvetlen, átszállás nélküli járatok keresése, a köztes megállók figyelembevételével.
- Menetidő, indulási és érkezési időpont, jegyár megjelenítése.
- Keresési eredmények szűrése vonattípus szerint.

### Jegyfoglalás és árkalkuláció
- Utazási dátum, jegytípus és utasszám kiválasztása.
- Teljes árú, diák- és nyugdíjasjegyek árának kiszámítása.
- InterCity járatokon kocsiosztály kiválasztása és automatikus ülőhelykiosztás.
- Aktív IC-ülőhelyfoglalások nyilvántartása és az azonos hely kétszeri aktív foglalásának megakadályozása.
- Foglalás létrehozása, lemondása és az érintett ülőhelyek felszabadítása.

### Felhasználók és foglaláskezelés
- Regisztráció és bejelentkezés e-mail-címmel vagy egyedi névvel.
- Saját profiladatok megtekintése és módosítása, jelszócsere.
- Saját foglalások megtekintése, lemondása és a lemondott foglalások törlése.
- Kijelentkezés és a bejelentkezési munkamenet érvénytelenítése.
- Normál felhasználói és adminisztrátori jogosultságok elkülönítése.

## 2. Alkalmazott technológiák

| Technológia | Felhasználás |
| --- | --- |
| Java 21 | A projekt fordítási célverziója |
| JavaFX 21.0.6, FXML | Grafikus felhasználói felület |
| Spring Boot | Backend és REST API |
| SQLite, JDBC | Adattárolás és adatbázis-kapcsolat |
| Jackson, JSON | Adatcsere a frontend és a backend között |
| BCrypt | Jelszavak hash-elése |
| Maven | Függőségek kezelése és fordítás |
| JUnit, Mockito | Automatizált backendtesztek |
| Git, GitHub, Trello | Verziókezelés és feladatkövetés |

## 3. A rendszer felépítése

```text
JavaFX frontend
       │ HTTP / REST API (JSON)
       ▼
Spring Boot backend
       │ JDBC / SQL
       ▼
SQLite adatbázis
```

A frontend a grafikus felületért és a felhasználói műveletek kezeléséért felel. A backend fogadja a kéréseket, ellenőrzi a jogosultságokat, végrehajtja az üzleti logikát és kezeli az adatbázis-műveleteket.

### Projektstruktúra

```text
Projekt_SFM/
├── Backend/
│   ├── pom.xml
│   └── src/
│       ├── main/       # Backend forráskód és erőforrások
│       └── test/       # Automatizált tesztek
├── Frontend/
│   ├── pom.xml
│   └── src/main/       # JavaFX forráskód, FXML és erőforrások
├── jegyfoglalo.db      # SQLite-adatbázis
├── README.md
└── TESZTELES.md        # Tesztelési dokumentáció
```

Az adatbázis fő táblái:

| Tábla | Tartalom |
| --- | --- |
| `allomasok` | Állomások adatai |
| `jaratok` | Járatok és menetrendi adatok |
| `jarat_megallok` | Járatok köztes megállói és sorrendjük |
| `felhasznalok` | Felhasználói adatok, jelszóhash és jogosultság |
| `foglalasok` | Jegyfoglalások és állapotuk |
| `foglalas_helyek` | IC-foglalásokhoz rendelt ülőhelyek |

## 4. Telepítés és indítás

### Előfeltételek
- JDK 21 vagy megfelelő újabb JDK (a projektet OpenJDK 23.0.2 környezetben is teszteltük).
- IntelliJ IDEA, Maven-támogatással.
- Git a repository klónozásához, illetve internetkapcsolat a Maven-függőségek első letöltéséhez.

### Projekt letöltése

```bash
git clone https://github.com/istvan001/Projekt_SFM.git
cd Projekt_SFM
```

Alternatívaként a GitHub **Code → Download ZIP** lehetőségével is letölthető a projekt. A ZIP-et ki kell csomagolni.

### Backend indítása IntelliJ IDEA-ban

1. Nyisd meg a projekt főmappáját az IntelliJ IDEA-ban.
2. Importáld mindkét modul `pom.xml` fájlját Maven-projektként, ha az IDE nem ismeri fel őket automatikusan. Állítsd be a megfelelő JDK-t.
3. Nyisd meg a `BackendApplication.java` fájlt (`com.example.backend.BackendApplication`).
4. A **Run → Edit Configurations** menüben a backend konfigurációjának **Working directory** mezője a projekt `Backend` mappájára mutasson, például `$PROJECT_DIR$/Backend`, ha a projekt főmappája van megnyitva.
5. Indítsd el a `BackendApplication` osztályt, és várd meg a sikeres indulást.

A frontend alapértelmezésben a `http://localhost:8080/api` címen éri el a backendet. A backend futása közben a 8080-as portnak rendelkezésre kell állnia.

### Frontend indítása

1. A backend maradjon futásban.
2. Nyisd meg a `Launcher.java` fájlt (`com.example.myapplication.model.Launcher`) a Frontend modulban.
3. A `main` metódus melletti zöld futtatásgombbal indítsd el az alkalmazást.
4. A bejelentkezési felületen regisztrálj egy tesztfiókot, vagy jelentkezz be egy meglévő fiókkal.

### Gyakori indítási hiba

Ha `HTTP 500` vagy `no such table: jaratok` hiba jelenik meg, ellenőrizd a backend munkamappáját és a meglévő `jegyfoglalo.db` fájl helyét. Az alapértelmezett adatbázis-útvonal `../jegyfoglalo.db`, a Backend mappából számítva. Szükség esetén a backend JVM-beállításában a `-Djegygo.db.path=...` opcióval megadható a meglévő adatbázis pontos elérési útja.

Nem szükséges külön adatbázisszervert telepíteni. Az IntelliJ Database paneljének SQLite-illesztőprogramja csak az IDE-n belüli adatbázis-megtekintéshez szükséges.

## 5. Használati útmutató

**Normál felhasználó:** bejelentkezés után válaszd ki az indulási és célállomást, valamint az utazási dátumot. Keress járatokat, válassz egy találatot, majd add meg a jegytípust és az utasszámot. IC-járatnál válaszd ki a kocsiosztályt is. A véglegesített foglalások a Saját foglalásaim menüpontban érhetők el. A Profilom menüpontban a saját adatok szerkeszthetők.

**Adminisztrátor:** adminisztrátori jogosultsággal a járatok, állomások és megállók kezelőfelületein lehet adatokat hozzáadni, módosítani vagy törölni. Normál regisztrációval nem jár adminisztrátori jogosultság.

## 6. Tesztelés

A 2026. december 6-i SS ág tesztelése során 21 kézi tesztesetet dokumentáltunk, és az együttes backendteszt-futtatás 14/14 sikeres tesztet eredményezett.

A tesztek többek között a bejelentkezést, kijelentkezést, profilkezelést, jelszócserét és az adminisztrátori jogosultságokat ellenőrzik. Kézi próbákkal ellenőriztük a foglalási folyamatot és az adminisztrátori adatkezelést is.

Az automatizált tesztek az IntelliJ-ben a `Backend/src/test/java` mappára jobb egérgombbal kattintva futtathatók. A végleges main ágon az együttes futtatást meg kell ismételni.

Részletes eredmények és tesztelési korlátok: [TESZTELES.md](TESZTELES.md).

## 7. A megvalósítás hatóköre

- A rendszer vasúti, közvetlen járatokat kezel; buszjáratok és átszállásos útvonalak keresése nem része a jelenlegi megvalósításnak.
- A menetrend statikus. A kiválasztott dátum a foglaláshoz tartozik, nem határozza meg a napi járatkínálatot.
- Konkrét ülőhelyek kiosztása és nyilvántartása az IC-járatokon történik. Az egy helyre vonatkozó aktív foglalási korlátozás az adott járat és dátum egészére vonatkozik, nem külön utazási szakaszokra.
- Az árak a program saját menetrendi adataiból és kedvezményszabályaiból számítódnak; a rendszer nem valós idejű szolgáltatói jegyértékesítési felület.

## 8. Csapatmunka és projektmenedzsment

A tervezett modulfelelősségek:

| Csapattag | Felelősségi terület |
| --- | --- |
| BK | Járatok és menetrendek |
| IH | Útvonaltervezés és keresés |
| HK | Jegyfoglalás és árkalkuláció |
| SS | Felhasználók és foglaláskezelés |

A fejlesztés GitHub-repositoryban, külön fejlesztési ágakkal és azok egyesítésével történt. A feladatok nyilvántartására a csapat a [Kérdőjel Trello-táblát](https://trello.com/b/YlR6jkyl) használja. Az egyéni hozzájárulásokat a Git commitelőzmények rögzítik.

Fejlesztés és tesztelés során helyi tesztfiókok használata javasolt. A tesztadatokkal módosult adatbázisfájlt és valódi személyes adatokat ne töltsük fel a közös repositoryba.
