/*
 * Booking.java
 *
 * Egy jegyfoglalás adatainak tárolása,
 * beleértve a kiválasztott utazási szakaszt.
 */

package com.example.backend.model;

import java.util.List;

public class Booking {

    private final int id;
    private final int felhasznaloId;
    private final int jaratId;
    private final String vonatMegnevezes;

    private final int indulasId;
    private final int erkezesId;

    private final String indulas;
    private final String erkezes;

    private final String indulasIdo;
    private final String erkezesIdo;

    private final String utazasDatuma;
    private final String jegyTipus;
    private final String kocsiOsztaly;
    private final List<UlesFoglalas> helyek;

    private final int utasokSzama;
    private final Integer alapAr;
    private final int vegosszeg;

    private final String allapot;

    public Booking(
            int id,
            int felhasznaloId,
            int jaratId,
            String vonatMegnevezes,
            int indulasId,
            int erkezesId,
            String indulas,
            String erkezes,
            String indulasIdo,
            String erkezesIdo,
            String utazasDatuma,
            String jegyTipus,
            String kocsiOsztaly,
            List<UlesFoglalas> helyek,
            int utasokSzama,
            Integer alapAr,
            int vegosszeg,
            String allapot
    ) {

        this.id = id;
        this.felhasznaloId = felhasznaloId;
        this.jaratId = jaratId;
        this.vonatMegnevezes = vonatMegnevezes;

        this.indulasId = indulasId;
        this.erkezesId = erkezesId;

        this.indulas = indulas;
        this.erkezes = erkezes;

        this.indulasIdo = indulasIdo;
        this.erkezesIdo = erkezesIdo;

        this.utazasDatuma = utazasDatuma;
        this.jegyTipus = jegyTipus;
        this.kocsiOsztaly = kocsiOsztaly;
        this.helyek = List.copyOf(helyek);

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

    public String getVonatMegnevezes() {
        return vonatMegnevezes;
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

    public String getKocsiOsztaly() {
        return kocsiOsztaly;
    }

    public List<UlesFoglalas> getHelyek() {
        return helyek;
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
