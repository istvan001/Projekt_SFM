package com.example.backend.service;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.example.backend.service.*;
import com.example.backend.model.*;
import java.util.*;
import java.time.LocalDate;
import org.springframework.web.server.ResponseStatusException;

// Minden teszt saját, mesterséges adatokkal feltöltött SQLite fájlt kap.
abstract class TesztAdatbazis {
    @org.junit.jupiter.api.io.TempDir java.nio.file.Path mappa;
    private org.mockito.MockedStatic<com.example.backend.database.Database> mockDb;
    private String url;
    @BeforeEach void adatbazis() throws Exception {
        url = "jdbc:sqlite:" + mappa.resolve("teszt.db");
        try (var c = kapcsolat(); var s = c.createStatement()) {
            s.execute("CREATE TABLE \"felhasznalok\" (  \"id\" INTEGER,  \"nev\" TEXT NOT NULL,  \"email\" TEXT NOT NULL UNIQUE,  \"letrehozva\" TEXT DEFAULT CURRENT_TIMESTAMP,  \"admin\" INTEGER,  \"jelszo\" TEXT,  PRIMARY KEY(\"id\" AUTOINCREMENT) )");
            s.execute("CREATE TABLE \"allomasok\" (  \"id\" INTEGER,  \"nev\" TEXT NOT NULL UNIQUE,  \"telepules\" TEXT NOT NULL,  \"varmegye\" TEXT,  PRIMARY KEY(\"id\" AUTOINCREMENT) )");
            s.execute("CREATE TABLE \"jaratok\" (  \"id\" INTEGER,  \"indulas_id\" INTEGER NOT NULL,  \"erkezes_id\" INTEGER NOT NULL,  \"indulas_ido\" TEXT NOT NULL,  \"erkezes_ido\" TEXT NOT NULL,  \"ar\" INTEGER NOT NULL, vonat_megnevezes TEXT NOT NULL DEFAULT 'Személyvonat',  PRIMARY KEY(\"id\" AUTOINCREMENT),  FOREIGN KEY(\"erkezes_id\") REFERENCES \"allomasok\"(\"id\") ON DELETE RESTRICT,  FOREIGN KEY(\"indulas_id\") REFERENCES \"allomasok\"(\"id\") ON DELETE RESTRICT,  CHECK(\"indulas_id\" <> \"erkezes_id\"),  CHECK(\"ar\" > 0) )");
            s.execute("CREATE TABLE jarat_megallok (      id INTEGER PRIMARY KEY AUTOINCREMENT,      jarat_id INTEGER NOT NULL,      allomas_id INTEGER NOT NULL,      sorrend INTEGER NOT NULL,      erkezes_ido TEXT NOT NULL,      indulas_ido TEXT NOT NULL,        FOREIGN KEY (jarat_id)          REFERENCES jaratok(id)          ON DELETE CASCADE,        FOREIGN KEY (allomas_id)          REFERENCES allomasok(id)          ON DELETE RESTRICT,        UNIQUE (jarat_id, sorrend),        CHECK (sorrend > 0)  )");
            s.execute("INSERT INTO allomasok(id,nev,telepules) VALUES(1,'A','A'),(2,'B','B'),(3,'C','C')");
            s.execute("INSERT INTO jaratok(id,indulas_id,erkezes_id,indulas_ido,erkezes_ido,ar) VALUES(1,1,3,'08:00','10:00',2000)");
            s.execute("INSERT INTO jarat_megallok(jarat_id,allomas_id,sorrend,erkezes_ido,indulas_ido) VALUES(1,2,1,'09:00','09:02')");
            s.execute("INSERT INTO felhasznalok(id,nev,email,jelszo,admin) VALUES(1,'Teszt','teszt@example.com','Teszt1234',0)");
        }
        mockDb = mockStatic(com.example.backend.database.Database.class);
        mockDb.when(com.example.backend.database.Database::connect).thenAnswer(i -> kapcsolat());
    }
    java.sql.Connection kapcsolat() throws java.sql.SQLException {
        var c = java.sql.DriverManager.getConnection(url);
        try (var s = c.createStatement()) { s.execute("PRAGMA foreign_keys=ON"); }
        return c;
    }
    @AfterEach void bezaras() { if (mockDb != null) mockDb.close(); }
}
