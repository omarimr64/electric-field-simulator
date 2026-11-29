package com.mansoura.efield.controller;

import com.mansoura.efield.model.FieldEngine;
import com.mansoura.efield.model.FieldSample;
import com.mansoura.efield.model.PointCharge;
import com.mansoura.efield.model.Vector;
import com.mansoura.efield.view.MainView;
import com.mansoura.efield.view.SimulationCanvas;
import javafx.scene.Cursor;
import javafx.scene.input.MouseButton;

import java.util.ArrayList;
import java.util.List;

public class SimulationController {

  private final FieldEngine engine;
  private final MainView view;

  private static final double DEFAULT_CHARGE_MAGNITUDE = 1e-6; // 1 microCoulomb
  private static final int LINES_PER_CHARGE = 32;
  private static final double STEP_SIZE_METERS = 0.004;
  private static final int MAX_STEPS = 4000;
  private static final int MAX_CHARGE_UNITS = 10;
  private static final double CHARGE_STEP_COULOMBS = DEFAULT_CHARGE_MAGNITUDE;
  private PointCharge draggedCharge;
  private boolean chargeWasDragged;
  private List<List<Vector>> currentFieldLines = List.of();
  private List<FieldSample> currentFieldSamples = List.of();

  public SimulationController(FieldEngine engine, MainView view) {
    this.engine = engine;
    this.view = view;
    initHandlers();
    refreshView();
  }

