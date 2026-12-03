
/*
 * Jarat.java
 *
 * Ez az osztály egy vasúti járat adatainak
 * tárolásáért és továbbításáért felel.
 *
 * Tartalmazza a járat azonosítóját,
 * az indulási és érkezési állomás azonosítóját,
 * az állomások nevét, az időpontokat
 * és a jegyárat.
 */

package com.example.backend.model;

public class Jarat {

    // A járat egyedi azonosítója
    private final int id;

    // Az állomások adatbázisbeli azonosítói
    private final int indulasId;
    private final int erkezesId;

    // Az állomások nevei
    private final String indulas;
    private final String erkezes;

    // Indulási és érkezési időpont
    private final String indulasIdo;
    private final String erkezesIdo;

    // A jegy ára forintban
    private final int ar;

    // Konstruktor
    public Jarat(int id,
                 int indulasId,
                 int erkezesId,
                 String indulas,
                 String erkezes,
                 String indulasIdo,
                 String erkezesIdo,
                 int ar) {

        this.id = id;
        this.indulasId = indulasId;
        this.erkezesId = erkezesId;
        this.indulas = indulas;
        this.erkezes = erkezes;
        this.indulasIdo = indulasIdo;
        this.erkezesIdo = erkezesIdo;
        this.ar = ar;
    }

    // Getter metódusok

    public int getId() {
        return id;
    }

    public int getIndulasId() {
        return indulasId;
    }

    public int getErkezesId() {
        return erkezesId;
    }

    public String getIndulas() {
        return indulas;
    }

    public String getErkezes() {
        return erkezes;
    }

    public String getIndulasIdo() {
        return indulasIdo;
    }

    public String getErkezesIdo() {
        return erkezesIdo;
    }

    public int getAr() {
        return ar;
    }
}
