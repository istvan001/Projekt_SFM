package com.example.myapplication.controller;

import com.example.myapplication.service.ApiService;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.Modality;

/** A bejelentkezett felhasználó saját profiljának szerkesztése. */
final class ProfilAblak {
    private ProfilAblak() { }

    static void megnyitas(Button gomb) {
        javafx.scene.Parent felulet = gomb.getScene().getRoot();
        felulet.setDisable(true);
        Task<ApiService.ProfilAdatok> betoltes = new Task<>() {
            @Override protected ApiService.ProfilAdatok call() throws Exception {
                return ApiService.profilLekerdezese();
            }
        };
        betoltes.setOnSucceeded(event -> {
            felulet.setDisable(false);
            szerkesztes(gomb, betoltes.getValue());
        });
        betoltes.setOnFailed(event -> {
            felulet.setDisable(false);
            Alert alert = new Alert(Alert.AlertType.ERROR, hibaSzoveg(betoltes.getException()));
            alert.initOwner(gomb.getScene().getWindow());
            alert.showAndWait();
        });
        inditas(betoltes);
    }

    private static void szerkesztes(Button gomb, ApiService.ProfilAdatok profil) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.initOwner(gomb.getScene().getWindow());
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setTitle("JegyGo - Profilom");
        dialog.setHeaderText("Saját felhasználói adatok");
        ButtonType mentes = new ButtonType("Mentés", ButtonBar.ButtonData.OK_DONE);
        ButtonType megse = new ButtonType("Bezárás", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(mentes, megse);

        TextField nev = new TextField(profil.nev());
        var mentettProfil = new javafx.beans.property.SimpleObjectProperty<>(profil);
        TextField email = new TextField(profil.email());
        PasswordField aktualis = new PasswordField();
        PasswordField uj = new PasswordField();
        PasswordField ujIsmet = new PasswordField();
        uj.setPromptText("Nem kötelező");
        ujIsmet.setPromptText("Nem kötelező");
        Label info = new Label("Mentéshez add meg a jelenlegi jelszavadat.");
        info.setWrapText(true);
        info.setMaxWidth(420);
        GridPane grid = new GridPane();
        grid.setPadding(new Insets(12));
        grid.setHgap(12);
        grid.setVgap(10);
        grid.addRow(0, new Label("Név"), nev);
        grid.addRow(1, new Label("E-mail"), email);
        grid.addRow(2, new Label("Jelenlegi jelszó"), aktualis);
        grid.addRow(3, new Label("Új jelszó"), uj);
        grid.addRow(4, new Label("Új jelszó ismét"), ujIsmet);
        grid.add(info, 0, 5, 2, 1);
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().setPrefWidth(490);
        Button mentesGomb = (Button) dialog.getDialogPane().lookupButton(mentes);
        Button bezarasGomb = (Button) dialog.getDialogPane().lookupButton(megse);
        mentesGomb.addEventFilter(ActionEvent.ACTION, event -> {
            event.consume();
            info.setStyle("");
            String n = nev.getText().trim();
            String e = email.getText().trim();
            String a = aktualis.getText();
            String u = uj.getText();
            if (n.equals(mentettProfil.get().nev())
                    && e.equals(mentettProfil.get().email())
                    && u.isEmpty()
                    && ujIsmet.getText().isEmpty()) {
                info.setStyle("-fx-text-fill: #d97706;");
                info.setText("Nem történt módosítás!");
                return;
            }
            if (n.isBlank() || e.isBlank() || a.isBlank()) {
                info.setText("A név, az e-mail és a jelenlegi jelszó kötelező!");
                return;
            }
            if (!u.equals(ujIsmet.getText())) {
                info.setText("Az új jelszavak nem egyeznek!");
                return;
            }
            if (!u.isEmpty() && (u.isBlank() || u.length() < 8
                    || u.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)) {
                info.setText("Az új jelszó legalább 8 karakter és legfeljebb 72 UTF-8 bájt legyen!");
                return;
            }
            grid.setDisable(true);
            mentesGomb.setDisable(true);
            bezarasGomb.setDisable(true);
            info.setText("Mentés folyamatban...");
            dialog.setOnCloseRequest(close -> close.consume());
            Task<ApiService.ProfilAdatok> feladat = new Task<>() {
                @Override protected ApiService.ProfilAdatok call() throws Exception {
                    return ApiService.profilMentese(n, e, a, u);
                }
            };
            feladat.setOnSucceeded(done -> {
                mentettProfil.set(feladat.getValue());
                dialog.setOnCloseRequest(null);
                grid.setDisable(false);
                mentesGomb.setDisable(false);
                bezarasGomb.setDisable(false);

                aktualis.clear();
                uj.clear();
                ujIsmet.clear();

                info.setStyle("-fx-text-fill: #16a34a;");
                info.setText("A profil mentése sikerült!");
            });
            feladat.setOnFailed(failed -> {
                dialog.setOnCloseRequest(null);
                grid.setDisable(false);
                mentesGomb.setDisable(false);
                bezarasGomb.setDisable(false);
                aktualis.clear();
                info.setText(hibaSzoveg(feladat.getException()));
            });
            inditas(feladat);
        });
        dialog.showAndWait();
    }

    private static void inditas(Task<?> feladat) {
        Thread szal = new Thread(feladat, "profil-kezeles");
        szal.setDaemon(true);
        szal.start();
    }

    private static String hibaSzoveg(Throwable hiba) {
        String uzenet = hiba == null ? "" : String.valueOf(hiba.getMessage());
        if (uzenet.contains("HTTP 400")) return "Érvénytelen adatok. Ellenőrizd a mezőket!";
        if (uzenet.contains("HTTP 401")) return "A munkamenet érvénytelen. Jelentkezz be újra!";
        if (uzenet.contains("HTTP 403")) return "Hibás jelenlegi jelszó!";
        if (uzenet.contains("HTTP 409")) return "A név vagy e-mail foglalt, vagy az adatok megváltoztak.";
        return "A profilművelet nem sikerült. Ellenőrizd a backend kapcsolatát!";
    }
}
