/*
 * JaratTalalat.java
 *
 * Ez az osztály egy járatkeresési találat adatait tárolja.
 *
 * A találat lehet a teljes járat vagy annak egy szakasza,
 * amely két kiválasztott állomás között található.
 */

package com.example.backend.model;

public record JaratTalalat(

        int jaratId,

        int indulasId,
        int erkezesId,

        String indulas,
        String erkezes,

        String indulasIdo,
        String erkezesIdo,

        String vonatMegnevezes,

        int indulasSorrend,
        int erkezesSorrend,

        int teljesAr,
        int szakaszAr

) {}