  private void initHandlers() {
    SimulationCanvas canvas = view.getCanvas();
    canvas.setCursor(Cursor.DEFAULT);

    // Add charge where the user clicks
    canvas.setOnMouseClicked(event -> {
      if (event.getButton() == MouseButton.SECONDARY) {
        PointCharge charge = findChargeAt(event.getX(), event.getY(), canvas);
        if (charge != null) {
          engine.removeCharge(charge);
          updateProbeReading(event.getX(), event.getY());
          refreshView();
          updateCanvasCursor(event.getX(), event.getY(), canvas);
        }
        return;
      }

      if (chargeWasDragged) {
        chargeWasDragged = false;
        return;
      }
      double metersX = canvas.toMetersX(event.getX());
      double metersY = canvas.toMetersY(event.getY());
      double q = view.isPositiveSelected() ? DEFAULT_CHARGE_MAGNITUDE : -DEFAULT_CHARGE_MAGNITUDE;

      engine.addCharge(new PointCharge(metersX, metersY, q));
      updateProbeReading(event.getX(), event.getY());
      refreshView();
      updateCanvasCursor(event.getX(), event.getY(), canvas);
    });

    canvas.setOnMouseMoved(event -> {
      updateProbeReading(event.getX(), event.getY());
      updateCanvasCursor(event.getX(), event.getY(), canvas);
      renderCurrentView();
    });

    canvas.setOnMouseEntered(event -> updateCanvasCursor(event.getX(), event.getY(), canvas));

    canvas.setOnMouseExited(event -> {
      canvas.clearProbeReading();
      canvas.setCursor(draggedCharge == null ? Cursor.DEFAULT : Cursor.CLOSED_HAND);
      renderCurrentView();
    });

    canvas.setOnMousePressed(event -> {
      draggedCharge = findChargeAt(event.getX(), event.getY(), canvas);
      chargeWasDragged = draggedCharge != null;
    });

    canvas.setOnMouseDragged(event -> {
      if (draggedCharge == null) {
        return;
      }
      draggedCharge.setPosition(canvas.toMetersX(event.getX()), canvas.toMetersY(event.getY()));
      chargeWasDragged = true;
      canvas.setCursor(Cursor.CLOSED_HAND);
      updateProbeReading(event.getX(), event.getY());
      refreshView();
    });

    canvas.setOnMouseReleased(event -> {
      draggedCharge = null;
      updateCanvasCursor(event.getX(), event.getY(), canvas);
    });

    canvas.setOnScroll(event -> {
      PointCharge charge = findChargeAt(event.getX(), event.getY(), canvas);
      if (charge == null || event.getDeltaY() == 0) {
        return;
      }

      int currentUnits = (int) Math.round(charge.getCharge() / CHARGE_STEP_COULOMBS);
      int direction = event.getDeltaY() > 0 ? 1 : -1;
      int nextUnits = Math.max(-MAX_CHARGE_UNITS, Math.min(MAX_CHARGE_UNITS, currentUnits + direction));
      if (nextUnits == 0) {
        nextUnits = currentUnits >= 0 ? -1 : 1;
      }
      if (nextUnits != currentUnits) {
        charge.setCharge(nextUnits * CHARGE_STEP_COULOMBS);
        updateProbeReading(event.getX(), event.getY());
        refreshView();
      }
      updateCanvasCursor(event.getX(), event.getY(), canvas);
      event.consume();
    });

    // Clear all charges
    view.getClearBtn().setOnAction(event -> {
      engine.clear();
      refreshView();
    });

    view.getTopNavBar().getFieldLinesButton().setOnAction(event -> refreshView());
    view.getTopNavBar().getVectorFieldButton().setOnAction(event -> refreshView());
    canvas.widthProperty().addListener((observable, oldValue, newValue) -> refreshView());
    canvas.heightProperty().addListener((observable, oldValue, newValue) -> refreshView());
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
      int linesForCharge = Math.max(1, (int) Math.round(
          LINES_PER_CHARGE * Math.abs(charge.getCharge()) / DEFAULT_CHARGE_MAGNITUDE));
      double seedRadius = SimulationCanvas.getChargeRadiusPx(charge) / SimulationCanvas.PIXELS_PER_METER;

      for (int i = 0; i < linesForCharge; i++) {
        double angle = (2.0 * Math.PI * i) / linesForCharge;
        Vector seed = new Vector(
            center.getX() + seedRadius * Math.cos(angle),
            center.getY() + seedRadius * Math.sin(angle));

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

    currentFieldLines = allFieldLines;
    currentFieldSamples = view.getTopNavBar().isVectorFieldSelected()
        ? engine.sampleField(widthMeters, heightMeters, canvas.toMetersX(SimulationCanvas.GRID_SPACING_PX))
        : List.of();
    renderCurrentView();
  }

  private void renderCurrentView() {
    view.getCanvas().render(engine.getCharges(), currentFieldLines, currentFieldSamples,
        view.getTopNavBar().isVectorFieldSelected());
  }

  private void updateProbeReading(double pixelX, double pixelY) {
    SimulationCanvas canvas = view.getCanvas();
    Vector position = new Vector(canvas.toMetersX(pixelX), canvas.toMetersY(pixelY));
    canvas.setProbeReading(position, engine.calculateFieldAt(position),
        engine.calculateElectricPotential(position));
  }

  private void updateCanvasCursor(double pixelX, double pixelY, SimulationCanvas canvas) {
    if (draggedCharge != null) {
      canvas.setCursor(Cursor.CLOSED_HAND);
    } else {
      canvas.setCursor(findChargeAt(pixelX, pixelY, canvas) == null ? Cursor.DEFAULT : Cursor.OPEN_HAND);
    }
  }

  private PointCharge findChargeAt(double pixelX, double pixelY, SimulationCanvas canvas) {
    for (PointCharge charge : engine.getCharges()) {
      double chargeX = canvas.toPixelX(charge.getPosition().getX());
      double chargeY = canvas.toPixelY(charge.getPosition().getY());
      if (Math.hypot(pixelX - chargeX, pixelY - chargeY) <= SimulationCanvas.getChargeRadiusPx(charge)) {
        return charge;
      }
    }
    return null;
  }

  private boolean startsNearPositiveCharge(Vector point) {
    for (PointCharge q : engine.getCharges()) {
      double seedRadius = SimulationCanvas.getChargeRadiusPx(q) / SimulationCanvas.PIXELS_PER_METER;
      if (q.getCharge() > 0 && point.subtract(q.getPosition()).magnitude() < seedRadius * 1.5) {
        return true;
      }
    }
    return false;
  }
}