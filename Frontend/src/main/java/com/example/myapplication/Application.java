/*
 * Application.java
 *
 * Ez az osztály a JegyGo JavaFX alkalmazás
 * elindításáért és a kezdőfelület betöltéséért felel.
 *
 * Feladatai:
 * - A bejelentkezési felület betöltése.
 * - Az alkalmazás ablakának létrehozása.
 * - Az ablak méretének és címének beállítása.
 */

package com.example.myapplication;

import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Application extends javafx.application.Application {

    @Override
    public void start(Stage stage) throws Exception {

        // A bejelentkezési felület betöltése
        FXMLLoader loader = new FXMLLoader(
                Application.class.getResource(
                        "/com/example/myapplication/LoginView.fxml"
                )
        );

        // Az alkalmazás kezdőfelületének létrehozása
        Scene scene = new Scene(loader.load(), 900, 600);

        // Az ablak címének beállítása
        stage.setTitle("JegyGo - Vonatjegy foglalás");

        // A jelenet hozzárendelése az ablakhoz
        stage.setScene(scene);

        // Az ablak minimális méretének beállítása
        stage.setMinWidth(700);
        stage.setMinHeight(500);

        // Az alkalmazás ablakának megjelenítése
        stage.show();
    }

    // Az alkalmazás belépési pontja
    public static void main(String[] args) {
        launch(args);
    }
}