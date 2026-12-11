package com.mansoura.efield.controller;

import com.mansoura.efield.model.FieldEngine;
import com.mansoura.efield.model.FieldSample;
import com.mansoura.efield.model.OriginMode;
import com.mansoura.efield.model.PointCharge;
import com.mansoura.efield.model.TestParticle;
import com.mansoura.efield.model.Vector;
import com.mansoura.efield.view.ChargeDialog;
import com.mansoura.efield.view.CustomParticleDialog;
import com.mansoura.efield.view.MainView;
import com.mansoura.efield.view.OriginDialog;
import com.mansoura.efield.view.ParticleDialog;
import com.mansoura.efield.view.SimulationCanvas;
import com.mansoura.efield.view.TopNavBar;
import javafx.event.EventHandler;
import javafx.animation.AnimationTimer;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.ZoomEvent;
import javafx.scene.paint.Color;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.List;

public class SimulationController {

  public enum InteractionMode {
    INSPECT,
    PLACE_POSITIVE,
    PLACE_NEGATIVE,
    LAUNCH_ELECTRON,
    LAUNCH_PROTON
  }

  private final FieldEngine engine;
  private final MainView view;

  private static final double DEFAULT_CHARGE_MAGNITUDE = 1e-6; // 1 microCoulomb
  private static final double STEP_SIZE_METERS = 0.004;
  private static final double PARTICLE_FIELD_LINE_SEED_OFFSET_METERS = 0.02;
  private static final int MAX_STEPS = 4000;
  private static final int MAX_CHARGE_UNITS = 10;
  private static final double CHARGE_STEP_COULOMBS = DEFAULT_CHARGE_MAGNITUDE;
  private static final double LAUNCH_VELOCITY_PER_METER = 5e6;
  private static final double MAX_FRAME_DELTA_SECONDS = 0.05;
  private InteractionMode interactionMode = InteractionMode.INSPECT;
  private PointCharge draggedCharge;
  private TestParticle draggedParticle;
  private TestParticle hoveredParticle;
  private TestParticle sidebarHoveredParticle;
  private boolean chargeWasDragged;
  private boolean particleWasDragged;
  private boolean launchingParticle;
  private boolean suppressClickAfterLaunch;
  private Vector launchStart;
  private Vector launchCursor;
  private long lastParticleFrame;
  private boolean particleSimulationRunning;
  private List<List<Vector>> currentFieldLines = List.of();
  private List<FieldSample> currentFieldSamples = List.of();
  private List<List<Vector>> currentEquipotentialLines = List.of();
  private final EventHandler<KeyEvent> sceneKeyHandler = this::handleSceneKeyPressed;
  private final AnimationTimer particleTimer = new AnimationTimer() {
    @Override
    public void handle(long now) {
      if (lastParticleFrame == 0L) {
        lastParticleFrame = now;
        return;
      }
      double rawDt = (now - lastParticleFrame) / 1_000_000_000.0;
      lastParticleFrame = now;
      rawDt = Math.max(0.0, Math.min(rawDt, MAX_FRAME_DELTA_SECONDS));
      engine.stepParticles(rawDt * engine.getTimeScale() * TestParticle.TIME_SCALE);
      if (engine.getParticles().stream().noneMatch(TestParticle::isActive)) {
        stopParticleSimulation();
      }
      refreshView();
    }
  };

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
      if (suppressClickAfterLaunch) {
        suppressClickAfterLaunch = false;
        return;
      }
      if (particleWasDragged) {
        particleWasDragged = false;
        return;
      }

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
        TestParticle particle = findParticleAt(event.getX(), event.getY(), canvas);
        if (particle != null) {
          showParticleDialog(particle, event.getX(), event.getY());
          return;
        }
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
      hoveredParticle = draggedParticle;
      canvas.setHighlightedParticle(draggedParticle);
      if (!launchingParticle) {
        canvas.clearLaunchPreview();
      }
      canvas.setHighlightedCharge(interactionMode == InteractionMode.INSPECT ? draggedCharge : null);
      canvas.setCursor(interactionMode != InteractionMode.INSPECT
          ? Cursor.CROSSHAIR
          : draggedParticle != null || draggedCharge != null
              ? Cursor.CLOSED_HAND
              : Cursor.DEFAULT);
      renderCurrentView();
    });

    canvas.setOnMousePressed(event -> {
      suppressClickAfterLaunch = false;
      particleWasDragged = false;
      if (isParticleLaunchMode()
          && event.getButton() == MouseButton.PRIMARY) {
        launchingParticle = true;
        launchStart = new Vector(canvas.toMetersX(event.getX()), canvas.toMetersY(event.getY()));
        launchCursor = launchStart;
        canvas.setLaunchPreview(launchStart, launchCursor, 0.0, getLaunchPreviewColor());
        canvas.requestFocus();
        renderCurrentView();
        return;
      }
      hoveredParticle = event.getButton() == MouseButton.PRIMARY
          && interactionMode == InteractionMode.INSPECT
          ? findParticleAt(event.getX(), event.getY(), canvas)
          : null;
      if (hoveredParticle != null) {
        if (particleSimulationRunning) {
          stopParticleSimulation();
        }
        draggedParticle = hoveredParticle;
        draggedCharge = null;
        particleWasDragged = false;
      } else {
        draggedParticle = null;
        draggedCharge = interactionMode == InteractionMode.INSPECT
            ? findChargeAt(event.getX(), event.getY(), canvas)
            : null;
      }
      chargeWasDragged = draggedCharge != null;
      updateCanvasCursor(event.getX(), event.getY(), canvas);
      renderCurrentView();
    });

    canvas.setOnMouseDragged(event -> {
      if (launchingParticle) {
        launchCursor = new Vector(canvas.toMetersX(event.getX()), canvas.toMetersY(event.getY()));
        Vector initialVelocity = launchCursor.subtract(launchStart).scale(LAUNCH_VELOCITY_PER_METER);
        canvas.setLaunchPreview(launchStart, launchCursor, initialVelocity.magnitude(),
            getLaunchPreviewColor());
        renderCurrentView();
        return;
      }
      if (draggedParticle != null) {
        draggedParticle.setPositionAndResetMotion(
            new Vector(canvas.toMetersX(event.getX()), canvas.toMetersY(event.getY())));
        particleWasDragged = true;
        canvas.setCursor(Cursor.CLOSED_HAND);
        updateProbeReading(event.getX(), event.getY());
        refreshView();
        return;
      }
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
      if (launchingParticle) {
        launchCursor = new Vector(canvas.toMetersX(event.getX()), canvas.toMetersY(event.getY()));
        Vector initialVelocity = launchCursor.subtract(launchStart).scale(LAUNCH_VELOCITY_PER_METER);
        TestParticle particle = interactionMode == InteractionMode.LAUNCH_PROTON
            ? TestParticle.createProton(launchStart, initialVelocity)
            : TestParticle.createElectron(launchStart, initialVelocity);
        engine.addParticle(particle);
        launchingParticle = false;
        suppressClickAfterLaunch = true;
        interactionMode = InteractionMode.INSPECT;
        canvas.clearLaunchPreview();
        canvas.setCursor(Cursor.DEFAULT);
        canvas.setHighlightedCharge(null);
        canvas.setHighlightedParticle(null);
        refreshView();
        return;
      }
      if (draggedParticle != null) {
        draggedParticle = null;
        updateCanvasCursor(event.getX(), event.getY(), canvas);
        renderCurrentView();
        return;
      }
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

    view.getClearBtn().setOnAction(event -> clearScene());

    TopNavBar topNavBar = view.getTopNavBar();
    topNavBar.getTimeScaleSlider().setValue(engine.getTimeScale());
    topNavBar.getTimeScaleSlider().valueProperty().addListener((observable, oldValue, newValue) ->
        engine.setTimeScale(newValue.doubleValue()));
    view.getParticleSidebar().setOnParticleHover(particle -> {
      sidebarHoveredParticle = particle;
      renderCurrentView();
    });
    view.getParticleSidebar().setOnParticleSelected(particle -> updateTelemetryView());
    view.getParticleSidebar().setOnParticleNameChanged(particle -> renderCurrentView());
    view.getParticleSidebar().setOnDeleteParticle(this::removeParticle);
    view.getParticleSidebar().setOnClearAll(this::clearAllParticles);
    topNavBar.getPositiveChargeItem().setOnAction(event ->
        activatePlacementMode(InteractionMode.PLACE_POSITIVE));
    topNavBar.getNegativeChargeItem().setOnAction(event ->
        activatePlacementMode(InteractionMode.PLACE_NEGATIVE));
    topNavBar.getLaunchElectronItem().setOnAction(event ->
        activatePlacementMode(InteractionMode.LAUNCH_ELECTRON));
    topNavBar.getLaunchProtonItem().setOnAction(event ->
        activatePlacementMode(InteractionMode.LAUNCH_PROTON));
    topNavBar.getCustomParticleItem().setOnAction(event -> showCustomParticleDialog());
    topNavBar.getCustomChargeItem().setOnAction(event -> {
      interactionMode = InteractionMode.INSPECT;
      launchingParticle = false;
      launchStart = null;
      launchCursor = null;
      canvas.clearLaunchPreview();
      canvas.setCursor(Cursor.DEFAULT);
      canvas.setHighlightedCharge(null);
      showChargeDialog(null, 0.0, 0.0, null, null);
    });
    topNavBar.getPlayPauseButton().setOnAction(event -> {
      if (particleSimulationRunning) {
        stopParticleSimulation();
      } else {
        startParticleSimulation();
      }
      renderCurrentView();
    });
    topNavBar.getFieldLinesButton().setOnAction(event -> refreshView());
    topNavBar.getVectorFieldButton().setOnAction(event -> refreshView());
    topNavBar.getEquipotentialButton().setOnAction(event -> refreshView());
    topNavBar.getOriginButton().setOnAction(event -> showOriginDialog());
    canvas.widthProperty().addListener((observable, oldValue, newValue) -> refreshView());
    canvas.heightProperty().addListener((observable, oldValue, newValue) -> refreshView());
  }

  private void refreshView() {
    SimulationCanvas canvas = view.getCanvas();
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

    for (TestParticle particle : engine.getParticles()) {
      if (!particle.isActive() || particle.getCharge() == 0.0) {
        continue;
      }

      boolean isPositive = particle.getCharge() > 0.0;
      Vector center = particle.getPosition();
      double seedRadius = FieldEngine.PARTICLE_RADIUS_METERS
          + PARTICLE_FIELD_LINE_SEED_OFFSET_METERS;
      for (int i = 0; i < 6; i++) {
        double angle = (2.0 * Math.PI * i) / 6.0;
        Vector seed = new Vector(
            center.getX() + seedRadius * Math.cos(angle),
            center.getY() + seedRadius * Math.sin(angle));
        List<Vector> path = engine.traceFieldLine(seed, STEP_SIZE_METERS, MAX_STEPS,
            maxHalfWidth, maxHalfHeight, isPositive);
        if (!isPositive && startsNearPositiveCharge(path.get(0))) {
          continue;
        }
        allFieldLines.add(path);
      }
    }

    currentFieldLines = allFieldLines;
    updateFieldSamples(canvas);
    updateEquipotentialLines(canvas);
    renderCurrentView();
  }

  private boolean isParticleLaunchMode() {
    return interactionMode == InteractionMode.LAUNCH_ELECTRON
        || interactionMode == InteractionMode.LAUNCH_PROTON;
  }

  private Color getLaunchPreviewColor() {
    return interactionMode == InteractionMode.LAUNCH_PROTON
        ? Color.web("#f87171")
        : Color.web("#38bdf8");
  }

  private void updateFieldSamples(SimulationCanvas canvas) {
    if (!view.getTopNavBar().isVectorFieldSelected()) {
      currentFieldSamples = List.of();
      return;
    }
    double minX = Math.min(canvas.toMetersX(0), canvas.toMetersX(canvas.getWidth()));
    double maxX = Math.max(canvas.toMetersX(0), canvas.toMetersX(canvas.getWidth()));
    double minY = Math.min(canvas.toMetersY(0), canvas.toMetersY(canvas.getHeight()));
    double maxY = Math.max(canvas.toMetersY(0), canvas.toMetersY(canvas.getHeight()));
    double spacingMeters = SimulationCanvas.GRID_SPACING_PX / canvas.getPixelsPerMeter();
    currentFieldSamples = engine.sampleField(minX, maxX, minY, maxY, spacingMeters);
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
    view.getParticleSidebar().updateParticles(engine.getParticles(),
        particle -> engine.calculateElectricPotential(particle.getPosition(), particle));
    updateTelemetryView();
    SimulationCanvas canvas = view.getCanvas();
    TestParticle highlightedParticle = sidebarHoveredParticle != null
        ? sidebarHoveredParticle
        : draggedParticle != null ? draggedParticle : hoveredParticle;
    if (highlightedParticle != null
        && ((!highlightedParticle.isActive() && !highlightedParticle.isCaptured())
            || !engine.getParticles().contains(highlightedParticle))) {
      highlightedParticle = null;
    }
    canvas.setHighlightedParticle(highlightedParticle);
    canvas.setEquipotentialLines(currentEquipotentialLines);
    canvas.render(engine.getCharges(), currentFieldLines, currentFieldSamples,
        view.getTopNavBar().isVectorFieldSelected(), engine.getParticles());
    boolean activeParticles = engine.getParticles().stream().anyMatch(TestParticle::isActive);
    view.getTopNavBar().setParticlesActive(activeParticles);
    view.getTopNavBar().setParticlesRunning(particleSimulationRunning);
  }

  private void updateTelemetryView() {
    TestParticle selectedParticle = view.getParticleSidebar().getSelectedParticle();
    double potential = selectedParticle == null
        ? 0.0
        : engine.calculateElectricPotential(selectedParticle.getPosition(), selectedParticle);
    view.getTelemetryBottomBar().setParticle(
        selectedParticle, potential,
        selectedParticle == null ? 0.0 : selectedParticle.getElapsedTime());
  }

  private void removeParticle(TestParticle particle) {
    engine.removeParticle(particle);
    if (draggedParticle == particle) {
      draggedParticle = null;
    }
    if (hoveredParticle == particle) {
      hoveredParticle = null;
    }
    if (sidebarHoveredParticle == particle) {
      sidebarHoveredParticle = null;
    }
    if (engine.getParticles().stream().noneMatch(TestParticle::isActive)) {
      stopParticleSimulation();
    }
    refreshView();
  }

  private void clearAllParticles() {
    stopParticleSimulation();
    engine.clearParticles();
    draggedParticle = null;
    hoveredParticle = null;
    sidebarHoveredParticle = null;
    refreshView();
  }

  private void clearScene() {
    stopParticleSimulation();
    engine.clearCharges();
    engine.clearParticles();
    interactionMode = InteractionMode.INSPECT;
    draggedCharge = null;
    draggedParticle = null;
    hoveredParticle = null;
    sidebarHoveredParticle = null;
    chargeWasDragged = false;
    particleWasDragged = false;
    launchingParticle = false;
    suppressClickAfterLaunch = false;
    launchStart = null;
    launchCursor = null;
    SimulationCanvas canvas = view.getCanvas();
    canvas.clearProbeReading();
    canvas.clearLaunchPreview();
    canvas.setCursor(Cursor.DEFAULT);
    canvas.setHighlightedCharge(null);
    refreshView();
  }

  private void activatePlacementMode(InteractionMode mode) {
    interactionMode = mode;
    draggedCharge = null;
    draggedParticle = null;
    chargeWasDragged = false;
    particleWasDragged = false;
    launchingParticle = false;
    hoveredParticle = null;
    launchStart = null;
    launchCursor = null;
    SimulationCanvas canvas = view.getCanvas();
    canvas.clearLaunchPreview();
    canvas.setHighlightedCharge(null);
    canvas.setHighlightedParticle(null);
    canvas.setCursor(Cursor.CROSSHAIR);
    canvas.requestFocus();
    renderCurrentView();
  }

  private void handleSceneKeyPressed(KeyEvent event) {
    if (event.getCode() == KeyCode.ESCAPE && interactionMode != InteractionMode.INSPECT) {
      interactionMode = InteractionMode.INSPECT;
      launchingParticle = false;
      launchStart = null;
      launchCursor = null;
      SimulationCanvas canvas = view.getCanvas();
      canvas.clearLaunchPreview();
      canvas.setCursor(Cursor.DEFAULT);
      canvas.setHighlightedCharge(null);
      canvas.setHighlightedParticle(null);
      renderCurrentView();
      event.consume();
    }
  }

  private void startParticleSimulation() {
    if (engine.getParticles().stream().noneMatch(TestParticle::isActive)) {
      return;
    }
    particleSimulationRunning = true;
    lastParticleFrame = 0L;
    particleTimer.start();
    view.getTopNavBar().setParticlesRunning(true);
  }

  private void showCustomParticleDialog() {
    interactionMode = InteractionMode.INSPECT;
    launchingParticle = false;
    launchStart = null;
    launchCursor = null;
    SimulationCanvas canvas = view.getCanvas();
    canvas.clearLaunchPreview();
    canvas.setCursor(Cursor.DEFAULT);
    Window owner = canvas.getScene() == null ? null : canvas.getScene().getWindow();
    CustomParticleDialog dialog = new CustomParticleDialog(owner);
    dialog.showAndWaitResult().ifPresent(particle -> {
      engine.addParticle(particle);
      Vector field = engine.calculateNetField(particle.getPosition(), particle);
      boolean hasActiveMotion = particle.getVelocity().magnitude() > 0.0
          || particle.getCharge() != 0.0 && field.magnitude() > 0.0;
      refreshView();
      if (hasActiveMotion) {
        startParticleSimulation();
      }
    });
  }

  private void showParticleDialog(TestParticle particle, double pixelX, double pixelY) {
    if (particleSimulationRunning) {
      stopParticleSimulation();
    }
    SimulationCanvas canvas = view.getCanvas();
    Window owner = canvas.getScene() == null ? null : canvas.getScene().getWindow();
    ParticleDialog dialog = new ParticleDialog(owner, particle.getPosition());
    dialog.showAndWaitResult().ifPresent(particle::setPositionAndResetMotion);
    updateProbeReading(pixelX, pixelY);
    updateCanvasCursor(pixelX, pixelY, canvas);
    refreshView();
  }

  private void stopParticleSimulation() {
    particleTimer.stop();
    particleSimulationRunning = false;
    lastParticleFrame = 0L;
    view.getTopNavBar().setParticlesRunning(false);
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
    canvas.setProbeReading(position, engine.calculateNetField(position),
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
      hoveredParticle = null;
      canvas.setHighlightedCharge(null);
      canvas.setHighlightedParticle(null);
      canvas.setCursor(Cursor.CROSSHAIR);
      return;
    }

    if (draggedParticle != null) {
      hoveredParticle = draggedParticle;
      canvas.setHighlightedCharge(null);
      canvas.setHighlightedParticle(draggedParticle);
      canvas.setCursor(Cursor.CLOSED_HAND);
      return;
    }

    hoveredParticle = draggedCharge == null ? findParticleAt(pixelX, pixelY, canvas) : null;
    PointCharge chargeUnderPointer = draggedCharge == null && hoveredParticle == null
        ? findChargeAt(pixelX, pixelY, canvas)
        : draggedCharge;
    canvas.setHighlightedCharge(chargeUnderPointer);
    canvas.setHighlightedParticle(hoveredParticle);
    if (draggedCharge != null) {
      canvas.setCursor(Cursor.CLOSED_HAND);
    } else {
      canvas.setCursor(chargeUnderPointer == null && hoveredParticle == null
          ? Cursor.DEFAULT
          : Cursor.OPEN_HAND);
    }
  }

  private TestParticle findParticleAt(double pixelX, double pixelY, SimulationCanvas canvas) {
    for (TestParticle particle : engine.getParticles()) {
      if (!particle.isActive()) {
        continue;
      }
      double particleX = canvas.toPixelX(particle.getPosition().getX());
      double particleY = canvas.toPixelY(particle.getPosition().getY());
      if (Math.hypot(pixelX - particleX, pixelY - particleY)
          <= SimulationCanvas.PARTICLE_RADIUS_PX) {
        return particle;
      }
    }
    return null;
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
    for (TestParticle particle : engine.getParticles()) {
      if (!particle.isActive() || particle.getCharge() <= 0.0) {
        continue;
      }
      double seedRadius = FieldEngine.PARTICLE_RADIUS_METERS
          + PARTICLE_FIELD_LINE_SEED_OFFSET_METERS;
      if (point.subtract(particle.getPosition()).magnitude() < seedRadius * 1.5) {
        return true;
      }
    }
    return false;
  }
  private void updateEquipotentialLines(SimulationCanvas canvas) {
    if (!view.getTopNavBar().isEquipotentialSelected() || engine.getCharges().isEmpty()) {
      currentEquipotentialLines = List.of();
      return;
    }
    double minX = Math.min(canvas.toMetersX(0), canvas.toMetersX(canvas.getWidth()));
    double maxX = Math.max(canvas.toMetersX(0), canvas.toMetersX(canvas.getWidth()));
    double minY = Math.min(canvas.toMetersY(0), canvas.toMetersY(canvas.getHeight()));
    double maxY = Math.max(canvas.toMetersY(0), canvas.toMetersY(canvas.getHeight()));
    int cols = 70;
    int rows = 50;
    double dx = (maxX - minX) / cols;
    double dy = (maxY - minY) / rows;
    double[][] grid = new double[rows + 1][cols + 1];
    for (int r = 0; r <= rows; r++) {
      for (int c = 0; c <= cols; c++) {
        grid[r][c] = engine.calculateElectricPotential(new Vector(minX + c * dx, minY + r * dy));
      }
    }
    double[] levels = {-45000, -25000, -15000, -9000, -4500, 4500, 9000, 15000, 25000, 45000};
    List<List<Vector>> segments = new ArrayList<>();
    for (double level : levels) {
      for (int r = 0; r < rows; r++) {
        for (int c = 0; c < cols; c++) {
          double v00 = grid[r][c], v10 = grid[r][c + 1], v11 = grid[r + 1][c + 1], v01 = grid[r + 1][c];
          double x0 = minX + c * dx, y0 = minY + r * dy;
          List<Vector> pts = new ArrayList<>(4);
          if ((v00 - level) * (v10 - level) < 0) pts.add(new Vector(x0 + dx * (level - v00) / (v10 - v00), y0));
          if ((v10 - level) * (v11 - level) < 0) pts.add(new Vector(x0 + dx, y0 + dy * (level - v10) / (v11 - v10)));
          if ((v01 - level) * (v11 - level) < 0) pts.add(new Vector(x0 + dx * (level - v01) / (v11 - v01), y0 + dy));
          if ((v00 - level) * (v01 - level) < 0) pts.add(new Vector(x0, y0 + dy * (level - v00) / (v01 - v00)));
          if (pts.size() >= 2) segments.add(List.of(pts.get(0), pts.get(1)));
        }
      }
    }
    currentEquipotentialLines = segments;
  }
}