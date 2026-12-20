package com.mansoura.efield.view;

import com.mansoura.efield.model.TestParticle;
import com.mansoura.efield.model.TestParticle.TelemetrySample;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TelemetryBottomBar extends VBox {

  public static final double EXPANDED_HEIGHT = 175.0;
  private static final double HEADER_HEIGHT = 30.0;
  private static final double PLOT_LEFT = 58.0;
  private static final double PLOT_RIGHT = 12.0;
  private static final double PLOT_TOP = 8.0;
  private static final double PLOT_BOTTOM = 22.0;
  private static final Color TRACE_COLOR = Color.web("#22c55e");

  private final Label title = new Label("Telemetry — No particle selected");
  private final Label readout = new Label("t = 0.00 s  |  —");
  private final ToggleButton potentialButton = new ToggleButton("Potential V(t)");
  private final ToggleButton speedButton = new ToggleButton("Speed |v|(t)");
  private final ToggleButton accelerationButton = new ToggleButton("Acceleration |a|(t)");
  private final ToggleButton potentialEnergyButton = new ToggleButton("Energy U(t)");
  private final ToggleButton collapseButton = new ToggleButton("⌄");
  private final Canvas plotCanvas = new Canvas();
  private final Pane plotContainer = new Pane(plotCanvas);

  private TestParticle particle;
  private List<TelemetrySample> samples = List.of();
  private double livePotential;
  private double livePotentialEnergy;
  private double liveSpeed;
  private double liveAcceleration;
  private double liveTime;
  private Curve selectedCurve = Curve.POTENTIAL;
  private boolean expanded = true;
  private boolean scrubbing;
  private double scrubX;

  private enum Curve {
    POTENTIAL,
    POTENTIAL_ENERGY,
    SPEED,
    ACCELERATION
  }

  public TelemetryBottomBar() {
    setPadding(new Insets(7, 12, 7, 12));
    setSpacing(5);
    setStyle("-fx-background-color: #121215; "
        + "-fx-border-color: #27272a transparent transparent transparent; "
        + "-fx-border-width: 1 0 0 0;");

    title.setTextFill(Color.web("#f4f4f5"));
    title.setFont(Font.font("Inter", FontWeight.SEMI_BOLD, 12));

    ToggleGroup curveGroup = new ToggleGroup();
    configureCurveButton(potentialButton, curveGroup, Curve.POTENTIAL);
    configureCurveButton(speedButton, curveGroup, Curve.SPEED);
    configureCurveButton(accelerationButton, curveGroup, Curve.ACCELERATION);
    configureCurveButton(potentialEnergyButton, curveGroup, Curve.POTENTIAL_ENERGY);
    potentialButton.setSelected(true);

    collapseButton.setCursor(javafx.scene.Cursor.HAND);
    collapseButton.setTooltip(new Tooltip("Collapse telemetry"));
    collapseButton.setStyle(buttonStyle(false));
    collapseButton.setOnAction(event -> setExpanded(!expanded));

    readout.setFont(Font.font("Monospaced", 11));
    readout.setTextFill(Color.web("#e4e4e7"));
    readout.setStyle("-fx-background-color: #1f1f23; -fx-border-color: #3f3f46; "
        + "-fx-border-radius: 5; -fx-background-radius: 5; -fx-padding: 5 9;");

    HBox spacer = new HBox();
    HBox.setHgrow(spacer, Priority.ALWAYS);
    HBox header = new HBox(7, title, potentialButton, speedButton, accelerationButton,
        potentialEnergyButton, spacer, readout, collapseButton);
    header.setAlignment(Pos.CENTER_LEFT);
    header.setMinHeight(HEADER_HEIGHT);
    header.setPrefHeight(HEADER_HEIGHT);

    plotCanvas.widthProperty().bind(plotContainer.widthProperty());
    plotCanvas.heightProperty().bind(plotContainer.heightProperty());
    plotContainer.setMinHeight(0);
    VBox.setVgrow(plotContainer, Priority.ALWAYS);
    plotContainer.widthProperty().addListener((observable, oldValue, newValue) -> drawPlot());
    plotContainer.heightProperty().addListener((observable, oldValue, newValue) -> drawPlot());
    plotContainer.setOnMouseMoved(event -> {
      if (isInsidePlot(event.getX(), event.getY())) {
        scrubbing = true;
        scrubX = event.getX();
      } else {
        scrubbing = false;
      }
      updateReadout();
      drawPlot();
    });
    plotContainer.setOnMousePressed(event -> {
      if (event.getButton() == MouseButton.PRIMARY && isInsidePlot(event.getX(), event.getY())) {
        scrubbing = true;
        scrubX = event.getX();
        updateReadout();
        drawPlot();
      }
    });
    plotContainer.setOnMouseExited(event -> {
      scrubbing = false;
      updateReadout();
      drawPlot();
    });

    getChildren().addAll(header, plotContainer);
    setExpanded(true);
    drawPlot();
  }

  public void setParticle(TestParticle selectedParticle, double externalPotential, double time) {
    if (!Double.isFinite(externalPotential) || !Double.isFinite(time)) {
      throw new IllegalArgumentException("Telemetry readout values must be finite.");
    }
    if (particle != selectedParticle) {
      particle = selectedParticle;
      scrubbing = false;
    }
    liveTime = time;
    livePotential = externalPotential;
    livePotentialEnergy = selectedParticle == null
        ? 0.0
        : selectedParticle.getCharge() * externalPotential;
    liveSpeed = selectedParticle == null ? 0.0 : selectedParticle.getVelocity().magnitude();
    liveAcceleration = selectedParticle == null
        ? 0.0
        : selectedParticle.getAcceleration().magnitude();
    samples = selectedParticle == null
        ? List.of()
        : selectedParticle.getTelemetryHistory();
    title.setText(selectedParticle == null
        ? "Telemetry — No particle selected"
        : "Telemetry — " + selectedParticle.getName());
    updateReadout();
    drawPlot();
  }

  private void configureCurveButton(ToggleButton button, ToggleGroup group, Curve curve) {
    button.setToggleGroup(group);
    button.setCursor(javafx.scene.Cursor.HAND);
    button.setOnAction(event -> {
      if (button.isSelected()) {
        selectedCurve = curve;
        updateReadout();
        drawPlot();
      }
    });
    button.selectedProperty().addListener((observable, wasSelected, isSelected) ->
        button.setStyle(buttonStyle(isSelected)));
    button.setStyle(buttonStyle(false));
  }

  private String buttonStyle(boolean selected) {
    return selected
        ? "-fx-background-color: #27272a; -fx-text-fill: #f4f4f5; "
            + "-fx-border-color: #52525b; -fx-border-radius: 4; "
            + "-fx-background-radius: 4; -fx-padding: 4 7; -fx-font-size: 10px;"
        : "-fx-background-color: transparent; -fx-text-fill: #a1a1aa; "
            + "-fx-border-color: #3f3f46; -fx-border-radius: 4; "
            + "-fx-background-radius: 4; -fx-padding: 4 7; -fx-font-size: 10px;";
  }

  private void setExpanded(boolean value) {
    expanded = value;
    plotContainer.setVisible(value);
    plotContainer.setManaged(value);
    collapseButton.setText(value ? "⌄" : "⌃");
    collapseButton.setTooltip(new Tooltip(value ? "Collapse telemetry" : "Expand telemetry"));
    setPrefHeight(value ? EXPANDED_HEIGHT : HEADER_HEIGHT + 14.0);
    setMinHeight(value ? HEADER_HEIGHT + PLOT_BOTTOM + PLOT_TOP + 30.0 : HEADER_HEIGHT + 14.0);
    setMaxHeight(value ? EXPANDED_HEIGHT : HEADER_HEIGHT + 14.0);
    drawPlot();
  }

  private boolean isInsidePlot(double x, double y) {
    return x >= PLOT_LEFT && x <= plotCanvas.getWidth() - PLOT_RIGHT
        && y >= PLOT_TOP && y <= plotCanvas.getHeight() - PLOT_BOTTOM;
  }

  private void updateReadout() {
    if (scrubbing && !samples.isEmpty()) {
      TelemetrySample sample = samples.get(nearestSampleIndex(scrubX));
      readout.setText(String.format(Locale.ROOT, "t = %s  |  %s = %s",
          formatTime(sample.time()), curveLabel(), formatValue(valueOf(sample))));
      return;
    }
    readout.setText(String.format(Locale.ROOT, "t = %s  |  %s = %s",
        formatTime(liveTime), curveLabel(), formatValue(liveValue())));
  }

  private String formatTime(double time) {
    double magnitude = Math.abs(time);
    if (magnitude < 1e-3) {
      return String.format(Locale.ROOT, "%.3f µs", time * 1_000_000.0);
    }
    if (magnitude < 1.0) {
      return String.format(Locale.ROOT, "%.2f ms", time * 1_000.0);
    }
    return String.format(Locale.ROOT, "%.2f s", time);
  }

  private String curveLabel() {
    return switch (selectedCurve) {
      case POTENTIAL -> "V";
      case POTENTIAL_ENERGY -> "U";
      case SPEED -> "|v|";
      case ACCELERATION -> "|a|";
    };
  }

  private String formatValue(double value) {
    if (selectedCurve == Curve.POTENTIAL_ENERGY) {
      return formatEnergy(value, Math.abs(value));
    }
    if (selectedCurve == Curve.POTENTIAL) {
      double magnitude = Math.abs(value);
      if (magnitude >= 1_000.0) {
        return String.format(Locale.ROOT, "%+.2f kV", value / 1_000.0);
      }
      if (magnitude > 0.0 && magnitude < 1.0) {
        return String.format(Locale.ROOT, "%+.2f mV", value * 1_000.0);
      }
      return String.format(Locale.ROOT, "%+.2f V", value);
    }
    String unit = selectedCurve == Curve.SPEED ? "m/s" : "m/s²";
    return String.format(Locale.ROOT, "%.3g %s", value, unit);
  }

  private double liveValue() {
    return switch (selectedCurve) {
      case POTENTIAL -> livePotential;
      case POTENTIAL_ENERGY -> livePotentialEnergy;
      case SPEED -> liveSpeed;
      case ACCELERATION -> liveAcceleration;
    };
  }

  private double valueOf(TelemetrySample sample) {
    return switch (selectedCurve) {
      case POTENTIAL -> sample.potential();
      case POTENTIAL_ENERGY -> sample.potentialEnergy();
      case SPEED -> sample.speed();
      case ACCELERATION -> sample.acceleration();
    };
  }

  private void drawPlot() {
    GraphicsContext gc = plotCanvas.getGraphicsContext2D();
    double width = plotCanvas.getWidth();
    double height = plotCanvas.getHeight();
    gc.setEffect(null);
    gc.setFill(Color.web("#09090b"));
    gc.fillRect(0, 0, width, height);
    if (width <= PLOT_LEFT + PLOT_RIGHT || height <= PLOT_TOP + PLOT_BOTTOM) {
      return;
    }

    double left = PLOT_LEFT;
    double right = width - PLOT_RIGHT;
    double top = PLOT_TOP;
    double bottom = height - PLOT_BOTTOM;
    List<PlotPoint> points = buildPlotPoints(left, right, top, bottom);
    double rawMin = points.isEmpty()
        ? -1.0
        : points.stream().mapToDouble(PlotPoint::value).min().orElse(0.0);
    double rawMax = points.isEmpty()
        ? 1.0
        : points.stream().mapToDouble(PlotPoint::value).max().orElse(0.0);
    double range = rawMax - rawMin;
    double padding = points.isEmpty()
        ? 0.0
        : range == 0.0 ? Math.max(Math.abs(rawMin) * 0.1, 1e-12) : range * 0.12;
    double min = rawMin - padding;
    double max = rawMax + padding;

    gc.setFont(Font.font("Monospaced", 9));
    gc.setTextAlign(javafx.scene.text.TextAlignment.RIGHT);
    gc.setTextBaseline(javafx.geometry.VPos.CENTER);
    for (int tick = 0; tick <= 4; tick++) {
      double y = top + (bottom - top) * tick / 4.0;
      double value = max - (max - min) * tick / 4.0;
      gc.setStroke(Color.web("#27272a"));
      gc.setLineWidth(1.0);
      gc.strokeLine(left, y, right, y);
      gc.setFill(Color.web("#71717a"));
      gc.fillText(formatAxisValue(value), left - 7, y);
    }

    if (rawMin <= 0.0 && rawMax >= 0.0) {
      double zeroY = bottom - (0.0 - min) / (max - min) * (bottom - top);
      gc.setStroke(Color.rgb(161, 161, 170, 0.55));
      gc.setLineWidth(1.0);
      gc.strokeLine(left, zeroY, right, zeroY);
    }

    gc.setTextAlign(javafx.scene.text.TextAlignment.LEFT);
    gc.setTextBaseline(javafx.geometry.VPos.TOP);
    if (!samples.isEmpty()) {
      gc.fillText(formatTime(samples.get(0).time()), left, bottom + 7);
      gc.setTextAlign(javafx.scene.text.TextAlignment.RIGHT);
      gc.fillText(formatTime(samples.get(samples.size() - 1).time()), right, bottom + 7);
    }

    if (points.size() > 0) {
      drawCurve(gc, points, bottom);
      if (scrubbing && !samples.isEmpty()) {
        drawCrosshair(gc, points.get(nearestSampleIndex(scrubX)), top, bottom);
      }
    }
  }

  private List<PlotPoint> buildPlotPoints(double left, double right, double top, double bottom) {
    List<PlotPoint> points = new ArrayList<>(samples.size());
    if (samples.isEmpty()) {
      return points;
    }
    double firstTime = samples.get(0).time();
    double lastTime = samples.get(samples.size() - 1).time();
    double min = samples.stream().mapToDouble(this::valueOf).min().orElse(0.0);
    double max = samples.stream().mapToDouble(this::valueOf).max().orElse(0.0);
    double padding = max == min
        ? Math.max(Math.abs(min) * 0.1, 1e-12)
        : (max - min) * 0.12;
    min -= padding;
    max += padding;
    if (lastTime <= firstTime) {
      for (int index = 0; index < samples.size(); index++) {
        TelemetrySample sample = samples.get(index);
        double x = samples.size() == 1
            ? (left + right) / 2.0
            : left + (right - left) * index / (samples.size() - 1.0);
        points.add(new PlotPoint(x, valueToY(valueOf(sample), min, max, top, bottom),
            valueOf(sample)));
      }
      return points;
    }
    double timeRange = lastTime - firstTime;
    for (TelemetrySample sample : samples) {
      double x = left + (sample.time() - firstTime) / timeRange * (right - left);
      double value = valueOf(sample);
      points.add(new PlotPoint(x, valueToY(value, min, max, top, bottom), value));
    }
    return points;
  }

  private double valueToY(double value, double min, double max, double top, double bottom) {
    if (max == min) {
      return (top + bottom) / 2.0;
    }
    return bottom - (value - min) / (max - min) * (bottom - top);
  }

  private void drawCurve(GraphicsContext gc, List<PlotPoint> points, double bottom) {
    PlotPoint first = points.get(0);
    PlotPoint last = points.get(points.size() - 1);
    if (points.size() == 1) {
      gc.setFill(TRACE_COLOR);
      gc.setEffect(new DropShadow(10.0, Color.rgb(34, 197, 94, 0.9)));
      gc.fillOval(first.x() - 3.5, first.y() - 3.5, 7.0, 7.0);
      gc.setEffect(null);
      return;
    }
    gc.beginPath();
    gc.moveTo(first.x(), first.y());
    appendSmoothCurve(gc, points);
    gc.lineTo(last.x(), bottom);
    gc.lineTo(first.x(), bottom);
    gc.closePath();
    gc.setFill(Color.rgb(34, 197, 94, 0.14));
    gc.fill();

    gc.beginPath();
    gc.moveTo(first.x(), first.y());
    appendSmoothCurve(gc, points);
    gc.setStroke(TRACE_COLOR);
    gc.setLineWidth(2.0);
    gc.setLineCap(StrokeLineCap.ROUND);
    gc.setEffect(new DropShadow(8.0, Color.rgb(34, 197, 94, 0.38)));
    gc.stroke();
    gc.setEffect(null);
  }

  private void appendSmoothCurve(GraphicsContext gc, List<PlotPoint> points) {
    for (int index = 1; index < points.size(); index++) {
      PlotPoint previous = points.get(index - 1);
      PlotPoint current = points.get(index);
      double middleX = (previous.x() + current.x()) / 2.0;
      double middleY = (previous.y() + current.y()) / 2.0;
      gc.quadraticCurveTo(previous.x(), previous.y(), middleX, middleY);
    }
    PlotPoint last = points.get(points.size() - 1);
    gc.lineTo(last.x(), last.y());
  }

  private void drawCrosshair(GraphicsContext gc, PlotPoint point, double top, double bottom) {
    gc.setStroke(Color.rgb(255, 255, 255, 0.45));
    gc.setLineWidth(1.0);
    gc.strokeLine(point.x(), top, point.x(), bottom);
    gc.setFill(TRACE_COLOR);
    gc.setEffect(new DropShadow(10.0, Color.rgb(34, 197, 94, 0.9)));
    gc.fillOval(point.x() - 4.0, point.y() - 4.0, 8.0, 8.0);
    gc.setEffect(null);
  }

  private int nearestSampleIndex(double x) {
    if (samples.size() <= 1) {
      return 0;
    }
    double left = PLOT_LEFT;
    double right = Math.max(left, plotCanvas.getWidth() - PLOT_RIGHT);
    double fraction = Math.max(0.0, Math.min(1.0, (x - left) / (right - left)));
    double firstTime = samples.get(0).time();
    double lastTime = samples.get(samples.size() - 1).time();
    if (lastTime <= firstTime) {
      return (int) Math.round(fraction * (samples.size() - 1));
    }
    double targetTime = firstTime + fraction * (lastTime - firstTime);
    int nearestIndex = 0;
    double nearestDistance = Double.POSITIVE_INFINITY;
    for (int index = 0; index < samples.size(); index++) {
      double distance = Math.abs(samples.get(index).time() - targetTime);
      if (distance < nearestDistance) {
        nearestDistance = distance;
        nearestIndex = index;
      }
    }
    return nearestIndex;
  }

  private String formatAxisValue(double value) {
    if (selectedCurve == Curve.POTENTIAL_ENERGY) {
      double magnitude = samples.stream()
          .mapToDouble(sample -> Math.abs(sample.potentialEnergy()))
          .max()
          .orElse(Math.abs(value));
      return formatEnergy(value, magnitude);
    }
    if (selectedCurve == Curve.POTENTIAL) {
      if (samples.isEmpty()) {
        return String.format(Locale.ROOT, "%+.2g V", value);
      }
      double magnitude = samples.stream()
          .mapToDouble(sample -> Math.abs(sample.potential()))
          .max()
          .orElse(Math.abs(value));
      if (magnitude >= 1_000.0) {
        return String.format(Locale.ROOT, "%+.2g kV", value / 1_000.0);
      }
      if (magnitude > 0.0 && magnitude < 1.0) {
        return String.format(Locale.ROOT, "%+.2g mV", value * 1_000.0);
      }
      return String.format(Locale.ROOT, "%+.2g V", value);
    }
    return String.format(Locale.ROOT, "%.2g", value);
  }

  private String formatEnergy(double value, double magnitude) {
    if (magnitude >= 1.0) {
      return String.format(Locale.ROOT, "%+.3g J", value);
    }
    if (magnitude >= 1e-3) {
      return String.format(Locale.ROOT, "%+.3g mJ", value * 1_000.0);
    }
    if (magnitude >= 1e-6) {
      return String.format(Locale.ROOT, "%+.3g µJ", value * 1_000_000.0);
    }
    if (magnitude >= 1e-9) {
      return String.format(Locale.ROOT, "%+.3g nJ", value * 1_000_000_000.0);
    }
    return String.format(Locale.ROOT, "%+.2e J", value);
  }

  private record PlotPoint(double x, double y, double value) {
  }
}
