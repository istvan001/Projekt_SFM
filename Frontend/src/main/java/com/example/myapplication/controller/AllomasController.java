
/*
 * AllomasController.java
 *
 * Ez az osztály az adminisztrátori állomáskezelő
 * felület működéséért felel.
 * Kezeli az állomások megjelenítését, hozzáadását,
 * módosítását, törlését és a felületek közötti
 * navigációt.
 */

package com.example.myapplication.controller;

import com.example.myapplication.model.Allomas;
import com.example.myapplication.Application;
import com.example.myapplication.service.ApiService;

import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.io.IOException;

public class AllomasController {

    @FXML
    private void profilMegnyitasa(ActionEvent event) {
        ProfilAblak.megnyitas((Button) event.getSource());
    }

    @FXML
    private void kijelentkezes(ActionEvent event) {
        Kijelentkezes.inditasa((Button) event.getSource());
    }

    // Beviteli mezők
    @FXML private TextField nevField;
    @FXML private TextField telepulesField;
    @FXML private TextField varmegyeField;

    // Az állomások táblázata
    @FXML private TableView<Allomas> allomasokTable;

    // A táblázat oszlopai
    @FXML private TableColumn<Allomas, Integer> idColumn;
    @FXML private TableColumn<Allomas, String> nevColumn;
    @FXML private TableColumn<Allomas, String> telepulesColumn;
    @FXML private TableColumn<Allomas, String> varmegyeColumn;

    // A szerkesztőpanel és a frissítés gombja
    @FXML private Node szerkesztoPanel;
    @FXML private Button frissitesButton;

    // A járatkezelő felületre navigáló gomb
    @FXML private Button jaratokButton;
    @FXML private Button megallokButton;

    // A felület inicializálása
    @FXML
    public void initialize() {

        allomasokTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS
        );

        // A táblázat oszlopainak beállítása
        idColumn.setCellValueFactory(data ->
                new SimpleObjectProperty<>(
                        data.getValue().getId()));

        nevColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getNev()));

        telepulesColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getTelepules()));

        varmegyeColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getVarmegye()));

        // A kijelölt állomás adatainak betöltése
        allomasokTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, regi, uj) -> {

                    if (uj != null) {

                        nevField.setText(uj.getNev());

                        telepulesField.setText(
                                uj.getTelepules());

                        varmegyeField.setText(
                                uj.getVarmegye() == null
                                        ? ""
                                        : uj.getVarmegye());
                    }
                });

        allomasokBetoltese();
    }

    // Az állomások betöltése a backendből
    @FXML
    private void allomasokBetoltese() {

        foglaltAllapot(true);

        Thread szal = new Thread(() -> {

            try {

                var allomasok = ApiService.osszesAllomas();

                Platform.runLater(() -> {

                    allomasokTable.setItems(
                            FXCollections.observableArrayList(allomasok));

                    mezokUritese();
                    foglaltAllapot(false);
                });

            } catch (Exception e) {

                e.printStackTrace();

                Platform.runLater(() -> {

                    foglaltAllapot(false);

                    hiba("Nem sikerült betölteni az állomásokat.");
                });
            }
        });

        szal.setDaemon(true);
        szal.start();
    }

    // Új állomás hozzáadása
    @FXML
    private void allomasHozzaadasa() {

        allomasMentese(null);
    }

    // A kijelölt állomás módosítása
    @FXML
    private void allomasModositasa() {

        Allomas kivalasztott = allomasokTable
                .getSelectionModel().getSelectedItem();

        if (kivalasztott == null) {

            hiba("Először válassz ki egy állomást!");
            return;
        }

        allomasMentese(kivalasztott.getId());
    }

    // Közös metódus a hozzáadáshoz és módosításhoz
    private void allomasMentese(Integer id) {

        String nev = nevField.getText().trim();
        String telepules = telepulesField.getText().trim();
        String varmegye = varmegyeField.getText().trim();

        // A kötelező mezők ellenőrzése
        if (nev.isBlank() || telepules.isBlank()) {

            hiba("Az állomás neve és a település "
                    + "megadása kötelező!");
            return;
        }

        // Módosítás esetén megerősítés kérése
        if (id != null && !megerosites(
                "Biztosan módosítani szeretnéd az állomást?")) {

            return;
        }

        // Az adatok továbbítása a backendnek
        muveletVegrehajtasa(() -> {

            if (id == null) {

                ApiService.allomasHozzaadasa(
                        nev, telepules, varmegye);

            } else {

                ApiService.allomasModositasa(
                        id, nev, telepules, varmegye);
            }

        }, id == null
                ? "Az állomás sikeresen hozzáadva!"
                : "Az állomás sikeresen módosítva!");
    }

    // A kijelölt állomás törlése
    @FXML
    private void allomasTorlese() {

        Allomas kivalasztott = allomasokTable
                .getSelectionModel().getSelectedItem();

        if (kivalasztott == null) {

            hiba("Először válassz ki egy állomást!");
            return;
        }

        if (!megerosites(
                "Biztosan törölni szeretnéd?\n"
                        + kivalasztott.getNev())) {

            return;
        }

        muveletVegrehajtasa(
                () -> ApiService.allomasTorlese(
                        kivalasztott.getId()),
                "Az állomás sikeresen törölve!"
        );
    }

    // A beviteli mezők kiürítése
    @FXML
    private void mezokUritese() {

        allomasokTable.getSelectionModel().clearSelection();

        nevField.clear();
        telepulesField.clear();
        varmegyeField.clear();
    }

    // A backendműveletek közös interfésze
    @FunctionalInterface
    private interface BackendMuvelet {

        void vegrehajtas() throws Exception;
    }

    // Backendműveletek végrehajtása háttérszálon
    private void muveletVegrehajtasa(
            BackendMuvelet muvelet, String sikerUzenet) {

        foglaltAllapot(true);

        Thread szal = new Thread(() -> {

            try {

                muvelet.vegrehajtas();

                Platform.runLater(() -> {

                    uzenet(sikerUzenet);
                    allomasokBetoltese();
                });

            } catch (Exception e) {

                e.printStackTrace();

                Platform.runLater(() -> {

                    foglaltAllapot(false);

                    hiba("A művelet nem sikerült!\n"
                            + e.getMessage());
                });
            }
        });

        szal.setDaemon(true);
        szal.start();
    }

    // A vezérlők letiltása folyamatban lévő művelet alatt
    private void foglaltAllapot(boolean foglalt) {

        szerkesztoPanel.setDisable(foglalt);
        allomasokTable.setDisable(foglalt);
        frissitesButton.setDisable(foglalt);
        jaratokButton.setDisable(foglalt);
    }

    // Visszatérés a járatkezelő felületre
    @FXML
    private void jaratokKezelese(ActionEvent event) {

        try {

            FXMLLoader loader = new FXMLLoader(
                    Application.class.getResource(
                            "AdminView.fxml"));

            Stage stage = (Stage) ((Node) event.getSource())
                    .getScene().getWindow();

            stage.getScene().setRoot(loader.load());

        } catch (IOException e) {

            e.printStackTrace();

            hiba("Nem sikerült betölteni "
                    + "a járatkezelő felületet.");
        }
    }

    // Megerősítő ablak megjelenítése
    private boolean megerosites(String szoveg) {

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);

        alert.setTitle("Megerősítés");
        alert.setHeaderText(null);
        alert.setContentText(szoveg);

        return alert.showAndWait()
                .filter(gomb -> gomb == ButtonType.OK)
                .isPresent();
    }

    // Hibaüzenet megjelenítése
    private void hiba(String szoveg) {

        Alert alert = new Alert(Alert.AlertType.ERROR);

        alert.setTitle("Hiba");
        alert.setHeaderText(null);
        alert.setContentText(szoveg);
        alert.showAndWait();
    }

    // Sikeres műveletről szóló üzenet
    private void uzenet(String szoveg) {

        Alert alert = new Alert(Alert.AlertType.INFORMATION);

        alert.setTitle("Tájékoztatás");
        alert.setHeaderText(null);
        alert.setContentText(szoveg);
        alert.showAndWait();
    }

    // Átlépés a köztes megállók adminfelületére
    @FXML
    private void megallokKezelese(ActionEvent event) {

        try {

            FXMLLoader loader = new FXMLLoader(
                    Application.class.getResource(
                            "/com/example/myapplication/MegalloView.fxml"
                    )
            );

            Stage stage = (Stage) ((Node) event.getSource())
                    .getScene()
                    .getWindow();

            stage.getScene().setRoot(loader.load());

        } catch (IOException | IllegalStateException e) {

            e.printStackTrace();

            hiba("Nem sikerült betölteni a megállókezelő felületet!");
        }
    }
}
