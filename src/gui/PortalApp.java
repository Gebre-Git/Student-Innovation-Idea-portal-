package gui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class PortalApp extends Application {

    @Override
    public void start(Stage stage) {
        Label message = new Label("Welcome to Student Innovation Idea Portal!");
        StackPane root = new StackPane(message);
        Scene scene = new Scene(root, 600, 400);

        stage.setTitle("SIT Student Innovation Idea Portal");
        stage.setScene(scene);
        stage.show();
    }
}