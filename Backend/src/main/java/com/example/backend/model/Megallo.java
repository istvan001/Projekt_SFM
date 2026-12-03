/*
 * Megallo.java
 *
 * Ez az osztály egy járathoz tartozó köztes
 * megálló adatainak tárolásáért felel.
 *
 * Tartalmazza a járat és az állomás azonosítóját,
 * az állomás nevét, a megálló sorrendjét,
 * valamint az érkezési és indulási időpontokat.
 */

package com.example.backend.model;

public class Megallo {

    private final int id;
    private final int jaratId;
    private final int allomasId;
    private final String allomasNev;
    private final int sorrend;
    private final String erkezesIdo;
    private final String indulasIdo;

    // Konstruktor
    public Megallo(
            int id,
            int jaratId,
            int allomasId,
            String allomasNev,
            int sorrend,
            String erkezesIdo,
            String indulasIdo) {

        this.id = id;
        this.jaratId = jaratId;
        this.allomasId = allomasId;
        this.allomasNev = allomasNev;
        this.sorrend = sorrend;
        this.erkezesIdo = erkezesIdo;
        this.indulasIdo = indulasIdo;
    }

    // Getter metódusok

    public int getId() {
        return id;
    }

    public int getJaratId() {
        return jaratId;
    }

    public int getAllomasId() {
        return allomasId;
    }

    public String getAllomasNev() {
        return allomasNev;
    }

    public int getSorrend() {
        return sorrend;
    }

    public String getErkezesIdo() {
        return erkezesIdo;
    }

    public String getIndulasIdo() {
        return indulasIdo;
    }
}