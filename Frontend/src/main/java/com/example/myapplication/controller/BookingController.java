/*
 * BookingController.java
 *
 * A jegyfoglalási ablak kezelése,
 * a szakaszár és a végösszeg megjelenítése,
 * valamint a foglalás elküldése a backendnek.
 */

package com.example.myapplication.controller;

import com.example.myapplication.model.JaratTalalat;
import com.example.myapplication.service.ApiService;

import com.fasterxml.jackson.databind.JsonNode;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

public class BookingController {

    @FXML private Label utvonalLabel;
    @FXML private Label datumLabel;
    @FXML private Label idoLabel;
    @FXML private Label alapArLabel;
    @FXML private Label vegosszegLabel;
    @FXML private Label osztalyLabel;
    @FXML private ComboBox<String> osztalyCombo;

    @FXML private ComboBox<String> jegyTipusCombo;
    @FXML private Spinner<Integer> utasokSzamaSpinner;
    @FXML private Button foglalasButton;

    private JaratTalalat kivalasztottJarat;
    private LocalDate utazasiDatum;
    private boolean intercity;
    private boolean foglalasFolyamatban;

    // A foglalási ablak inicializálása
    @FXML
    public void initialize() {

        // Jegytípusok betöltése
        jegyTipusCombo.setItems(

                FXCollections.observableArrayList(
                        "Teljes árú",
                        "Diák (50% kedvezmény)",
                        "Nyugdíjas (50% kedvezmény)"
                )
        );

        jegyTipusCombo.getSelectionModel().selectFirst();

        osztalyCombo.setItems(
                FXCollections.observableArrayList(
                        "2. osztály",
                        "1. osztály",
                        "Prémium"
                )
        );
        osztalyCombo.getSelectionModel().selectFirst();

        // Utasok számának beállítása
        utasokSzamaSpinner.setValueFactory(

                new SpinnerValueFactory
                        .IntegerSpinnerValueFactory(
                        1, 6, 1
                )
        );

        utasokSzamaSpinner.setEditable(false);

        // Jegytípus változásakor árfrissítés
        jegyTipusCombo.setOnAction(
                event -> vegosszegFrissitese()
        );

        osztalyCombo.setOnAction(event -> {
            vegosszegFrissitese();
        });

        // Utasszám változásakor árfrissítés
        utasokSzamaSpinner.valueProperty().addListener(

                (obs, regi, uj) -> {
                    vegosszegFrissitese();
                    foglalasGombFrissitese();
                }
        );
    }

    // A kiválasztott utazási szakasz adatainak átadása
    public void adatokBeallitasa(
            JaratTalalat jarat,
            LocalDate datum
    ) {

        this.kivalasztottJarat = jarat;
        this.utazasiDatum = datum;
        intercity = jarat.vonatMegnevezes() != null
                && jarat.vonatMegnevezes().toLowerCase(java.util.Locale.ROOT)
                .contains("intercity");
        osztalyLabel.setVisible(intercity);
        osztalyLabel.setManaged(intercity);
        osztalyCombo.setVisible(intercity);
        osztalyCombo.setManaged(intercity);

        // Kiválasztott útvonal
        utvonalLabel.setText(

                jarat.indulas()
                        + " → "
                        + jarat.erkezes()
        );

        // Utazás dátuma
        datumLabel.setText(datum.toString());

        // Indulási és érkezési idő
        idoLabel.setText(

                jarat.indulasIdo()
                        + " – "
                        + jarat.erkezesIdo()
        );

        vegosszegFrissitese();
    }

    // A fizetendő összeg kiszámítása
    private void vegosszegFrissitese() {

        if (kivalasztottJarat == null) {

            return;
        }

        int utasokSzama =
                utasokSzamaSpinner.getValue();

        long osztalyAr = Math.round(
                kivalasztottJarat.szakaszAr() * osztalySzorzot()
        );
        alapArLabel.setText(osztalyAr + " Ft / fő");

        long osszeg = osztalyAr * utasokSzama;

        // A diák- és nyugdíjasjegy 50%-os kedvezménnyel számol.
        if (!"Teljes árú".equals(jegyTipusCombo.getValue())) {

            osszeg = Math.round(osszeg * 0.5);
        }

        // Végösszeg megjelenítése
        vegosszegLabel.setText(osszeg + " Ft");
    }

    private double osztalySzorzot() {
        if (!intercity) {
            return 1.0;
        }
        String osztaly = osztalyCombo.getValue();
        if (osztaly != null && osztaly.startsWith("1.")) {
            return 1.5;
        }
        if (osztaly != null && osztaly.startsWith("Prémium")) {
            return 2.0;
        }
        return 1.0;
    }

    private String osztalyKod() {
        if (!intercity) {
            return "NEM_IC";
        }
        String osztaly = osztalyCombo.getValue();
        if (osztaly != null && osztaly.startsWith("1.")) {
            return "ELSO";
        }
        if (osztaly != null && osztaly.startsWith("Prémium")) {
            return "PREMIUM";
        }
        return "MASODIK";
    }

