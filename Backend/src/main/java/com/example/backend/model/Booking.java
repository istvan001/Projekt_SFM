/*
 * Booking.java
 *
 * Egy jegyfoglalás adatainak tárolása,
 * beleértve a kiválasztott utazási szakaszt.
 */

package com.example.backend.model;

public class Booking {

    private final int id;
    private final int felhasznaloId;
    private final int jaratId;

    private final int indulasId;
    private final int erkezesId;

    private final String indulas;
    private final String erkezes;

    private final String indulasIdo;
    private final String erkezesIdo;

    private final String utazasDatuma;
    private final String jegyTipus;

    private final int utasokSzama;
    private final Integer alapAr;
    private final int vegosszeg;

    private final String allapot;

    public Booking(
            int id,
            int felhasznaloId,
            int jaratId,
            int indulasId,
            int erkezesId,
            String indulas,
            String erkezes,
            String indulasIdo,
            String erkezesIdo,
            String utazasDatuma,
            String jegyTipus,
            int utasokSzama,
            Integer alapAr,
            int vegosszeg,
            String allapot
    ) {

        this.id = id;
        this.felhasznaloId = felhasznaloId;
        this.jaratId = jaratId;

        this.indulasId = indulasId;
        this.erkezesId = erkezesId;

        this.indulas = indulas;
        this.erkezes = erkezes;

        this.indulasIdo = indulasIdo;
        this.erkezesIdo = erkezesIdo;

        this.utazasDatuma = utazasDatuma;
        this.jegyTipus = jegyTipus;

        this.utasokSzama = utasokSzama;
        this.alapAr = alapAr;
        this.vegosszeg = vegosszeg;

        this.allapot = allapot;
    }

    public int getId() {
        return id;
    }

    public int getFelhasznaloId() {
        return felhasznaloId;
    }

    public int getJaratId() {
        return jaratId;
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

    public String getUtazasDatuma() {
        return utazasDatuma;
    }

    public String getJegyTipus() {
        return jegyTipus;
    }

    public int getUtasokSzama() {
        return utasokSzama;
    }

    public Integer getAlapAr() {
        return alapAr;
    }

    public int getVegosszeg() {
        return vegosszeg;
    }

    public String getAllapot() {
        return allapot;
    }
}