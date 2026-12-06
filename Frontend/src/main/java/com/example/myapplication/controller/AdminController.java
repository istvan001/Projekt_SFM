/*
 * AdminController.java
 *
 * Ez az osztály a JegyGo JavaFX alkalmazás
 * adminisztrátori járatkezelő felületének működéséért felel.
 *
 * Feladatai:
 * - Az állomások betöltése a backendből.
 * - Az indulási és célállomások kiválasztásának kezelése.
 * - A meglévő járatok megjelenítése.
 * - Új járatok hozzáadása.
 * - Meglévő járatok módosítása és törlése.
 * - A megadott adatok ellenőrzése.
 * - Navigáció az állomáskezelő felületre.
 */

package com.example.myapplication.controller;

import com.example.myapplication.model.Allomas;
import com.example.myapplication.Application;
import com.example.myapplication.model.Jarat;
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
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class AdminController {

    // Az indulási és célállomás legördülő listái
    @FXML private ComboBox<Allomas> indulasCombo;
    @FXML private ComboBox<Allomas> erkezesCombo;

    // A járat további adatainak megadására szolgáló mezők
    @FXML private TextField indulasIdoField;
    @FXML private TextField erkezesIdoField;
    @FXML private TextField arField;

    // A szerkesztőpanel és a vezérlőgombok
    @FXML private Node szerkesztoPanel;
    @FXML private Button frissitesButton;
    @FXML private Button allomasokButton;

    // A járatok megjelenítésére szolgáló táblázat
    @FXML private TableView<Jarat> jaratokTable;

    // A táblázat oszlopai
    @FXML private TableColumn<Jarat, Integer> idColumn;
    @FXML private TableColumn<Jarat, String> indulasColumn;
    @FXML private TableColumn<Jarat, String> erkezesColumn;
    @FXML private TableColumn<Jarat, String> indulasIdoColumn;
    @FXML private TableColumn<Jarat, String> erkezesIdoColumn;
    @FXML private TableColumn<Jarat, Integer> arColumn;
    @FXML private Button megallokButton;
    // A backendből betöltött összes állomás
    private List<Allomas> osszesAllomas = new ArrayList<>();

    // Az adminfelület inicializálása
    @FXML
    public void initialize() {

        // A táblázat oszlopainak automatikus méretezése
        jaratokTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS
        );

        // A táblázat oszlopainak összekapcsolása
        // a Jarat objektum adataival
        idColumn.setCellValueFactory(data ->
                new SimpleObjectProperty<>(
                        data.getValue().getId()));

        indulasColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getIndulas()));

        erkezesColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getErkezes()));

        indulasIdoColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getIndulasIdo()));

        erkezesIdoColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getErkezesIdo()));

        arColumn.setCellValueFactory(data ->
                new SimpleObjectProperty<>(
                        data.getValue().getAr()));

        // Az indulási állomás változásának figyelése
        indulasCombo.valueProperty()
                .addListener((obs, regi, uj) ->
                        celallomasokBetoltese());

        // A kijelölt járat adatainak betöltése
        // a szerkeszthető mezőkbe
        jaratokTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, regi, uj) -> {

                    if (uj != null) {

                        // Az állomások megkeresése azonosító alapján
                        Allomas indulas = allomasKeresese(
                                uj.getIndulasId());

                        Allomas erkezes = allomasKeresese(
                                uj.getErkezesId());

                        // A megfelelő állomások kiválasztása
                        indulasCombo.setValue(indulas);

                        celallomasokBetoltese();

                        if (erkezesCombo.getItems()
                                .contains(erkezes)) {

                            erkezesCombo.setValue(erkezes);

                        } else {

                            erkezesCombo.setValue(null);
                        }

                        // A járat további adatainak betöltése
                        indulasIdoField.setText(
                                uj.getIndulasIdo());

                        erkezesIdoField.setText(
                                uj.getErkezesIdo());

                        arField.setText(
                                String.valueOf(uj.getAr()));
                    }
                });

        // Az állomások és járatok betöltése
        jaratokBetoltese();
    }

    // Az állomások és járatok lekérése a backendből
    @FXML
    private void jaratokBetoltese() {

        foglaltAllapot(true);

        // A HTTP-kéréseket külön háttérszálon végezzük
        Thread szal = new Thread(() -> {

            try {

                List<Allomas> allomasok = ApiService.osszesAllomas();
                List<Jarat> jaratok = ApiService.osszesJarat();

                // A JavaFX felület frissítése
                Platform.runLater(() -> {

                    // A kijelölés és a mezők ürítése
                    mezokUritese();

                    // Az állomások eltárolása
                    osszesAllomas = new ArrayList<>(allomasok);

                    // Az indulási állomások feltöltése
                    indulasCombo.setItems(
                            FXCollections.observableArrayList(
                                    osszesAllomas));

                    // A célállomások feltöltése
                    celallomasokBetoltese();

                    // A járatok táblázatának feltöltése
                    jaratokTable.setItems(
                            FXCollections.observableArrayList(
                                    jaratok));

                    foglaltAllapot(false);
                });

            } catch (Exception e) {

                e.printStackTrace();

                Platform.runLater(() -> {

                    foglaltAllapot(false);

                    hiba("Nem sikerült betölteni az állomásokat "
                            + "vagy a járatokat a backendből.");
                });
            }
        });

        szal.setDaemon(true);
        szal.start();
    }

    // A választható célállomások betöltése
    private void celallomasokBetoltese() {

        // Az aktuálisan kiválasztott állomások lekérése
        Allomas indulas = indulasCombo.getValue();
        Allomas korabbiErkezes = erkezesCombo.getValue();

        // Az indulási állomás kizárása a célállomások közül
        List<Allomas> celallomasok = osszesAllomas.stream()

                .filter(allomas ->
                        indulas == null ||
                                allomas.getId() != indulas.getId())

                .toList();

        // A célállomások listájának frissítése
        erkezesCombo.setItems(
                FXCollections.observableArrayList(
                        celallomasok));

        // A korábbi célállomás megtartása,
        // amennyiben továbbra is kiválasztható
        if (korabbiErkezes != null &&
                celallomasok.contains(korabbiErkezes)) {

            erkezesCombo.setValue(korabbiErkezes);

        } else {

            erkezesCombo.getSelectionModel().clearSelection();
            erkezesCombo.setValue(null);
        }
    }


    // Állomás megkeresése azonosító alapján
    private Allomas allomasKeresese(int id) {

        return osszesAllomas.stream()

                .filter(allomas ->
                        allomas.getId() == id)

                .findFirst()

                .orElse(null);
    }


    // Új járat hozzáadása
    @FXML
    private void jaratHozzaadasa() {

        jaratMentese(null);
    }

    // Meglévő járat módosítása
    @FXML
    private void jaratModositasa() {

        // A kijelölt járat lekérése
        Jarat kivalasztott = jaratokTable
                .getSelectionModel().getSelectedItem();

        // A kijelölés ellenőrzése
        if (kivalasztott == null) {

            hiba("Először válassz ki egy járatot!");
            return;
        }

        jaratMentese(kivalasztott.getId());
    }


    // Közös metódus a járatok hozzáadásához
