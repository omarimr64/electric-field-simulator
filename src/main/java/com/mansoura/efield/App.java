package com.mansoura.efield;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage stage) {
        Canvas canvas = new Canvas(800, 600);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        // خلفية داكنة وشحنة موجبة تجريبية في المنتصف
        gc.setFill(Color.web("#0f172a"));
        gc.fillRect(0, 0, 800, 600);

        gc.setFill(Color.web("#ef4444"));
        gc.fillOval(385, 285, 30, 30);

        Scene scene = new Scene(new StackPane(canvas), 800, 600);
        stage.setTitle("Electric Field Simulator");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}