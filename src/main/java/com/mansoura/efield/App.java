package com.mansoura.efield;

import java.util.List;

import com.mansoura.efield.model.PointCharge;
import com.mansoura.efield.model.Vector;

import com.mansoura.efield.controller.SimulationController;
import com.mansoura.efield.model.FieldEngine;
import com.mansoura.efield.view.MainView;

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
        FieldEngine engine = new FieldEngine();
        MainView view = new MainView(800, 600);
        new SimulationController(engine, view);

        Scene scene = new Scene(view);
        stage.setTitle("Electric Field Simulator - MVP v1");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
    }

    public static void FieldEngineTest() {
        FieldEngine engine = new FieldEngine();
        engine.addCharge(new PointCharge(2.0, 2.0, 1e-6)); // +1 uC at (2m, 2m)
        engine.addCharge(new PointCharge(4.0, 2.0, -1e-6)); // -1 uC at (4m, 2m)

        Vector mid = new Vector(3.0, 2.0); // Midpoint (3m, 2m)
        Vector e = engine.calculateFieldAt(mid);
        double v = engine.calculatePotentialAt(mid);

        System.out.printf("Field at midpoint: (%.2f, %.2f) N/C | Magnitude: %.2f N/C%n", e.getX(), e.getY(),
                e.magnitude());
        System.out.printf("Potential at midpoint: %.2f V%n", v);

        List<Vector> path = engine.traceFieldLine(new Vector(2.05, 2.05), 0.05, 200, 10.0, 10.0);
        System.out.println("Traced points count: " + path.size() + " | End point: (" + path.get(path.size() - 1).getX()
                + ", " + path.get(path.size() - 1).getY() + ")");
    }

    public static void main(String[] args) {
        // Testing the FieldEngine with two point charges
        // FieldEngineTest();

        // Launch the JavaFX application
        launch(args);
    }
}