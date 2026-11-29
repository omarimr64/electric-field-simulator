package com.mansoura.efield.controller;

import com.mansoura.efield.model.FieldEngine;
import com.mansoura.efield.model.FieldSample;
import com.mansoura.efield.model.OriginMode;
import com.mansoura.efield.model.PointCharge;
import com.mansoura.efield.model.Vector;
import com.mansoura.efield.view.ChargeDialog;
import com.mansoura.efield.view.MainView;
import com.mansoura.efield.view.OriginDialog;
import com.mansoura.efield.view.SimulationCanvas;
import com.mansoura.efield.view.TopNavBar;
import javafx.event.EventHandler;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.ZoomEvent;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.List;

public class SimulationController {

  public enum InteractionMode {
    INSPECT,
    PLACE_POSITIVE,
    PLACE_NEGATIVE
  }

  private final FieldEngine engine;
  private final MainView view;

  private static final double DEFAULT_CHARGE_MAGNITUDE = 1e-6; // 1 microCoulomb
  private static final double STEP_SIZE_METERS = 0.004;
  private static final int MAX_STEPS = 4000;
  private static final int MAX_CHARGE_UNITS = 10;
  private static final double CHARGE_STEP_COULOMBS = DEFAULT_CHARGE_MAGNITUDE;
  private InteractionMode interactionMode = InteractionMode.INSPECT;
  private PointCharge draggedCharge;
  private boolean chargeWasDragged;
  private List<List<Vector>> currentFieldLines = List.of();
  private List<FieldSample> currentFieldSamples = List.of();
  private final EventHandler<KeyEvent> sceneKeyHandler = this::handleSceneKeyPressed;

  public SimulationController(FieldEngine engine, MainView view) {
    this.engine = engine;
    this.view = view;
    initHandlers();
    refreshView();
  }

