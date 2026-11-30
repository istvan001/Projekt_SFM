
package com.example.myapplication.controller;

import com.example.myapplication.service.ApiService;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.io.IOException;

public class SajatFoglalasokController {

    @FXML private TableView<FoglalasSor> foglalasokTable;
    @FXML private TableColumn<FoglalasSor, Integer> azonositoColumn;
    @FXML private TableColumn<FoglalasSor, String> jaratColumn;
    @FXML private TableColumn<FoglalasSor, String> datumColumn;
    @FXML private TableColumn<FoglalasSor, String> jegyTipusColumn;
    @FXML private TableColumn<FoglalasSor, Integer> utasokColumn;
    @FXML private TableColumn<FoglalasSor, String> osszegColumn;
    @FXML private TableColumn<FoglalasSor, String> allapotColumn;
    @FXML private TableColumn<FoglalasSor, Void> lemondasColumn;
    @FXML private Label uzenetLabel;

    private final ObservableList<FoglalasSor> foglalasok =
            FXCollections.observableArrayList();

    @FXML
    public void initialize() {

        azonositoColumn.setCellValueFactory(
                new PropertyValueFactory<>("azonosito"));

        jaratColumn.setCellValueFactory(
                new PropertyValueFactory<>("jarat"));

        datumColumn.setCellValueFactory(
                new PropertyValueFactory<>("datum"));

        jegyTipusColumn.setCellValueFactory(
                new PropertyValueFactory<>("jegyTipus"));

        utasokColumn.setCellValueFactory(
                new PropertyValueFactory<>("utasok"));

        osszegColumn.setCellValueFactory(
                new PropertyValueFactory<>("osszeg"));

        allapotColumn.setCellValueFactory(
                new PropertyValueFactory<>("allapot"));

        foglalasokTable.setItems(foglalasok);

        lemondasGombBeallitasa();

        foglalasokBetoltese();
    }

    // Foglalások lekérése a backendtől
    @FXML
    public void foglalasokBetoltese() {

        uzenetLabel.setText("Foglalások betöltése...");

        Thread thread = new Thread(() -> {
            try {
                JsonNode eredmeny = ApiService.sajatFoglalasok();

                ObservableList<FoglalasSor> ujFoglalasok =
                        FXCollections.observableArrayList();

                if (eredmeny.isArray()) {
                    for (JsonNode node : eredmeny) {

                        ujFoglalasok.add(new FoglalasSor(
                                node.path("id").asInt(),
                                "Járat #" + node.path("jaratId").asInt(),
                                node.path("utazasDatuma").asText(),
                                node.path("jegyTipus").asText(),
                                node.path("utasokSzama").asInt(),
                                node.path("vegosszeg").asText() + " Ft",
                                node.path("allapot").asText()
                        ));
                    }
                }

                Platform.runLater(() -> {
                    foglalasok.setAll(ujFoglalasok);

                    if (foglalasok.isEmpty()) {
                        uzenetLabel.setText(
                                "Jelenleg nincs foglalásod.");
                    } else {
                        uzenetLabel.setText(
                                "Foglalásaid száma: " + foglalasok.size());
                    }
                });

            } catch (Exception e) {
                e.printStackTrace();

                Platform.runLater(() ->
                        uzenetLabel.setText(
                                "Nem sikerült betölteni a foglalásokat."));
            }
        });

        thread.setDaemon(true);
        thread.start();
    }

    // Lemondás gombok megjelenítése
    private void lemondasGombBeallitasa() {

        lemondasColumn.setCellFactory(column ->
                new TableCell<>() {

                    private final Button gomb =
                            new Button("Lemondás");

                    {
                        gomb.setOnAction(event -> {
                            FoglalasSor foglalas =
                                    getTableView().getItems().get(getIndex());

                            foglalasLemondasa(foglalas);
                        });
                    }

                    @Override
                    protected void updateItem(Void item, boolean empty) {
                        super.updateItem(item, empty);

                        if (empty) {
                            setGraphic(null);
                        } else {
                            FoglalasSor foglalas =
                                    getTableView().getItems().get(getIndex());

                            if ("AKTIV".equals(foglalas.getAllapot())) {
                                setGraphic(gomb);
                            } else {
                                setGraphic(null);
                            }
                        }
                    }
                });
    }

    // Foglalás lemondása
    private void foglalasLemondasa(FoglalasSor foglalas) {

        Alert megerosites = new Alert(Alert.AlertType.CONFIRMATION);
        megerosites.setTitle("Foglalás lemondása");
        megerosites.setHeaderText("Biztosan lemondod ezt a foglalást?");
        megerosites.setContentText(
                "Foglalás azonosítója: " + foglalas.getAzonosito());

        megerosites.showAndWait().ifPresent(valasz -> {

            if (valasz == ButtonType.OK) {

                Thread thread = new Thread(() -> {
                    try {
                        ApiService.foglalasLemondasa(
                                foglalas.getAzonosito());

                        Platform.runLater(() -> {
                            uzenetLabel.setText(
                                    "A foglalás sikeresen lemondva.");

                            foglalasokBetoltese();
                        });

                    } catch (Exception e) {
                        e.printStackTrace();

                        Platform.runLater(() -> {
                            Alert hiba = new Alert(Alert.AlertType.ERROR);
                            hiba.setTitle("Hiba");
                            hiba.setHeaderText(
                                    "Nem sikerült lemondani a foglalást.");
                            hiba.setContentText(e.getMessage());
                            hiba.showAndWait();
                        });
                    }
                });

                thread.setDaemon(true);
                thread.start();
            }
        });
    }

    // Egy foglalás adatai a táblázathoz
    public static class FoglalasSor {

        private final int azonosito;
        private final String jarat;
        private final String datum;
        private final String jegyTipus;
        private final int utasok;
        private final String osszeg;
        private final String allapot;

        public FoglalasSor(int azonosito, String jarat,
                           String datum, String jegyTipus,
                           int utasok, String osszeg, String allapot) {
            this.azonosito = azonosito;
            this.jarat = jarat;
            this.datum = datum;
            this.jegyTipus = jegyTipus;
            this.utasok = utasok;
            this.osszeg = osszeg;
            this.allapot = allapot;
        }

        public int getAzonosito() {
            return azonosito;
        }

        public String getJarat() {
            return jarat;
        }

        public String getDatum() {
            return datum;
        }

        public String getJegyTipus() {
            return jegyTipus;
        }

        public int getUtasok() {
            return utasok;
        }

        public String getOsszeg() {
            return osszeg;
        }

        public String getAllapot() {
            return allapot;
        }
    }
}
