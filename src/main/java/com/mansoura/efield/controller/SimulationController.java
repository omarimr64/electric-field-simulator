package com.mansoura.efield.controller;

import com.mansoura.efield.model.FieldEngine;
import com.mansoura.efield.model.PointCharge;
import com.mansoura.efield.model.Vector;
import com.mansoura.efield.view.MainView;
import com.mansoura.efield.view.SimulationCanvas;

import java.util.ArrayList;
import java.util.List;

public class SimulationController {

  private final FieldEngine engine;
  private final MainView view;

  private static final double DEFAULT_CHARGE_MAGNITUDE = 1e-6; // 1 microCoulomb
  private static final int LINES_PER_CHARGE = 32;
  private static final double SEED_RADIUS_METERS = 0.16; // Matches 16px charge radius
  private static final double STEP_SIZE_METERS = 0.004;
  private static final int MAX_STEPS = 4000;

  public SimulationController(FieldEngine engine, MainView view) {
    this.engine = engine;
    this.view = view;
    initHandlers();
    refreshView();
  }

  private void initHandlers() {
    SimulationCanvas canvas = view.getCanvas();

    // Add charge where the user clicks
    canvas.setOnMouseClicked(event -> {
      double metersX = canvas.toMetersX(event.getX());
      double metersY = canvas.toMetersY(event.getY());
      double q = view.isPositiveSelected() ? DEFAULT_CHARGE_MAGNITUDE : -DEFAULT_CHARGE_MAGNITUDE;

      engine.addCharge(new PointCharge(metersX, metersY, q));
      refreshView();
    });

    // Clear all charges
    view.getClearBtn().setOnAction(event -> {
      engine.clear();
      refreshView();
    });
  }

  private void refreshView() {
    SimulationCanvas canvas = view.getCanvas();
    double widthMeters = canvas.toMetersX(canvas.getWidth());
    double heightMeters = canvas.toMetersY(canvas.getHeight());

    List<List<Vector>> allFieldLines = new ArrayList<>();

    for (PointCharge charge : engine.getCharges()) {
      if (Math.abs(charge.getCharge()) < 1e-12)
        continue;

      boolean isPositive = charge.getCharge() > 0;
      Vector center = charge.getPosition();

      for (int i = 0; i < LINES_PER_CHARGE; i++) {
        double angle = (2.0 * Math.PI * i) / LINES_PER_CHARGE;
        Vector seed = new Vector(
            center.getX() + SEED_RADIUS_METERS * Math.cos(angle),
            center.getY() + SEED_RADIUS_METERS * Math.sin(angle));

        List<Vector> path = engine.traceFieldLine(seed, STEP_SIZE_METERS, MAX_STEPS, widthMeters, heightMeters,
            isPositive);

        // Avoid duplicate lines: if traced backward from a negative charge, skip if it
        // started near a positive charge
        if (!isPositive && startsNearPositiveCharge(path.get(0))) {
          continue;
        }

        allFieldLines.add(path);
      }
    }

    canvas.render(engine.getCharges(), allFieldLines);
  }

  private boolean startsNearPositiveCharge(Vector point) {
    for (PointCharge q : engine.getCharges()) {
      if (q.getCharge() > 0 && point.subtract(q.getPosition()).magnitude() < SEED_RADIUS_METERS * 1.5) {
        return true;
      }
    }
    return false;
  }
}