  private void initHandlers() {
    SimulationCanvas canvas = view.getCanvas();
    canvas.setCursor(Cursor.DEFAULT);
    canvas.setFocusTraversable(true);
    canvas.sceneProperty().addListener((observable, oldScene, newScene) -> {
      if (oldScene != null) {
        oldScene.removeEventFilter(KeyEvent.KEY_PRESSED, sceneKeyHandler);
      }
      if (newScene != null) {
        newScene.addEventFilter(KeyEvent.KEY_PRESSED, sceneKeyHandler);
      }
    });
    Scene scene = canvas.getScene();
    if (scene != null) {
      scene.addEventFilter(KeyEvent.KEY_PRESSED, sceneKeyHandler);
    }

    canvas.setOnMouseClicked(event -> {
      if (event.getButton() == MouseButton.SECONDARY) {
        PointCharge charge = findChargeAt(event.getX(), event.getY(), canvas);
        if (charge != null) {
          engine.removeCharge(charge);
          updateProbeReading(event.getX(), event.getY());
          updateCanvasCursor(event.getX(), event.getY(), canvas);
          refreshView();
        }
        return;
      }

      if (interactionMode == InteractionMode.INSPECT
          && event.getButton() == MouseButton.PRIMARY && event.getClickCount() >= 2) {
        PointCharge charge = findChargeAt(event.getX(), event.getY(), canvas);
        if (charge != null) {
          showChargeDialog(charge, charge.getPosition().getX(), charge.getPosition().getY(),
              event.getX(), event.getY());
        }
        return;
      }

      if (chargeWasDragged) {
        chargeWasDragged = false;
        return;
      }
      if (event.getButton() != MouseButton.PRIMARY || interactionMode == InteractionMode.INSPECT) {
        return;
      }

      double metersX = canvas.toMetersX(event.getX());
      double metersY = canvas.toMetersY(event.getY());
      double q = interactionMode == InteractionMode.PLACE_POSITIVE
          ? DEFAULT_CHARGE_MAGNITUDE
          : -DEFAULT_CHARGE_MAGNITUDE;

      engine.addCharge(new PointCharge(metersX, metersY, q));
      interactionMode = InteractionMode.INSPECT;
      canvas.setCursor(Cursor.DEFAULT);
      canvas.setHighlightedCharge(null);
      updateProbeReading(event.getX(), event.getY());
      refreshView();
    });

    canvas.setOnMouseMoved(event -> {
      updateProbeReading(event.getX(), event.getY());
      updateCanvasCursor(event.getX(), event.getY(), canvas);
      renderCurrentView();
    });

    canvas.setOnMouseEntered(event -> {
      updateCanvasCursor(event.getX(), event.getY(), canvas);
      renderCurrentView();
    });

    canvas.setOnMouseExited(event -> {
      canvas.clearProbeReading();
      canvas.setHighlightedCharge(interactionMode == InteractionMode.INSPECT ? draggedCharge : null);
      canvas.setCursor(interactionMode != InteractionMode.INSPECT
          ? Cursor.CROSSHAIR
          : draggedCharge == null ? Cursor.DEFAULT : Cursor.CLOSED_HAND);
      renderCurrentView();
    });

    canvas.setOnMousePressed(event -> {
      draggedCharge = interactionMode == InteractionMode.INSPECT
          ? findChargeAt(event.getX(), event.getY(), canvas)
          : null;
      chargeWasDragged = draggedCharge != null;
      updateCanvasCursor(event.getX(), event.getY(), canvas);
      renderCurrentView();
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
      renderCurrentView();
    });

    canvas.setOnScroll(event -> {
      PointCharge charge = findChargeAt(event.getX(), event.getY(), canvas);
      if (charge == null) {
        if (event.getDeltaY() != 0) {
          double factor = Math.pow(1.0015, event.getDeltaY());
          canvas.setPixelsPerMeter(canvas.getPixelsPerMeter() * factor);
          updateProbeReading(event.getX(), event.getY());
          refreshView();
        }
        event.consume();
        return;
      }
      if (event.getDeltaY() == 0) {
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

    canvas.setOnZoom((ZoomEvent event) -> {
      canvas.setPixelsPerMeter(canvas.getPixelsPerMeter() * event.getZoomFactor());
      updateProbeReading(event.getX(), event.getY());
      refreshView();
      event.consume();
    });

    // Clear all charges
    view.getClearBtn().setOnAction(event -> {
      engine.clear();
      refreshView();
    });

    TopNavBar topNavBar = view.getTopNavBar();
    topNavBar.getPositiveChargeItem().setOnAction(event ->
        activatePlacementMode(InteractionMode.PLACE_POSITIVE));
    topNavBar.getNegativeChargeItem().setOnAction(event ->
        activatePlacementMode(InteractionMode.PLACE_NEGATIVE));
    topNavBar.getCustomChargeItem().setOnAction(event -> {
      interactionMode = InteractionMode.INSPECT;
      canvas.setCursor(Cursor.DEFAULT);
      canvas.setHighlightedCharge(null);
      showChargeDialog(null, 0.0, 0.0, null, null);
    });

    topNavBar.getFieldLinesButton().setOnAction(event -> refreshView());
    topNavBar.getVectorFieldButton().setOnAction(event -> refreshView());
    topNavBar.getOriginButton().setOnAction(event -> showOriginDialog());
    canvas.widthProperty().addListener((observable, oldValue, newValue) -> refreshView());
    canvas.heightProperty().addListener((observable, oldValue, newValue) -> refreshView());
  }

  private void refreshView() {
    SimulationCanvas canvas = view.getCanvas();
    double widthMeters = canvas.getWidth() / canvas.getPixelsPerMeter();
    double heightMeters = canvas.getHeight() / canvas.getPixelsPerMeter();
    double maxHalfWidth = getMaxHalfWidthMeters(canvas);
    double maxHalfHeight = getMaxHalfHeightMeters(canvas);

    List<List<Vector>> allFieldLines = new ArrayList<>();

    for (PointCharge charge : engine.getCharges()) {
      if (Math.abs(charge.getCharge()) < 1e-12)
        continue;

      boolean isPositive = charge.getCharge() > 0;
      Vector center = charge.getPosition();
      int linesForCharge = engine.getFieldLineCount(charge);
      double seedRadius = SimulationCanvas.getChargeRadiusPx(charge) / canvas.getPixelsPerMeter();

      for (int i = 0; i < linesForCharge; i++) {
        double angle = (2.0 * Math.PI * i) / linesForCharge;
        Vector seed = new Vector(
            center.getX() + seedRadius * Math.cos(angle),
            center.getY() + seedRadius * Math.sin(angle));

        List<Vector> path = engine.traceFieldLine(seed, STEP_SIZE_METERS, MAX_STEPS,
            maxHalfWidth, maxHalfHeight, isPositive);

        // Avoid duplicate lines: if traced backward from a negative charge, skip if it
        // started near a positive charge
        if (!isPositive && startsNearPositiveCharge(path.get(0))) {
          continue;
        }

        allFieldLines.add(path);
      }
    }

    currentFieldLines = allFieldLines;
    double minX = canvas.toMetersX(0);
    double minY = canvas.toMetersY(canvas.getHeight());
    double spacingMeters = SimulationCanvas.GRID_SPACING_PX / canvas.getPixelsPerMeter();
    currentFieldSamples = view.getTopNavBar().isVectorFieldSelected()
      ? engine.sampleField(minX, minX + widthMeters, minY, minY + heightMeters, spacingMeters)
        : List.of();
    renderCurrentView();
  }

  private void showOriginDialog() {
    SimulationCanvas canvas = view.getCanvas();
    Window owner = canvas.getScene() == null ? null : canvas.getScene().getWindow();
    OriginDialog dialog = new OriginDialog(owner, canvas.getOriginMode());
    dialog.showAndWaitResult().ifPresent((OriginMode mode) -> {
      canvas.setOriginMode(mode);
      view.getTopNavBar().setOriginLabel(mode);
      refreshView();
    });
  }

  private void renderCurrentView() {
    view.getCanvas().render(engine.getCharges(), currentFieldLines, currentFieldSamples,
        view.getTopNavBar().isVectorFieldSelected());
  }

  private void activatePlacementMode(InteractionMode mode) {
    interactionMode = mode;
    draggedCharge = null;
    chargeWasDragged = false;
    SimulationCanvas canvas = view.getCanvas();
    canvas.setHighlightedCharge(null);
    canvas.setCursor(Cursor.CROSSHAIR);
    canvas.requestFocus();
    renderCurrentView();
  }

  private void handleSceneKeyPressed(KeyEvent event) {
    if (event.getCode() == KeyCode.ESCAPE && interactionMode != InteractionMode.INSPECT) {
      interactionMode = InteractionMode.INSPECT;
      SimulationCanvas canvas = view.getCanvas();
      canvas.setCursor(Cursor.DEFAULT);
      canvas.setHighlightedCharge(null);
      renderCurrentView();
      event.consume();
    }
  }

  private void showChargeDialog(PointCharge existingCharge, double initialX, double initialY,
      Double probePixelX, Double probePixelY) {
    SimulationCanvas canvas = view.getCanvas();
    double maxX = getMaxHalfWidthMeters(canvas);
    double maxY = getMaxHalfHeightMeters(canvas);
    Window owner = canvas.getScene() == null ? null : canvas.getScene().getWindow();
    ChargeDialog dialog = existingCharge == null
        ? new ChargeDialog(owner, maxX, maxY, initialX, initialY)
        : new ChargeDialog(owner, maxX, maxY, existingCharge);

    dialog.showAndWaitResult().ifPresent(configuredCharge -> {
      if (existingCharge == null) {
        engine.addCharge(configuredCharge);
      } else {
        existingCharge.setPosition(configuredCharge.getPosition().getX(),
            configuredCharge.getPosition().getY());
        existingCharge.setCharge(configuredCharge.getCharge());
      }
      if (probePixelX != null && probePixelY != null) {
        updateProbeReading(probePixelX, probePixelY);
        updateCanvasCursor(probePixelX, probePixelY, canvas);
      }
      refreshView();
    });
  }

  private void updateProbeReading(double pixelX, double pixelY) {
    SimulationCanvas canvas = view.getCanvas();
    Vector position = new Vector(canvas.toMetersX(pixelX), canvas.toMetersY(pixelY));
    canvas.setProbeReading(position, engine.calculateFieldAt(position),
        engine.calculateElectricPotential(position));
  }

  private double getMaxHalfWidthMeters(SimulationCanvas canvas) {
    return Math.max(Math.abs(canvas.toMetersX(0)), Math.abs(canvas.toMetersX(canvas.getWidth())));
  }

  private double getMaxHalfHeightMeters(SimulationCanvas canvas) {
    return Math.max(Math.abs(canvas.toMetersY(0)), Math.abs(canvas.toMetersY(canvas.getHeight())));
  }

  private void updateCanvasCursor(double pixelX, double pixelY, SimulationCanvas canvas) {
    if (interactionMode != InteractionMode.INSPECT) {
      canvas.setHighlightedCharge(null);
      canvas.setCursor(Cursor.CROSSHAIR);
      return;
    }

    PointCharge chargeUnderPointer = draggedCharge == null
        ? findChargeAt(pixelX, pixelY, canvas)
        : draggedCharge;
    canvas.setHighlightedCharge(chargeUnderPointer);
    if (draggedCharge != null) {
      canvas.setCursor(Cursor.CLOSED_HAND);
    } else {
      canvas.setCursor(chargeUnderPointer == null ? Cursor.DEFAULT : Cursor.OPEN_HAND);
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
      double seedRadius = SimulationCanvas.getChargeRadiusPx(q) / view.getCanvas().getPixelsPerMeter();
      if (q.getCharge() > 0 && point.subtract(q.getPosition()).magnitude() < seedRadius * 1.5) {
        return true;
      }
    }
    return false;
  }
}