
/*
 * MegalloController.java
 *
 * Ez az osztály a köztes megállók adminisztrációs
 * felületének működéséért felel.
 *
 * Feladatai:
 * - Járatok és állomások betöltése.
 * - A kiválasztott járat megállóinak megjelenítése.
 * - Megállók hozzáadása, módosítása és törlése.
 * - A megadott adatok ellenőrzése.
 * - Adminoldalak közötti navigáció.
 */

package com.example.myapplication.controller;

import com.example.myapplication.Application;
import com.example.myapplication.model.Allomas;
import com.example.myapplication.model.Jarat;
import com.example.myapplication.model.Megallo;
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
import javafx.util.StringConverter;

import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class MegalloController {

    @FXML
    private void profilMegnyitasa(ActionEvent event) {
        ProfilAblak.megnyitas((Button) event.getSource());
    }

    @FXML
    private void kijelentkezes(ActionEvent event) {
        Kijelentkezes.inditasa((Button) event.getSource());
    }

    @FXML
    private ComboBox<Jarat> jaratCombo;

    @FXML
    private ComboBox<Allomas> allomasCombo;

    @FXML
    private TextField sorrendField;

    @FXML
    private TextField erkezesIdoField;

    @FXML
    private TextField indulasIdoField;

    @FXML
    private TableView<Megallo> megallokTable;

    @FXML
    private TableColumn<Megallo, Integer> sorrendColumn;

    @FXML
    private TableColumn<Megallo, String> allomasColumn;

    @FXML
    private TableColumn<Megallo, String> erkezesIdoColumn;

    @FXML
    private TableColumn<Megallo, String> indulasIdoColumn;

    @FXML
    private Node szerkesztoPanel;

    @FXML
    private Button frissitesButton;

    @FXML
    private Button jaratokButton;

    @FXML
    private Button allomasokButton;

    // Az adatbázisban található összes állomás
    private List<Allomas> osszesAllomas = new ArrayList<>();

    private boolean foglalt = false;

    // A felület inicializálása
    @FXML
    public void initialize() {

        megallokTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        // Táblázat oszlopainak beállítása
        sorrendColumn.setCellValueFactory(adat ->
                new SimpleObjectProperty<>(
                        adat.getValue().getSorrend()
                )
        );

        allomasColumn.setCellValueFactory(adat ->
                new SimpleStringProperty(
                        adat.getValue().getAllomasNev()
                )
        );

        erkezesIdoColumn.setCellValueFactory(adat ->
                new SimpleStringProperty(
                        adat.getValue().getErkezesIdo()
                )
        );

        indulasIdoColumn.setCellValueFactory(adat ->
                new SimpleStringProperty(
                        adat.getValue().getIndulasIdo()
                )
        );

        // A járatok megjelenítése a legördülő listában
        jaratCombo.setConverter(new StringConverter<Jarat>() {

            @Override
            public String toString(Jarat jarat) {

                if (jarat == null) {
                    return "";
                }

                return jarat.getIndulas()
                        + " → "
                        + jarat.getErkezes()
                        + " | "
                        + jarat.getIndulasIdo()
                        + " - "
                        + jarat.getErkezesIdo()
                        + " (#" + jarat.getId() + ")";
            }

            @Override
            public Jarat fromString(String szoveg) {
                return null;
            }
        });

        // Az állomások nevének megjelenítése
        allomasCombo.setConverter(new StringConverter<Allomas>() {

            @Override
            public String toString(Allomas allomas) {
                return allomas == null ? "" : allomas.getNev();
            }

            @Override
            public Allomas fromString(String szoveg) {
                return null;
            }
        });

        // Járat kiválasztásakor a megállók betöltése
        jaratCombo.valueProperty().addListener(
                (obs, regi, uj) -> {

                    if (!foglalt) {
                        allomasokSzurese();
                        megallokBetoltese();
                    }
                }
        );

        // Megálló kiválasztásakor a mezők kitöltése
        megallokTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, regi, uj) -> {

                    if (uj != null) {

                        Allomas allomas = allomasCombo.getItems()
                                .stream()
                                .filter(a ->
                                        a.getId() == uj.getAllomasId()
                                )
                                .findFirst()
                                .orElse(null);

                        allomasCombo.setValue(allomas);

                        sorrendField.setText(
                                String.valueOf(uj.getSorrend())
                        );

                        erkezesIdoField.setText(
                                uj.getErkezesIdo()
                        );

                        indulasIdoField.setText(
                                uj.getIndulasIdo()
                        );
                    }
                });

        adatokBetoltese();
    }

    // Járatok és állomások betöltése a backendből
    private void adatokBetoltese() {

        foglaltAllapot(true);

        Thread thread = new Thread(() -> {

            try {

                List<Jarat> jaratok =
                        ApiService.osszesJarat();

                List<Allomas> allomasok =
                        ApiService.osszesAllomas();

                Platform.runLater(() -> {

                    osszesAllomas =
                            new ArrayList<>(allomasok);

                    jaratCombo.setItems(
                            FXCollections.observableArrayList(jaratok)
                    );

                    jaratCombo.setValue(null);

                    allomasokSzurese();

                    foglaltAllapot(false);
                });

            } catch (Exception e) {

                Platform.runLater(() -> {

                    foglaltAllapot(false);

                    hiba("Az adatok betöltése sikertelen!\n"
                            + e.getMessage());
                });
            }
        });

        thread.setDaemon(true);
        thread.start();
    }

    // Az indulási és célállomás kizárása a listából
    private void allomasokSzurese() {

        Jarat jarat = jaratCombo.getValue();

        List<Allomas> szurtAllomasok =
                osszesAllomas.stream()
                        .filter(allomas ->
                                jarat == null
                                        || (allomas.getId()
                                        != jarat.getIndulasId()
                                        && allomas.getId()
                                        != jarat.getErkezesId())
                        )
                        .toList();

        allomasCombo.setItems(
                FXCollections.observableArrayList(szurtAllomasok)
        );

        allomasCombo.setValue(null);
    }

    // A kiválasztott járat megállóinak betöltése
    @FXML
    private void megallokBetoltese() {

        Jarat jarat = jaratCombo.getValue();

        megallokTable.getItems().clear();
        mezokUritese();

        if (jarat == null) {
            foglaltAllapot(false);
            return;
        }

        foglaltAllapot(true);

        Thread thread = new Thread(() -> {

            try {

                List<Megallo> megallok =
                        ApiService.jaratMegalloi(jarat.getId());

                Platform.runLater(() -> {

                    megallokTable.setItems(
                            FXCollections.observableArrayList(megallok)
                    );

                    mezokUritese();
                    foglaltAllapot(false);
                });

            } catch (Exception e) {

                Platform.runLater(() -> {

                    foglaltAllapot(false);

                    hiba("A megállók betöltése sikertelen!\n"
                            + e.getMessage());
                });
            }
        });

        thread.setDaemon(true);
        thread.start();
    }

    // Új megálló hozzáadása
    @FXML
    private void megalloHozzaadasa() {
        megalloMentese(null);
    }

    // Meglévő megálló módosítása
    @FXML
    private void megalloModositasa() {

        Megallo megallo = megallokTable
                .getSelectionModel()
                .getSelectedItem();

        if (megallo == null) {
            hiba("Válassz ki egy módosítandó megállót!");
            return;
        }

        megalloMentese(megallo.getId());
    }

    // Megálló hozzáadása vagy módosítása
    private void megalloMentese(Integer megalloId) {

        Jarat jarat = jaratCombo.getValue();
        Allomas allomas = allomasCombo.getValue();

        if (jarat == null || allomas == null) {
            hiba("Válassz járatot és állomást!");
            return;
        }

        int sorrend;

        // A sorrend ellenőrzése
        try {

            sorrend = Integer.parseInt(
                    sorrendField.getText().trim()
            );

            if (sorrend <= 0) {
                hiba("A sorrendnek pozitívnak kell lennie!");
                return;
            }

        } catch (NumberFormatException e) {

            hiba("A sorrend csak egész szám lehet!");
            return;
        }

        String erkezesIdo =
                erkezesIdoField.getText().trim();

        String indulasIdo =
                indulasIdoField.getText().trim();

        // Az időpontok formátumának ellenőrzése
        if (!erkezesIdo.matches("[0-9]{2}:[0-9]{2}")
                || !indulasIdo.matches("[0-9]{2}:[0-9]{2}")) {

            hiba("Az időpont formátuma HH:mm legyen!");
            return;
        }

        try {

            LocalTime.parse(erkezesIdo);
            LocalTime.parse(indulasIdo);

        } catch (DateTimeParseException e) {

            hiba("Érvénytelen időpont!");
            return;
        }

        // Ellenőrizzük, hogy a sorrend foglalt-e
        boolean foglaltSorrend = megallokTable.getItems()
                .stream()
                .anyMatch(m ->
                        m.getSorrend() == sorrend
                                && (megalloId == null
                                || m.getId() != megalloId)
                );

        if (foglaltSorrend) {
            hiba("Ez a sorrend már foglalt!");
            return;
        }

        if (megalloId != null
                && !megerosites("Biztosan módosítod a megállót?")) {
            return;
        }

        muveletVegrehajtasa(() -> {

            if (megalloId == null) {

                ApiService.megalloHozzaadasa(
                        jarat.getId(),
                        allomas.getId(),
                        sorrend,
                        erkezesIdo,
                        indulasIdo
                );

            } else {

                ApiService.megalloModositasa(
                        jarat.getId(),
                        megalloId,
                        allomas.getId(),
                        sorrend,
                        erkezesIdo,
                        indulasIdo
                );
            }

        }, megalloId == null
                ? "A megálló sikeresen hozzáadva!"
                : "A megálló sikeresen módosítva!");
    }

    // Megálló törlése
    @FXML
    private void megalloTorlese() {

        Jarat jarat = jaratCombo.getValue();

        Megallo megallo = megallokTable
                .getSelectionModel()
                .getSelectedItem();

        if (jarat == null || megallo == null) {
            hiba("Válassz ki egy törlendő megállót!");
            return;
        }

        if (!megerosites(
                "Biztosan törlöd ezt a megállót?\n"
                        + megallo.getAllomasNev())) {
            return;
        }

        muveletVegrehajtasa(() ->

                        ApiService.megalloTorlese(
                                jarat.getId(),
                                megallo.getId()
                        ),

                "A megálló sikeresen törölve!"
        );
    }

    // A szerkesztőmezők ürítése
    @FXML
    private void mezokUritese() {

        megallokTable.getSelectionModel().clearSelection();

        allomasCombo.setValue(null);

        erkezesIdoField.clear();
        indulasIdoField.clear();

        // A következő szabad sorrend felajánlása
        int kovetkezoSorrend = megallokTable.getItems()
                .stream()
                .mapToInt(Megallo::getSorrend)
                .max()
                .orElse(0) + 1;

        sorrendField.setText(
                String.valueOf(kovetkezoSorrend)
        );
    }

    // Backendműveletek közös interfésze
    @FunctionalInterface
    private interface BackendMuvelet {
        void vegrehajtas() throws Exception;
    }

    // Backendművelet végrehajtása háttérszálon
    private void muveletVegrehajtasa(
            BackendMuvelet muvelet,
            String sikerUzenet) {

        foglaltAllapot(true);

        Thread thread = new Thread(() -> {

            try {

                muvelet.vegrehajtas();

                Platform.runLater(() -> {

                    uzenet(sikerUzenet);
                    megallokBetoltese();
                });

            } catch (Exception e) {

                Platform.runLater(() -> {

                    foglaltAllapot(false);

                    hiba("A művelet sikertelen!\n"
                            + e.getMessage());
                });
            }
        });

        thread.setDaemon(true);
        thread.start();
    }

    // A felület letiltása betöltés közben
    private void foglaltAllapot(boolean ertek) {

        foglalt = ertek;

        jaratCombo.setDisable(ertek);

        szerkesztoPanel.setDisable(
                ertek || jaratCombo.getValue() == null
        );

        megallokTable.setDisable(ertek);
        frissitesButton.setDisable(ertek);
        jaratokButton.setDisable(ertek);
        allomasokButton.setDisable(ertek);
    }

    // Átlépés a járatok adminfelületére
    @FXML
    private void jaratokKezelese(ActionEvent event) {
        oldalBetoltese(event, "AdminView.fxml");
    }

    // Átlépés az állomások adminfelületére
    @FXML
    private void allomasokKezelese(ActionEvent event) {
        oldalBetoltese(event, "AllomasView.fxml");
    }

    // Adminoldalak közös betöltése
    private void oldalBetoltese(
            ActionEvent event,
            String fajlNev) {

        try {

            FXMLLoader loader = new FXMLLoader(
                    Application.class.getResource(
                            "/com/example/myapplication/" + fajlNev
                    )
            );

            Stage stage = (Stage) ((Node) event.getSource())
                    .getScene()
                    .getWindow();

            stage.getScene().setRoot(loader.load());

        } catch (IOException e) {

            hiba("Az oldal betöltése sikertelen!");
            e.printStackTrace();
        }
    }

    // Megerősítő ablak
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

    // Sikeres művelet visszajelzése
    private void uzenet(String szoveg) {

        Alert alert = new Alert(Alert.AlertType.INFORMATION);

        alert.setTitle("Sikeres művelet");
        alert.setHeaderText(null);
        alert.setContentText(szoveg);
        alert.showAndWait();
    }
}
