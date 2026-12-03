
/*
 * Allomas.java
 *
 * Ez az osztály a backendtől érkező állomásadatok
 * frontendoldali tárolásáért felel.
 */

package com.example.myapplication.model;

public class Allomas {

    private final int id;
    private final String nev;
    private final String telepules;
    private final String varmegye;

    // Konstruktor
    public Allomas(int id, String nev,
                   String telepules, String varmegye) {

        this.id = id;
        this.nev = nev;
        this.telepules = telepules;
        this.varmegye = varmegye;
    }

    // Az állomás adatainak lekérése
    public int getId() {
        return id;
    }

    public String getNev() {
        return nev;
    }

    public String getTelepules() {
        return telepules;
    }

    public String getVarmegye() {
        return varmegye;
    }

    // Az állomás nevének megjelenítése a ComboBox-ban
    @Override
    public String toString() {
        return nev;
    }
}
