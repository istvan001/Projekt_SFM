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

public class BookingController {

    @FXML private Label utvonalLabel;
    @FXML private Label datumLabel;
    @FXML private Label idoLabel;
    @FXML private Label alapArLabel;
    @FXML private Label vegosszegLabel;

    @FXML private ComboBox<String> jegyTipusCombo;
    @FXML private Spinner<Integer> utasokSzamaSpinner;
    @FXML private Button foglalasButton;

    private JaratTalalat kivalasztottJarat;
    private LocalDate utazasiDatum;

    // A foglalási ablak inicializálása
    @FXML
    public void initialize() {

        // Jegytípusok betöltése
        jegyTipusCombo.setItems(

                FXCollections.observableArrayList(
                        "Teljes árú",
                        "Kedvezményes (50% - teszt)"
                )
        );

        jegyTipusCombo.getSelectionModel().selectFirst();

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

        // Utasszám változásakor árfrissítés
        utasokSzamaSpinner.valueProperty().addListener(

                (obs, regi, uj) -> vegosszegFrissitese()
        );
    }

    // A kiválasztott utazási szakasz adatainak átadása
    public void adatokBeallitasa(
            JaratTalalat jarat,
            LocalDate datum
    ) {

        this.kivalasztottJarat = jarat;
        this.utazasiDatum = datum;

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

        // A kiválasztott szakasz alapára
        alapArLabel.setText(
                jarat.szakaszAr() + " Ft"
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

        long osszeg =
                (long) kivalasztottJarat.szakaszAr()
                        * utasokSzama;

        // Kedvezmény alkalmazása
        if ("Kedvezményes (50% - teszt)".equals(
                jegyTipusCombo.getValue()
        )) {

            osszeg = Math.round(osszeg * 0.5);
        }

        // Végösszeg megjelenítése
        vegosszegLabel.setText(osszeg + " Ft");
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

        } else if (kivalasztottTipus.equals(
                "Kedvezményes (50% - teszt)"
        )) {

            backendTipus = "KEDVEZMENYES";

        } else {

            hibaUzenet("Ismeretlen jegytípus!");
            return;
        }

        // Foglalási adatok
        int utasok =
                utasokSzamaSpinner.getValue();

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
                                utasok
                        );

                // Backend által visszaadott adatok
                int foglalasId =
                        valasz.path("id").asInt();

                int vegosszeg =
                        valasz.path("vegosszeg").asInt();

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

    // Vezérlők tiltása foglalás közben
    private void foglaltAllapot(boolean foglalt) {

        foglalasButton.setDisable(foglalt);
        jegyTipusCombo.setDisable(foglalt);
        utasokSzamaSpinner.setDisable(foglalt);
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