    // Foglalás véglegesítése
    @FXML
    private void foglalasVeglegesitese() {

        if (kivalasztottJarat == null
                || utazasiDatum == null) {

            hibaUzenet(
                    "Nincs kiválasztott járat "
                            + "vagy utazási dátum!"
            );

            return;
        }

        String kivalasztottTipus =
                jegyTipusCombo.getValue();

        if (kivalasztottTipus == null) {

            hibaUzenet("Válassz jegytípust!");
            return;
        }

        // Jegytípus átalakítása backendformátumra
        String backendTipus;

        if (kivalasztottTipus.equals("Teljes árú")) {

            backendTipus = "TELJES_ARU";

        } else if (kivalasztottTipus.startsWith("Diák")) {

            backendTipus = "DIAK";

        } else if (kivalasztottTipus.startsWith("Nyugdíjas")) {

            backendTipus = "NYUGDIJAS";

        } else {

            hibaUzenet("Ismeretlen jegytípus!");
            return;
        }

        // Foglalási adatok
        int utasok =
                utasokSzamaSpinner.getValue();

        String backendOsztaly = osztalyKod();

        int jaratId =
                kivalasztottJarat.jaratId();

        int indulasId =
                kivalasztottJarat.indulasId();

        int erkezesId =
                kivalasztottJarat.erkezesId();

        int indulasSorrend =
                kivalasztottJarat.indulasSorrend();

        int erkezesSorrend =
                kivalasztottJarat.erkezesSorrend();

        String datum =
                utazasiDatum.toString();

        // Dupla kattintás megakadályozása
        foglaltAllapot(true);

        // Foglalás elküldése háttérszálon
        Thread szal = new Thread(() -> {

            try {

                JsonNode valasz =
                        ApiService.foglalasLetrehozasa(

                                jaratId,

                                indulasId,
                                erkezesId,

                                indulasSorrend,
                                erkezesSorrend,

                                datum,
                                backendTipus,
                                backendOsztaly,
                                utasok
                        );

                // Backend által visszaadott adatok
                int foglalasId =
                        valasz.path("id").asInt();

                int vegosszeg =
                        valasz.path("vegosszeg").asInt();
                String kiosztottHelyek = helyekSzovege(
                        valasz.path("helyek")
                );

                Platform.runLater(() -> {

                    Alert alert = new Alert(
                            Alert.AlertType.INFORMATION
                    );

                    alert.setTitle("Sikeres foglalás!");

                    alert.setHeaderText(
                            "A jegyfoglalás sikeresen létrejött!"
                    );

                    alert.setContentText(

                            "Foglalás azonosítója: "
                                    + foglalasId

                                    + "\nÚtvonal: "
                                    + kivalasztottJarat.indulas()
                                    + " → "
                                    + kivalasztottJarat.erkezes()

                                    + "\nFizetendő összeg: "
                                    + vegosszeg
                                    + " Ft"

                                    + (intercity
                                    ? "\nOsztály: " + osztalyCombo.getValue()
                                    + "\nKocsi és ülés: " + kiosztottHelyek
                                    : "")
                    );

                    alert.showAndWait();

                    // Sikeres foglalás után ablak bezárása
                    Stage stage = (Stage) utvonalLabel
                            .getScene()
                            .getWindow();

                    stage.close();
                });

            } catch (IOException | InterruptedException e) {

                if (e instanceof InterruptedException) {

                    Thread.currentThread().interrupt();
                }

                e.printStackTrace();

                Platform.runLater(() -> {

                    foglaltAllapot(false);

                    hibaUzenet(

                            "Nem sikerült elmenteni "
                                    + "a foglalást: "
                                    + e.getMessage()
                    );
                });
            }
        });

        szal.setDaemon(true);
        szal.start();
    }

    private String helyekSzovege(JsonNode helyek) {
        if (helyek == null || !helyek.isArray() || helyek.isEmpty()) {
            return "—";
        }
        List<String> nevek = new java.util.ArrayList<>();
        for (JsonNode hely : helyek) {
            nevek.add(
                    hely.path("kocsiSzam").asInt()
                            + ". kocsi, "
                            + hely.path("ulesSzam").asInt()
                            + ". ülés"
            );
        }
        return String.join("; ", nevek);
    }

    // Vezérlők tiltása foglalás közben
    private void foglaltAllapot(boolean foglalt) {

        foglalasFolyamatban = foglalt;
        foglalasGombFrissitese();
        jegyTipusCombo.setDisable(foglalt);
        utasokSzamaSpinner.setDisable(foglalt);
        osztalyCombo.setDisable(foglalt);
    }

    private void foglalasGombFrissitese() {
        foglalasButton.setDisable(foglalasFolyamatban);
    }

    // Hibaüzenet megjelenítése
    private void hibaUzenet(String uzenet) {

        Alert alert = new Alert(
                Alert.AlertType.ERROR
        );

        alert.setTitle("Foglalási hiba");
        alert.setHeaderText(null);
        alert.setContentText(uzenet);

        alert.showAndWait();
    }

    // Foglalási ablak bezárása
    @FXML
    private void bezaras() {

        if (foglalasButton.isDisabled()) {

            return;
        }

        Stage stage = (Stage) utvonalLabel
                .getScene()
                .getWindow();

        stage.close();
    }
}
