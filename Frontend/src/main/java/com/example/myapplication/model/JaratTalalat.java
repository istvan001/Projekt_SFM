/*
 * JaratTalalat.java
 *
 * Ez az osztály a backendből érkező járatkeresési
 * találatok adatait tárolja.
 *
 * A találat lehet egy teljes járat vagy annak
 * két állomás közötti szakasza.
 */

package com.example.myapplication.model;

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
