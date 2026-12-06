package com.example.myapplication.controller;

import com.example.myapplication.service.ApiService;
import javafx.concurrent.Task;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.stage.Stage;

import java.io.IOException;

/** A felhasználói és az adminfelület közös kijelentkezési művelete. */
final class Kijelentkezes {

    private Kijelentkezes() { }

    static void inditasa(Button gomb) {
        Stage stage = (Stage) gomb.getScene().getWindow();
        Parent login;
        try {
            login = FXMLLoader.load(Kijelentkezes.class.getResource(
                    "/com/example/myapplication/LoginView.fxml"));
        } catch (IOException e) {
            hiba("Nem sikerült betölteni a bejelentkezési felületet.");
            return;
        }

        // A szerver válaszára a JavaFX felület blokkolása nélkül várunk.
        Parent aktualisFelul = stage.getScene().getRoot();
        aktualisFelul.setDisable(true);
        Task<Void> feladat = new Task<>() {
            @Override
            protected Void call() throws Exception {
                ApiService.logout();
                return null;
            }
        };
        feladat.setOnSucceeded(event -> {
            stage.setScene(new Scene(login, 900, 600));
            stage.setTitle("JegyGo - Bejelentkezés");
        });
        feladat.setOnFailed(event -> {
            aktualisFelul.setDisable(false);
            hiba("A kijelentkezés nem sikerült. Ellenőrizd a backend kapcsolatát, és próbáld újra!");
        });

        Thread szal = new Thread(feladat, "kijelentkezes");
        szal.setDaemon(true);
        szal.start();
    }

    private static void hiba(String szoveg) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setHeaderText(null);
        alert.setContentText(szoveg);
        alert.showAndWait();
    }
}
