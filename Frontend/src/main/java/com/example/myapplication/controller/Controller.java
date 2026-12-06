/*
 * Controller.java
 *
 * A JegyGo felhasználói járatkereső felületének kezelése.
 *
 * Feladatai:
 * - Intelligens állomáskeresés.
 * - Ékezetfüggetlen szűrés.
 * - Elérhető célállomások betöltése.
 * - Járatok keresése.
 * - Lenyitható menetrendi táblázat.
 * - Köztes megállók megjelenítése.
 * - Szakaszárak és menetidők megjelenítése.
 * - Jegyfoglalás.
 * - Saját foglalások megnyitása.
 */

package com.example.myapplication.controller;

import com.example.myapplication.model.Allomas;
import com.example.myapplication.model.JaratTalalat;
import com.example.myapplication.model.Megallo;
import com.example.myapplication.service.ApiService;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class Controller {

    // Állomáskereső mezők
    @FXML private TextField indulasField;
    @FXML private TextField erkezesField;

    // Állomáskeresési találatok
    @FXML private ListView<Allomas> indulasLista;
    @FXML private ListView<Allomas> erkezesLista;

    // Utazási dátum és keresés
    @FXML private DatePicker datumPicker;
    @FXML private Button keresesButton;
    @FXML private CheckBox intercitySzuro;
    @FXML private CheckBox interregioSzuro;
    @FXML private CheckBox szemelyvonatSzuro;

    // Lenyitható járattáblázat
    @FXML private TreeTableView<JaratSor> jaratokTable;

    @FXML private TreeTableColumn<JaratSor, String> reszletekColumn;
    @FXML private TreeTableColumn<JaratSor, String> indulasColumn;
    @FXML private TreeTableColumn<JaratSor, String> erkezesColumn;
    @FXML private TreeTableColumn<JaratSor, String> indulasIdoColumn;
    @FXML private TreeTableColumn<JaratSor, String> erkezesIdoColumn;
    @FXML private TreeTableColumn<JaratSor, String> vonatColumn;
    @FXML private TreeTableColumn<JaratSor, String> menetidoColumn;
    @FXML private TreeTableColumn<JaratSor, String> arColumn;

    @FXML private TreeTableColumn<JaratSor, JaratSor> foglalasColumn;

    // Backendből érkező állomások
    private List<Allomas> indulasiAllomasok =
            new ArrayList<>();

    private List<Allomas> celallomasok =
            new ArrayList<>();

    private List<JaratTalalat> keresesiEredmenyek =
            new ArrayList<>();

    // Ténylegesen kiválasztott állomások
    private Allomas kivalasztottIndulas;
    private Allomas kivalasztottErkezes;

    // Backendkérés állapota
    private boolean foglalt = false;

    // Programból történő mezőmódosítás jelzése
    private boolean belsoModositas = false;

    // A táblázat rejtett gyökéreleme
    private final TreeItem<JaratSor> root =
            new TreeItem<>();

    /*
     * Egy táblázatsor adatai.
     *
     * A fő sor egy járatot tartalmaz.
     * A lenyitott sor egy állomást vagy
     * tájékoztató üzenetet tartalmaz.
     */
    public record JaratSor(

            JaratTalalat jarat,

            String allomasNev,
            String erkezesIdo,
            String indulasIdo

    ) {

        public boolean foSor() {

            return jarat != null;
        }
    }

    // A felület inicializálása
    @FXML
    public void initialize() {

        datumPicker.setValue(LocalDate.now());
        datumPicker.setEditable(false);

        // Múltbeli dátumok tiltása
        datumPicker.setDayCellFactory(picker ->
                new DateCell() {

                    @Override
                    public void updateItem(
                            LocalDate date,
                            boolean empty
                    ) {

                        super.updateItem(date, empty);

                        setDisable(
                                empty
                                        || date == null
                                        || date.isBefore(LocalDate.now())
                        );
                    }
                }
        );

        // Állomáskeresők beállítása
        allomasKeresokBeallitasa();

        // Táblázat beállítása
        tablazatBeallitasa();

        intercitySzuro.setOnAction(event -> jaratokSzurozese());
        interregioSzuro.setOnAction(event -> jaratokSzurozese());
        szemelyvonatSzuro.setOnAction(event -> jaratokSzurozese());

        // Dátumváltozás kezelése
        datumPicker.valueProperty().addListener(

                (obs, regi, uj) -> {

                    talalatokTorlese();

                    keresesGombFrissitese();
                }
        );

        // Állomások betöltése
        indulasiAllomasokBetoltese();
    }

    // ==========================================
    // ÁLLOMÁSKERESÉS
    // ==========================================

    private void allomasKeresokBeallitasa() {

        listaMegjelenites(indulasLista);
        listaMegjelenites(erkezesLista);

        listaElrejtese(indulasLista);
        listaElrejtese(erkezesLista);

        // Fókuszba kerüléskor rögtön ajánlja fel az elérhető állomásokat.
        indulasField.focusedProperty().addListener(
                (obs, regi, uj) -> {
                    if (uj && !foglalt) {
                        listaElrejtese(erkezesLista);
                        allomasokSzurese(
                                indulasiAllomasok,
                                indulasLista,
                                kivalasztottIndulas == null
                                        ? indulasField.getText()
                                        : ""
                        );
                    }
                }
        );

        erkezesField.focusedProperty().addListener(
                (obs, regi, uj) -> {
                    if (uj && !foglalt
                            && !erkezesField.isDisabled()) {
                        listaElrejtese(indulasLista);
                        allomasokSzurese(
                                celallomasok,
                                erkezesLista,
                                kivalasztottErkezes == null
                                        ? erkezesField.getText()
                                        : ""
                        );
                    }
                }
        );

        // Indulási állomás keresése
        indulasField.textProperty().addListener(

                (obs, regi, uj) -> {

                    if (belsoModositas) {
                        return;
                    }

                    kivalasztottIndulas = null;

                    celallomasokTorlese();

                    talalatokTorlese();

                    allomasokSzurese(
                            indulasiAllomasok,
                            indulasLista,
                            uj
                    );

                    keresesGombFrissitese();
                }
        );

        // Célállomás keresése
        erkezesField.textProperty().addListener(

                (obs, regi, uj) -> {

                    if (belsoModositas) {
                        return;
                    }

                    kivalasztottErkezes = null;

                    talalatokTorlese();

                    allomasokSzurese(
                            celallomasok,
                            erkezesLista,
                            uj
                    );

                    keresesGombFrissitese();
                }
        );

        // Kattintás az indulási mezőre
        indulasField.setOnMouseClicked(event -> {

            listaElrejtese(erkezesLista);

            allomasokSzurese(
                    indulasiAllomasok,
                    indulasLista,

                    kivalasztottIndulas == null
                            ? indulasField.getText()
                            : ""
            );
        });

        // Kattintás a célállomás mezőre
        erkezesField.setOnMouseClicked(event -> {

            listaElrejtese(indulasLista);

            allomasokSzurese(
                    celallomasok,
                    erkezesLista,

                    kivalasztottErkezes == null
                            ? erkezesField.getText()
                            : ""
            );
        });

        // Indulási állomás kiválasztása egérrel
        indulasLista.setOnMouseClicked(event -> {

            if (event.getClickCount() == 1) {

                Allomas allomas = indulasLista
                        .getSelectionModel()
                        .getSelectedItem();

                if (allomas != null) {

                    indulasKivalasztasa(allomas);
                }
            }
        });

        // Célállomás kiválasztása egérrel
        erkezesLista.setOnMouseClicked(event -> {

            if (event.getClickCount() == 1) {

                Allomas allomas = erkezesLista
                        .getSelectionModel()
                        .getSelectedItem();

                if (allomas != null) {

                    erkezesKivalasztasa(allomas);
                }
            }
        });

        // Billentyűzetes kiválasztás
        billentyuzetBeallitasa(
                indulasField,
                indulasLista,
                true
        );

        billentyuzetBeallitasa(
                erkezesField,
                erkezesLista,
                false
        );
    }

    // Állomások megjelenítése a találati listában
    private void listaMegjelenites(
            ListView<Allomas> lista
    ) {

        lista.setFixedCellSize(32);

        lista.setCellFactory(view ->
                new ListCell<Allomas>() {

                    @Override
                    protected void updateItem(
                            Allomas allomas,
                            boolean empty
                    ) {

                        super.updateItem(allomas, empty);

                        if (empty || allomas == null) {

                            setText(null);

                        } else {

                            String nev = allomas.getNev();

                            String telepules =
                                    allomas.getTelepules();

                            if (telepules != null
                                    && !nev.equalsIgnoreCase(
                                    telepules
                            )) {

                                setText(
                                        nev + " (" + telepules + ")"
                                );

                            } else {

                                setText(nev);
                            }
                        }
                    }
                }
        );
    }

    // Billentyűzetes navigáció
    private void billentyuzetBeallitasa(

            TextField field,
            ListView<Allomas> lista,
            boolean indulas

    ) {

        field.setOnKeyPressed(event -> {

            if (event.getCode() == KeyCode.DOWN) {

                if (!lista.isVisible()) {

                    allomasokSzurese(
                            indulas
                                    ? indulasiAllomasok
                                    : celallomasok,
                            lista,
                            ""
                    );
                }

                if (!lista.getItems().isEmpty()) {

                    lista.requestFocus();

                    lista.getSelectionModel()
                            .selectFirst();
                }

                event.consume();

            } else if (event.getCode() == KeyCode.ENTER) {

                if (lista.isVisible()
                        && !lista.getItems().isEmpty()) {

                    Allomas allomas =
                            lista.getSelectionModel()
                                    .getSelectedItem();

                    if (allomas == null) {

                        allomas = lista.getItems().getFirst();
                    }

                    if (indulas) {

                        indulasKivalasztasa(allomas);

                    } else {

                        erkezesKivalasztasa(allomas);
                    }
                }

                event.consume();

            } else if (event.getCode() == KeyCode.ESCAPE) {

                listaElrejtese(lista);

                event.consume();
            }
        });

        lista.setOnKeyPressed(event -> {

            if (event.getCode() == KeyCode.ENTER) {

                Allomas allomas =
                        lista.getSelectionModel()
                                .getSelectedItem();

                if (allomas != null) {

                    if (indulas) {

                        indulasKivalasztasa(allomas);

                    } else {

                        erkezesKivalasztasa(allomas);
                    }
                }

                event.consume();

            } else if (event.getCode() == KeyCode.ESCAPE) {

                listaElrejtese(lista);

                field.requestFocus();

                event.consume();
            }
        });
    }

    // Ékezetek eltávolítása a kereséshez
    private String normalizalas(String szoveg) {

        if (szoveg == null) {

            return "";
        }

        return Normalizer.normalize(
                        szoveg,
                        Normalizer.Form.NFD
                )
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }

    // A találatok fontossági sorrendjének meghatározása
    private int talalatPontszam(
            Allomas allomas,
            String keresett
    ) {

        String nev =
                normalizalas(allomas.getNev());

        String telepules =
                normalizalas(allomas.getTelepules());

        if (nev.equals(keresett)) {

            return 0;
        }

        if (nev.startsWith(keresett)) {

            return 1;
        }

        if (telepules.startsWith(keresett)) {

            return 2;
        }

        return 3;
    }

    // Állomások szűrése név és település alapján
    private void allomasokSzurese(

            List<Allomas> allomasok,
            ListView<Allomas> lista,
            String szoveg

    ) {

        String keresett =
                normalizalas(szoveg);

        List<Allomas> talalatok = allomasok.stream()

                .filter(allomas ->

                        normalizalas(allomas.getNev())
                                .contains(keresett)

                                || normalizalas(allomas.getTelepules())
                                .contains(keresett)
                )

                .sorted(
                        Comparator.comparingInt(
                                allomas -> talalatPontszam(
                                        allomas,
                                        keresett
                                )
                        )
                )

                .toList();

        lista.setItems(
                FXCollections.observableArrayList(talalatok)
        );

        lista.getSelectionModel().clearSelection();

        if (talalatok.isEmpty()) {

            listaElrejtese(lista);

            return;
        }

        // Maximum 8 látható találat.
        // A többi görgetéssel érhető el.
        lista.setPrefHeight(
                Math.min(talalatok.size(), 3) * 32 + 4
        );
        lista.setMinHeight(lista.getPrefHeight());
        lista.setMaxHeight(lista.getPrefHeight());
        lista.setVisible(true);
        lista.setManaged(true);
    }

    // Találati lista elrejtése
    private void listaElrejtese(
            ListView<Allomas> lista
    ) {

        lista.setVisible(false);
        lista.setManaged(false);

        lista.getSelectionModel().clearSelection();
    }

    // Indulási állomás kiválasztása
    private void indulasKivalasztasa(Allomas allomas) {

        if (foglalt) {
            return;
        }

        kivalasztottIndulas = allomas;

        belsoModositas = true;

        indulasField.setText(allomas.getNev());

        belsoModositas = false;

        listaElrejtese(indulasLista);

        talalatokTorlese();

        celallomasokBetoltese(allomas);
    }

    // Célállomás kiválasztása
    private void erkezesKivalasztasa(Allomas allomas) {

        if (foglalt) {
            return;
        }

        kivalasztottErkezes = allomas;

        belsoModositas = true;

        erkezesField.setText(allomas.getNev());

        belsoModositas = false;

        listaElrejtese(erkezesLista);

        talalatokTorlese();

        keresesGombFrissitese();

        keresesButton.requestFocus();
    }

    // Célállomások törlése indulás módosításakor
    private void celallomasokTorlese() {

        kivalasztottErkezes = null;

        celallomasok = new ArrayList<>();

        belsoModositas = true;

        erkezesField.clear();

        belsoModositas = false;

        erkezesLista.getItems().clear();

        listaElrejtese(erkezesLista);

        erkezesField.setDisable(true);
    }

    // ==========================================
    // ÁLLOMÁSOK BETÖLTÉSE
    // ==========================================

    private void indulasiAllomasokBetoltese() {

        foglaltAllapot(true);

        Thread szal = new Thread(() -> {

            try {

                List<Allomas> allomasok =
                        ApiService.indulasiAllomasok();

                Platform.runLater(() -> {

                    indulasiAllomasok = allomasok;

                    foglaltAllapot(false);
                });

            } catch (Exception e) {

                e.printStackTrace();

                Platform.runLater(() -> {

                    foglaltAllapot(false);

                    hiba(
                            "Nem sikerült betölteni "
                                    + "az indulási állomásokat!"
                    );
                });
            }
        });

        szal.setDaemon(true);
        szal.start();
    }

    // Elérhető célállomások lekérése
    private void celallomasokBetoltese(Allomas indulas) {

        celallomasokTorlese();

        foglaltAllapot(true);

        Thread szal = new Thread(() -> {

            try {

                List<Allomas> allomasok =
                        ApiService.celallomasok(
                                indulas.getId()
                        );

                Platform.runLater(() -> {

                    celallomasok = allomasok;

                    foglaltAllapot(false);

                    erkezesField.requestFocus();

                    allomasokSzurese(
                            celallomasok,
                            erkezesLista,
                            ""
                    );
                });

            } catch (Exception e) {

                e.printStackTrace();

                Platform.runLater(() -> {

                    foglaltAllapot(false);

                    hiba(
                            "Nem sikerült betölteni "
                                    + "a célállomásokat!"
                    );
                });
            }
        });

        szal.setDaemon(true);
        szal.start();
    }

    // ==========================================
    // TÁBLÁZAT BEÁLLÍTÁSA
    // ==========================================

    private void tablazatBeallitasa() {

        root.setExpanded(true);

        jaratokTable.setRoot(root);

        // A technikai gyökérelem elrejtése
        jaratokTable.setShowRoot(false);

        jaratokTable.setColumnResizePolicy(
                TreeTableView.CONSTRAINED_RESIZE_POLICY
        );

        // A lenyitható háromszög az első oszlopba kerül
        jaratokTable.setTreeColumn(reszletekColumn);

        reszletekColumn.setCellValueFactory(data ->
                new SimpleStringProperty("")
        );

        // Indulási állomás
        indulasColumn.setCellValueFactory(data -> {

            JaratSor sor = data.getValue().getValue();

            return new SimpleStringProperty(

                    sor.foSor()
                            ? sor.jarat().indulas()
                            : sor.allomasNev()
            );
        });

        // Érkezési állomás
        erkezesColumn.setCellValueFactory(data -> {

            JaratSor sor = data.getValue().getValue();

            return new SimpleStringProperty(

                    sor.foSor()
                            ? sor.jarat().erkezes()
                            : ""
            );
        });

        // Indulási idő
        indulasIdoColumn.setCellValueFactory(data -> {

            JaratSor sor = data.getValue().getValue();

            return new SimpleStringProperty(

                    sor.foSor()
                            ? sor.jarat().indulasIdo()
                            : sor.indulasIdo()
            );
        });

        // Érkezési idő
        erkezesIdoColumn.setCellValueFactory(data -> {

            JaratSor sor = data.getValue().getValue();

            return new SimpleStringProperty(

                    sor.foSor()
                            ? sor.jarat().erkezesIdo()
                            : sor.erkezesIdo()
            );
        });

        // Vonat neve és típusa
        vonatColumn.setCellValueFactory(data -> {
            JaratSor sor = data.getValue().getValue();
            return new SimpleStringProperty(
                    sor.foSor() ? sor.jarat().vonatMegnevezes() : ""
            );
        });

        // Menetidő
        menetidoColumn.setCellValueFactory(data -> {

            JaratSor sor = data.getValue().getValue();

            return new SimpleStringProperty(

                    sor.foSor()

                            ? menetidoSzamitasa(
                            sor.jarat().indulasIdo(),
                            sor.jarat().erkezesIdo()
                    )

                            : ""
            );
        });

        // Szakaszár
        arColumn.setCellValueFactory(data -> {

            JaratSor sor = data.getValue().getValue();

            return new SimpleStringProperty(

                    sor.foSor()
                            ? sor.jarat().szakaszAr() + " Ft"
                            : ""
            );
        });

        // Fő sorok és köztes állomások eltérő színezése
        jaratokTable.setRowFactory(table ->
                new TreeTableRow<JaratSor>() {

                    @Override
                    protected void updateItem(
                            JaratSor sor,
                            boolean empty
                    ) {

                        super.updateItem(sor, empty);

                        if (empty || sor == null) {

                            setStyle("");

                        } else if (!sor.foSor()) {

                            setStyle(
                                    "-fx-background-color: #eff6ff;"
                                            + "-fx-font-size: 12px;"
                            );

                        } else {

                            setStyle(
                                    "-fx-font-weight: bold;"
                            );
                        }
                    }
                }
        );

        foglalasOszlopBeallitasa();

        jaratokTable.setPlaceholder(
                new Label("Válaszd ki az utazás adatait!")
        );
    }

    // ==========================================
    // JÁRATKERESÉS
    // ==========================================

    @FXML
    private void jaratokKeresese() {

        if (foglalt) {
            return;
        }

        if (kivalasztottIndulas == null
                || kivalasztottErkezes == null) {

            hiba(
                    "Válaszd ki az indulási "
                            + "és célállomást!"
            );

            return;
        }

        LocalDate datum = datumPicker.getValue();

        if (datum == null
                || datum.isBefore(LocalDate.now())) {

            hiba("Válassz érvényes utazási dátumot!");

            return;
        }

        int indulasId =
                kivalasztottIndulas.getId();

        int erkezesId =
                kivalasztottErkezes.getId();

        listaElrejtese(indulasLista);
        listaElrejtese(erkezesLista);

        keresesiEredmenyek.clear();
        root.getChildren().clear();

        jaratokTable.setPlaceholder(
                new Label("Járatok keresése...")
        );

        foglaltAllapot(true);

        Thread szal = new Thread(() -> {

            try {

                List<JaratTalalat> talalatok =
                        ApiService.jaratKeresese(
                                indulasId,
                                erkezesId
                        );

                Platform.runLater(() -> {

                    keresesiEredmenyek = new ArrayList<>(talalatok);
                    jaratokSzurozese();

                    foglaltAllapot(false);
                });

            } catch (Exception e) {

                e.printStackTrace();

                Platform.runLater(() -> {

                    foglaltAllapot(false);

                    jaratokTable.setPlaceholder(
                            new Label("Sikertelen keresés.")
                    );

                    hiba(
                            "Nem sikerült lekérni a járatokat!"
                    );
                });
            }
        });

        szal.setDaemon(true);
        szal.start();
    }

    private void jaratokSzurozese() {
        root.getChildren().clear();

        for (JaratTalalat jarat : keresesiEredmenyek) {
            if (jaratTipusaKivalasztva(jarat.vonatMegnevezes())) {
                root.getChildren().add(jaratSorLetrehozasa(jarat));
            }
        }

        jaratokTable.setPlaceholder(new Label(
                keresesiEredmenyek.isEmpty()
                        ? "Nincs megfelelő járat."
                        : "A kiválasztott szűrőknek nincs megfelelő járata."
        ));
    }

    private boolean jaratTipusaKivalasztva(String vonatMegnevezes) {
        String nev = vonatMegnevezes == null
                ? ""
                : vonatMegnevezes.toLowerCase(Locale.ROOT);

        if (nev.contains("intercity")) {
            return intercitySzuro.isSelected();
        }
        if (nev.contains("interrégió") || nev.contains("interregio")) {
            return interregioSzuro.isSelected();
        }
        return szemelyvonatSzuro.isSelected();
    }

    // ==========================================
    // LENYITHATÓ JÁRATOK
    // ==========================================

    private TreeItem<JaratSor> jaratSorLetrehozasa(
            JaratTalalat jarat
    ) {

        TreeItem<JaratSor> foSor =
                new TreeItem<>(

                        new JaratSor(
                                jarat,
                                "",
                                "",
                                ""
                        )
                );

        // Ideiglenes gyermekelem.
        // Ettől jelenik meg a lenyitható háromszög.
        foSor.getChildren().add(

                new TreeItem<>(

                        new JaratSor(
                                null,
                                "Megállók betöltése...",
                                "",
                                ""
                        )
                )
        );

        // Jelzi, hogy megtörtént-e a megállók lekérése
        boolean[] betoltve = {false};

        boolean[] betoltesFolyamatban = {false};

        // A járat lenyitásának figyelése
        foSor.expandedProperty().addListener(

                (obs, regi, uj) -> {

                    if (uj
                            && !betoltve[0]
                            && !betoltesFolyamatban[0]) {

                        betoltesFolyamatban[0] = true;

                        megallokBetoltese(

                                foSor,
                                jarat,
                                betoltve,
                                betoltesFolyamatban
                        );
                    }
                }
        );

        foSor.setExpanded(false);

        return foSor;
    }

    // Köztes megállók lekérése a backendből
    private void megallokBetoltese(

            TreeItem<JaratSor> foSor,
            JaratTalalat jarat,
            boolean[] betoltve,
            boolean[] betoltesFolyamatban

    ) {

        foSor.getChildren().setAll(

                List.of(

                        new TreeItem<>(

                                new JaratSor(
                                        null,
                                        "Megállók betöltése...",
                                        "",
                                        ""
                                )
                        )
                )
        );

        Thread szal = new Thread(() -> {

            try {

                List<Megallo> megallok =
                        ApiService.jaratMegalloi(
                                jarat.jaratId()
                        );

                // Csak a kiválasztott szakasz
                // köztes állomásai jelenjenek meg.
                List<Megallo> szakaszMegallok =
                        megallok.stream()

                                .filter(megallo ->

                                        megallo.getSorrend()
                                                > jarat.indulasSorrend()

                                                && megallo.getSorrend()
                                                < jarat.erkezesSorrend()
                                )

                                .sorted(
                                        Comparator.comparingInt(
                                                Megallo::getSorrend
                                        )
                                )

                                .toList();

                Platform.runLater(() -> {

                    List<TreeItem<JaratSor>> sorok =
                            new ArrayList<>();

                    // Kiválasztott indulási állomás
                    sorok.add(

                            new TreeItem<>(

                                    new JaratSor(
                                            null,
                                            jarat.indulas(),
                                            "—",
                                            jarat.indulasIdo()
                                    )
                            )
                    );

                    // Köztes megállók
                    for (Megallo megallo : szakaszMegallok) {

                        sorok.add(

                                new TreeItem<>(

                                        new JaratSor(

                                                null,

                                                megallo.getAllomasNev(),

                                                megallo.getErkezesIdo(),

                                                megallo.getIndulasIdo()
                                        )
                                )
                        );
                    }

                    // Kiválasztott célállomás
                    sorok.add(

                            new TreeItem<>(

                                    new JaratSor(
                                            null,
                                            jarat.erkezes(),
                                            jarat.erkezesIdo(),
                                            "—"
                                    )
                            )
                    );

                    // Ha közvetlenül egymást követő
                    // állomásokról van szó
                    if (szakaszMegallok.isEmpty()) {

                        sorok.add(

                                new TreeItem<>(

                                        new JaratSor(
                                                null,
                                                "Nincs köztes megálló.",
                                                "",
                                                ""
                                        )
                                )
                        );
                    }

                    foSor.getChildren().setAll(sorok);

                    betoltve[0] = true;

                    betoltesFolyamatban[0] = false;
                });

            } catch (Exception e) {

                e.printStackTrace();

                Platform.runLater(() -> {

                    foSor.getChildren().setAll(

                            List.of(

                                    new TreeItem<>(

                                            new JaratSor(
                                                    null,
                                                    "Sikertelen betöltés.",
                                                    "",
                                                    ""
                                            )
                                    )
                            )
                    );

                    betoltesFolyamatban[0] = false;
                });
            }
        });

        szal.setDaemon(true);
        szal.start();
    }

    // ==========================================
    // MENETIDŐ SZÁMÍTÁSA
    // ==========================================

    private String menetidoSzamitasa(

            String indulasIdo,
            String erkezesIdo

    ) {

        try {

            LocalTime indulas =
                    LocalTime.parse(indulasIdo);

            LocalTime erkezes =
                    LocalTime.parse(erkezesIdo);

            long percek = Duration.between(
                    indulas,
                    erkezes
            ).toMinutes();

            // Éjfél után érkező járatok kezelése
            if (percek < 0) {

                percek += 24 * 60;
            }

            long ora = percek / 60;

            long perc = percek % 60;

            if (ora == 0) {

                return perc + " perc";
            }

            return ora + " óra " + perc + " perc";

        } catch (Exception e) {

            return "—";
        }
    }

    // ==========================================
    // FOGLALÁS GOMB
    // ==========================================

    private void foglalasOszlopBeallitasa() {

        foglalasColumn.setCellValueFactory(data ->

                new SimpleObjectProperty<>(
                        data.getValue().getValue()
                )
        );

        foglalasColumn.setCellFactory(oszlop ->

                new TreeTableCell<JaratSor, JaratSor>() {

                    private final Button foglalasButton =
                            new Button("Foglalás");

                    {

                        foglalasButton.setMaxWidth(
                                Double.MAX_VALUE
                        );

                        foglalasButton.setStyle(

                                "-fx-background-color: #2563eb;"
                                        + "-fx-text-fill: white;"
                                        + "-fx-font-weight: bold;"
                                        + "-fx-background-radius: 6;"
                        );

                        foglalasButton.setOnAction(event -> {

                            JaratSor sor = getItem();

                            if (sor != null && sor.foSor()) {

                                foglalasMegnyitasa(
                                        sor.jarat()
                                );
                            }
                        });
                    }

                    @Override
                    protected void updateItem(
                            JaratSor sor,
                            boolean empty
                    ) {

                        super.updateItem(sor, empty);

                        setText(null);

                        // Foglalás gomb csak a fő sorokban
                        if (empty
                                || sor == null
                                || !sor.foSor()) {

                            setGraphic(null);

                        } else {

                            setGraphic(foglalasButton);
                        }
                    }
                }
        );
    }

    // Foglalási ablak megnyitása
    private void foglalasMegnyitasa(JaratTalalat jarat) {

        LocalDate datum = datumPicker.getValue();

        if (datum == null
                || datum.isBefore(LocalDate.now())) {

            hiba("Válassz érvényes utazási dátumot!");

            return;
        }

        try {

            FXMLLoader loader = new FXMLLoader(

                    getClass().getResource(
                            "/com/example/myapplication/BookingView.fxml"
                    )
            );

            Parent root = loader.load();

            BookingController bookingController =
                    loader.getController();

            bookingController.adatokBeallitasa(
                    jarat,
                    datum
            );

            Stage stage = new Stage();

            stage.setTitle("JegyGo – Jegyfoglalás");

            stage.setScene(new Scene(root));

            stage.initOwner(
                    jaratokTable.getScene().getWindow()
            );

            stage.initModality(
                    Modality.WINDOW_MODAL
            );

            stage.setResizable(false);

            stage.showAndWait();

        } catch (IOException e) {

            e.printStackTrace();

            hiba(
                    "Nem sikerült megnyitni "
                            + "a foglalási ablakot!"
            );
        }
    }

    @FXML
    private void profilMegnyitasa(javafx.event.ActionEvent event) {
        ProfilAblak.megnyitas((Button) event.getSource());
    }

    @FXML
    private void kijelentkezes(javafx.event.ActionEvent event) {
        Kijelentkezes.inditasa((Button) event.getSource());
    }

    // ==========================================
    // SAJÁT FOGLALÁSOK
    // ==========================================

    @FXML
    private void sajatFoglalasokMegnyitasa() {

        try {

            FXMLLoader loader = new FXMLLoader(

                    getClass().getResource(
                            "/com/example/myapplication/"
                                    + "SajatFoglalasokView.fxml"
                    )
            );

            Parent root = loader.load();

            Stage stage = new Stage();

            stage.setTitle(
                    "JegyGo – Saját foglalásaim"
            );

            stage.setScene(new Scene(root));

            stage.initOwner(
                    jaratokTable.getScene().getWindow()
            );

            stage.initModality(
                    Modality.WINDOW_MODAL
            );

            stage.showAndWait();

        } catch (IOException e) {

            e.printStackTrace();

            hiba(
                    "Nem sikerült megnyitni "
                            + "a saját foglalásokat!"
            );
        }
    }

    // ==========================================
    // FELÜLET ÁLLAPOTÁNAK KEZELÉSE
    // ==========================================

    private void talalatokTorlese() {

        keresesiEredmenyek.clear();
        root.getChildren().clear();

        jaratokTable.setPlaceholder(

                new Label(
                        "Válaszd ki az utazás adatait!"
                )
        );
    }

    // Vezérlők tiltása backendkérés közben
    private void foglaltAllapot(boolean ertek) {

        foglalt = ertek;

        indulasField.setDisable(ertek);

        erkezesField.setDisable(

                ertek

                        || kivalasztottIndulas == null

                        || celallomasok.isEmpty()
        );

        indulasLista.setDisable(ertek);

        erkezesLista.setDisable(ertek);

        datumPicker.setDisable(ertek);

        jaratokTable.setDisable(ertek);

        intercitySzuro.setDisable(ertek);
        interregioSzuro.setDisable(ertek);
        szemelyvonatSzuro.setDisable(ertek);

        keresesGombFrissitese();
    }

    // Keresés gomb állapotának frissítése
    private void keresesGombFrissitese() {

        keresesButton.setDisable(

                foglalt

                        || kivalasztottIndulas == null

                        || kivalasztottErkezes == null

                        || datumPicker.getValue() == null

                        || datumPicker.getValue()
                        .isBefore(LocalDate.now())
        );
    }

    // Hibaüzenet megjelenítése
    private void hiba(String uzenet) {

        Alert alert = new Alert(
                Alert.AlertType.ERROR
        );

        alert.setTitle("Hiba");

        alert.setHeaderText(null);

        alert.setContentText(uzenet);

        alert.showAndWait();
    }
}