// és módosításához
    private void jaratMentese(Integer id) {

        // A kiválasztott állomások lekérése
        Allomas indulasAllomas = indulasCombo.getValue();
        Allomas erkezesAllomas = erkezesCombo.getValue();

        // Mindkét állomás kiválasztásának ellenőrzése
        if (indulasAllomas == null ||
                erkezesAllomas == null) {

            hiba("Válaszd ki az indulási és célállomást!");
            return;
        }

        // Az állomások azonosítóinak lekérése
        int indulasId = indulasAllomas.getId();
        int erkezesId = erkezesAllomas.getId();

        // Az indulási és célállomás nem lehet azonos
        if (indulasId == erkezesId) {

            hiba("Az indulási és célállomás nem lehet azonos!");
            return;
        }

        // A járat további adatainak kiolvasása
        String indulasIdo = indulasIdoField.getText().trim();
        String erkezesIdo = erkezesIdoField.getText().trim();
        String arSzoveg = arField.getText().trim();

        int ar;

        // Az időpontok formátumának ellenőrzése
        if (!indulasIdo.matches("[0-9]{2}:[0-9]{2}")
                || !erkezesIdo.matches("[0-9]{2}:[0-9]{2}")) {

            hiba("Az időpont formátuma HH:mm legyen!");
            return;
        }

        try {

            // Az időpontok érvényességének ellenőrzése
            LocalTime.parse(indulasIdo);
            LocalTime.parse(erkezesIdo);

            // A jegyár átalakítása egész számmá
            ar = Integer.parseInt(arSzoveg);

            // A jegyár ellenőrzése
            if (ar <= 0) {

                hiba("A jegyárnak pozitívnak kell lennie!");
                return;
            }

        } catch (DateTimeParseException e) {

            hiba("Érvénytelen indulási vagy érkezési időpont!");
            return;

        } catch (NumberFormatException e) {

            hiba("A jegyár csak egész szám lehet!");
            return;
        }

        // Módosítás esetén megerősítés kérése
        if (id != null && !megerosites(
                "Járat módosítása",
                "Biztosan módosítani szeretnéd a járatot?")) {

            return;
        }

        // A járat adatainak továbbítása a backendnek
        muveletVegrehajtasa(() -> {

            if (id == null) {

                // Új járat hozzáadása
                ApiService.jaratHozzaadasa(
                        indulasId,
                        erkezesId,
                        indulasIdo,
                        erkezesIdo,
                        ar
                );

            } else {

                // Meglévő járat módosítása
                ApiService.jaratModositasa(
                        id,
                        indulasId,
                        erkezesId,
                        indulasIdo,
                        erkezesIdo,
                        ar
                );
            }

        }, id == null
                ? "A járat sikeresen hozzáadva!"
                : "A járat sikeresen módosítva!");
    }


    // A kijelölt járat törlése
    @FXML
    private void jaratTorlese() {

        // A kijelölt járat lekérése
        Jarat kivalasztott = jaratokTable
                .getSelectionModel().getSelectedItem();

        if (kivalasztott == null) {

            hiba("Először válassz ki egy járatot!");
            return;
        }

        // Megerősítés kérése a törlés előtt
        if (!megerosites(
                "Járat törlése",
                "Biztosan törölni szeretnéd?\n"
                        + kivalasztott.getIndulas()
                        + " → "
                        + kivalasztott.getErkezes())) {

            return;
        }

        // A törlési kérés továbbítása a backendnek
        muveletVegrehajtasa(

                () -> ApiService.jaratTorlese(
                        kivalasztott.getId()),

                "A járat sikeresen törölve!"
        );
    }



    // A beviteli mezők és kijelölések ürítése
    private void mezokUritese() {

        jaratokTable.getSelectionModel().clearSelection();

        indulasCombo.getSelectionModel().clearSelection();
        indulasCombo.setValue(null);

        erkezesCombo.getSelectionModel().clearSelection();
        erkezesCombo.setValue(null);

        indulasIdoField.clear();
        erkezesIdoField.clear();
        arField.clear();
    }

    // A backendműveletek közös interfésze
    @FunctionalInterface
    private interface BackendMuvelet {

        void vegrehajtas() throws Exception;
    }

    // Backendműveletek végrehajtása háttérszálon
    private void muveletVegrehajtasa(
            BackendMuvelet muvelet,
            String sikerUzenet) {

        foglaltAllapot(true);

        Thread szal = new Thread(() -> {

            try {

                // A backendművelet végrehajtása
                muvelet.vegrehajtas();

                // A felület frissítése sikeres művelet után
                Platform.runLater(() -> {

                    mezokUritese();

                    uzenet(sikerUzenet);

                    jaratokBetoltese();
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
        jaratokTable.setDisable(foglalt);
        frissitesButton.setDisable(foglalt);
        allomasokButton.setDisable(foglalt);
    }

    @FXML
    private void profilMegnyitasa(javafx.event.ActionEvent event) {
        ProfilAblak.megnyitas((Button) event.getSource());
    }

    @FXML
    private void kijelentkezes(ActionEvent event) {
        Kijelentkezes.inditasa((Button) event.getSource());
    }

    // Átlépés az állomáskezelő felületre
    @FXML
    private void allomasokKezelese(ActionEvent event) {

        try {

            // Az állomáskezelő felület betöltése
            FXMLLoader loader = new FXMLLoader(
                    Application.class.getResource(
                            "AllomasView.fxml"));

            // A jelenlegi alkalmazásablak lekérése
            Stage stage = (Stage) ((Node) event.getSource())
                    .getScene().getWindow();

            // A jelenlegi felület lecserélése
            stage.getScene().setRoot(loader.load());

        } catch (IOException e) {

            e.printStackTrace();

            hiba("Nem sikerült betölteni "
                    + "az állomáskezelő felületet.");
        }
    }

    // Megerősítő ablak megjelenítése
    private boolean megerosites(
            String cim, String szoveg) {

        Alert alert = new Alert(
                Alert.AlertType.CONFIRMATION);

        alert.setTitle(cim);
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

    // Tájékoztató üzenet megjelenítése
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
                    Application.class.getResource("MegalloView.fxml")
            );

            Stage stage = (Stage) ((Node) event.getSource())
                    .getScene()
                    .getWindow();

            stage.getScene().setRoot(loader.load());

        } catch (IOException e) {

            e.printStackTrace();
        }
    }
}
