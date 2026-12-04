
package com.example.myapplication.controller;

import com.example.myapplication.service.ApiService;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

import java.io.IOException;

public class SajatFoglalasokController {

    @FXML private TableView<FoglalasSor> foglalasokTable;
    @FXML private TableColumn<FoglalasSor, Integer> azonositoColumn;
    @FXML private TableColumn<FoglalasSor, String> jaratColumn;
    @FXML private TableColumn<FoglalasSor, String> datumColumn;
    @FXML private TableColumn<FoglalasSor, String> jegyTipusColumn;
    @FXML private TableColumn<FoglalasSor, String> helyekColumn;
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

        helyekColumn.setCellValueFactory(
                new PropertyValueFactory<>("helyek"));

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
                                jaratSzovege(node),
                                node.path("utazasDatuma").asText(),
                                foglalasTipusaNev(node),
                                helyekSzovege(node.path("helyek")),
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

    private String jaratSzovege(JsonNode node) {
        String vonat = node.path("vonatMegnevezes").asText("Vonat");
        String indulas = node.path("indulas").asText("Ismeretlen állomás");
        String erkezes = node.path("erkezes").asText("Ismeretlen állomás");
        String indulasIdo = node.path("indulasIdo").asText("--:--");
        String erkezesIdo = node.path("erkezesIdo").asText("--:--");
        return vonat + " · " + indulas + " " + indulasIdo
                + " → " + erkezes + " " + erkezesIdo;
    }

    private String jegytipusNev(String kod) {
        return switch (kod) {
            case "TELJES_ARU" -> "Teljes árú";
            case "DIAK" -> "Diák";
            case "NYUGDIJAS" -> "Nyugdíjas";
            case "KEDVEZMÉNYES", "KEDVEZMENYES" -> "Kedvezményes";
            default -> kod;
        };
    }

    private String foglalasTipusaNev(JsonNode node) {
        String jegy = jegytipusNev(node.path("jegyTipus").asText());
        String osztaly = switch (node.path("kocsiOsztaly").asText("NEM_IC")) {
            case "MASODIK" -> "2. osztály";
            case "ELSO" -> "1. osztály";
            case "PREMIUM" -> "Prémium";
            default -> "";
        };
        return osztaly.isEmpty() ? jegy : jegy + " · " + osztaly;
    }

    private String helyekSzovege(JsonNode helyek) {
        if (helyek == null || !helyek.isArray() || helyek.isEmpty()) {
            return "—";
        }
        java.util.List<String> nevek = new java.util.ArrayList<>();
        for (JsonNode hely : helyek) {
            nevek.add(
                    hely.path("kocsiSzam").asInt()
                            + ". kocsi / "
                            + hely.path("ulesSzam").asInt()
                            + ". ülés"
            );
        }
        return String.join(", ", nevek);
    }

    // Lemondás gombok megjelenítése
    private void lemondasGombBeallitasa() {

        lemondasColumn.setCellFactory(column ->
                new TableCell<>() {

                    private final Button gomb = new Button();

                    {
                        gomb.setOnAction(event -> {
                            FoglalasSor foglalas =
                                    getTableView().getItems().get(getIndex());

                            if ("AKTIV".equals(foglalas.getAllapot())) {
                                foglalasLemondasa(foglalas);
                            } else if ("LEMONDVA".equals(foglalas.getAllapot())) {
                                lemondottFoglalasTorlese(foglalas);
                            }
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
                                gomb.setText("Lemondás");
                                setGraphic(gomb);
                            } else if ("LEMONDVA".equals(foglalas.getAllapot())) {
                                gomb.setText("Törlés");
                                setGraphic(gomb);
                            } else {
                                setGraphic(null);
                            }
                        }
                    }
                });
    }

    @FXML
    private void visszalepes() {
        if (foglalasokTable.getScene() != null
                && foglalasokTable.getScene().getWindow() instanceof Stage stage) {
            stage.close();
        }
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

    private void lemondottFoglalasTorlese(FoglalasSor foglalas) {
        Alert megerosites = new Alert(Alert.AlertType.CONFIRMATION);
        megerosites.setTitle("Lemondott jegy törlése");
        megerosites.setHeaderText("Törlöd ezt a lemondott foglalást?");
        megerosites.setContentText("Foglalás azonosítója: " + foglalas.getAzonosito());
        megerosites.showAndWait().ifPresent(valasz -> {
            if (valasz == ButtonType.OK) {
                Thread thread = new Thread(() -> {
                    try {
                        ApiService.lemondottFoglalasTorlese(foglalas.getAzonosito());
                        Platform.runLater(() -> {
                            uzenetLabel.setText("A lemondott foglalás törölve.");
                            foglalasokBetoltese();
                        });
                    } catch (Exception e) {
                        e.printStackTrace();
                        Platform.runLater(() -> {
                            Alert hiba = new Alert(Alert.AlertType.ERROR);
                            hiba.setTitle("Hiba");
                            hiba.setHeaderText("Nem sikerült törölni a foglalást.");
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
        private final String helyek;
        private final int utasok;
        private final String osszeg;
        private final String allapot;

        public FoglalasSor(int azonosito, String jarat,
                           String datum, String jegyTipus,
                           String helyek, int utasok,
                           String osszeg, String allapot) {
            this.azonosito = azonosito;
            this.jarat = jarat;
            this.datum = datum;
            this.jegyTipus = jegyTipus;
            this.helyek = helyek;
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

        public String getHelyek() {
            return helyek;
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
