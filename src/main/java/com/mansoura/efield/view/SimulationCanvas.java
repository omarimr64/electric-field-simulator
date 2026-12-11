package com.mansoura.efield.view;

import com.mansoura.efield.model.FieldEngine;
import com.mansoura.efield.model.FieldSample;
import com.mansoura.efield.model.OriginMode;
import com.mansoura.efield.model.PointCharge;
import com.mansoura.efield.model.TestParticle;
import com.mansoura.efield.model.Vector;
import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.Color;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;

import java.util.List;

public class SimulationCanvas extends Canvas {

  public static final double DEFAULT_PIXELS_PER_METER = 100.0;
  public static final double PIXELS_PER_METER = DEFAULT_PIXELS_PER_METER;
  public static final double CHARGE_RADIUS_PX = 16.0;
  public static final double PARTICLE_RADIUS_PX = 5.5;
  public static final double GRID_SPACING_PX = 28.0;
  private static final double FIELD_LINE_ARROW_SPACING_PX = 100.0;
  private static final double VECTOR_ARROW_LENGTH_PX = 18.0;
  private static final double UNIT_CHARGE_COULOMBS = 1e-6;
  private static final Color VIRIDIS_INDIGO = Color.rgb(59, 82, 139, 0.72);
  private static final Color VIRIDIS_TEAL = Color.rgb(33, 145, 140, 0.85);
  private static final Color VIRIDIS_GREEN = Color.rgb(94, 201, 98, 0.95);
  private static final Color VIRIDIS_YELLOW = Color.rgb(253, 231, 37, 1.0);
  private static final LinearGradient VIRIDIS_GRADIENT = new LinearGradient(
          0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
          new Stop(0.0, Color.web("#3b528b")),
          new Stop(0.35, Color.web("#21918c")),
          new Stop(0.70, Color.web("#5ec962")),
          new Stop(1.0, Color.web("#fde725")));

  private OriginMode originMode = OriginMode.CENTER;
  private double pixelsPerMeter = DEFAULT_PIXELS_PER_METER;
  private PointCharge highlightedCharge;
  private TestParticle highlightedParticle;
  private Vector launchStart;
  private Vector launchCursor;
  private double launchSpeed;
  private Color launchColor = Color.rgb(56, 189, 248);
  private Vector probePosition;
  private Vector probeField;
  private double probePotential;

  public SimulationCanvas(double widthPx, double heightPx) {
    super(widthPx, heightPx);
  }

  public OriginMode getOriginMode() {
    return originMode;
  }

  public void setOriginMode(OriginMode originMode) {
    if (originMode == null) {
      throw new IllegalArgumentException("Origin mode must not be null.");
    }
    this.originMode = originMode;
  }

  public double getPixelsPerMeter() {
    return pixelsPerMeter;
  }

  public void setPixelsPerMeter(double pixelsPerMeter) {
    if (!Double.isFinite(pixelsPerMeter)) {
      throw new IllegalArgumentException("Pixels per meter must be finite.");
    }
    this.pixelsPerMeter = clamp(pixelsPerMeter, 25.0, 2500.0);
  }

  public boolean isMillimeterMode() {
    return pixelsPerMeter >= 300.0;
  }

  public void setHighlightedCharge(PointCharge charge) {
    highlightedCharge = charge;
  }

  public void setHighlightedParticle(TestParticle particle) {
    highlightedParticle = particle;
  }

  public double getOriginX(double width) {
    return switch (originMode) {
      case CENTER -> width / 2.0;
      case CENTER_LEFT, UP_LEFT, DOWN_LEFT -> 0.0;
      case CENTER_RIGHT, UP_RIGHT, DOWN_RIGHT -> width;
    };
  }

  public double getOriginY(double height) {
    return switch (originMode) {
      case CENTER, CENTER_LEFT, CENTER_RIGHT -> height / 2.0;
      case UP_LEFT, UP_RIGHT -> 0.0;
      case DOWN_LEFT, DOWN_RIGHT -> height;
    };
  }

  public void render(List<PointCharge> charges, List<List<Vector>> fieldLines,
                     List<FieldSample> fieldSamples, boolean vectorFieldMode) {
    render(charges, fieldLines, fieldSamples, vectorFieldMode, List.of());
  }

  public void render(List<PointCharge> charges, List<List<Vector>> fieldLines,
                     List<FieldSample> fieldSamples, boolean vectorFieldMode, List<TestParticle> particles) {
    GraphicsContext gc = getGraphicsContext2D();
    double width = getWidth();
    double height = getHeight();

    gc.setGlobalAlpha(1.0);
    gc.setFill(Color.BLACK);
    gc.fillRect(0, 0, width, height);

    if (!vectorFieldMode || charges.isEmpty()) {
      drawDotGrid(gc, width, height);
    }
    drawAxes(gc, width, height);

    if (vectorFieldMode) {
      drawVectorField(gc, charges, fieldSamples);
    } else {
      drawFieldLines(gc, fieldLines);
    }
    drawEquipotentialLines(gc);
    for (PointCharge charge : charges) {
      drawCharge(gc, charge);
    }

    for (TestParticle particle : particles) {
      drawTestParticle(gc, particle);
    }
    if (launchStart != null && launchCursor != null) {
      drawLaunchPreview(gc);
    }

    if (vectorFieldMode) {
      drawVectorLegend(gc);
    }
    if (probePosition != null && probeField != null) {
      drawProbeOverlay(gc);
    }
  }

  public void setLaunchPreview(Vector start, Vector cursor, double speed) {
    setLaunchPreview(start, cursor, speed, Color.rgb(56, 189, 248));
  }

  public void setLaunchPreview(Vector start, Vector cursor, double speed, Color color) {
    if (color == null) {
      throw new IllegalArgumentException("Launch preview color must not be null.");
    }
    launchStart = start;
    launchCursor = cursor;
    launchSpeed = speed;
    launchColor = color;
  }

  public void clearLaunchPreview() {
    launchStart = null;
    launchCursor = null;
    launchSpeed = 0.0;
    launchColor = Color.rgb(56, 189, 248);
  }

  private void drawLaunchPreview(GraphicsContext gc) {
    double startX = toPixelX(launchStart.getX());
    double startY = toPixelY(launchStart.getY());
    double cursorX = toPixelX(launchCursor.getX());
    double cursorY = toPixelY(launchCursor.getY());
    double angle = Math.atan2(cursorY - startY, cursorX - startX);
    double headLength = 10.0;
    double headAngle = Math.toRadians(28);

    gc.save();
    try {
      gc.setStroke(launchColor.deriveColor(0, 1, 1, 0.9));
      gc.setFill(launchColor.deriveColor(0, 1, 1, 0.95));
      gc.setLineWidth(2.0);
      gc.setLineCap(StrokeLineCap.ROUND);
      gc.setLineDashes(7.0, 5.0);
      gc.strokeLine(startX, startY, cursorX, cursorY);
      gc.setLineDashes();
      double wing1X = cursorX - headLength * Math.cos(angle - headAngle);
      double wing1Y = cursorY - headLength * Math.sin(angle - headAngle);
      double wing2X = cursorX - headLength * Math.cos(angle + headAngle);
      double wing2Y = cursorY - headLength * Math.sin(angle + headAngle);
      gc.strokeLine(wing1X, wing1Y, cursorX, cursorY);
      gc.strokeLine(wing2X, wing2Y, cursorX, cursorY);
      gc.setFont(Font.font("Consolas", 12));
      gc.setTextAlign(TextAlignment.LEFT);
      gc.setTextBaseline(VPos.BOTTOM);
      gc.fillText(String.format(java.util.Locale.ROOT, "v₀: %.2e m/s", launchSpeed),
              cursorX + 8, cursorY - 8);
    } finally {
      gc.restore();
    }
  }

  private void drawTestParticle(GraphicsContext gc, TestParticle particle) {
    List<Vector> trail = List.copyOf(particle.getTrail());
    if (trail.size() > 1) {
      gc.save();
      try {
        gc.setLineCap(StrokeLineCap.ROUND);
        for (int i = 1; i < trail.size(); i++) {
          double progress = (double) i / (trail.size() - 1);
          gc.setStroke(particle.getTrailColor().deriveColor(0, 1, 1, 0.85 * progress));
          gc.setLineWidth(0.5 + 2.0 * progress);
          Vector previous = trail.get(i - 1);
          Vector current = trail.get(i);
          gc.strokeLine(toPixelX(previous.getX()), toPixelY(previous.getY()),
                  toPixelX(current.getX()), toPixelY(current.getY()));
        }
      } finally {
        gc.restore();
      }
    }

    if (!particle.isActive() && !particle.isCaptured()) {
      return;
    }

    double x = toPixelX(particle.getPosition().getX());
    double y = toPixelY(particle.getPosition().getY());
    double haloRadius = 14.0;
    gc.setFill(new RadialGradient(0, 0, x, y, haloRadius, false, CycleMethod.NO_CYCLE,
            new Stop(0, particle.getTrailColor().deriveColor(0, 1, 1, 0.34)),
            new Stop(1, particle.getTrailColor().deriveColor(0, 1, 1, 0))));
    gc.fillOval(x - haloRadius, y - haloRadius, haloRadius * 2, haloRadius * 2);

    double radius = PARTICLE_RADIUS_PX;
    gc.setFill(new RadialGradient(-45, 0.3, x, y, radius, false, CycleMethod.NO_CYCLE,
            new Stop(0, Color.web("#e0f2fe")),
            new Stop(0.4, particle.getTrailColor()),
            new Stop(1, Color.web("#0369a1"))));
    gc.fillOval(x - radius, y - radius, radius * 2, radius * 2);
    if (particle == highlightedParticle) {
      double selectionRadius = PARTICLE_RADIUS_PX + 4.5;
      gc.save();
      try {
        gc.setStroke(Color.rgb(56, 189, 248, 0.80));
        gc.setLineWidth(1.0);
        gc.setLineDashes(3.0, 3.0);
        gc.strokeOval(x - selectionRadius, y - selectionRadius,
                selectionRadius * 2, selectionRadius * 2);
      } finally {
        gc.restore();
      }
    }
    gc.setFill(Color.web("#e0f2fe"));
    gc.setFont(Font.font("Inter", 10));
    gc.setTextAlign(TextAlignment.LEFT);
    gc.setTextBaseline(VPos.CENTER);
    gc.fillText(particle.getName(), x + radius + 4, y);
  }

  public void setProbeReading(Vector position, Vector field, double potential) {
    probePosition = position;
    probeField = field;
    probePotential = potential;
  }

  public void clearProbeReading() {
    probePosition = null;
    probeField = null;
  }

  private void drawDotGrid(GraphicsContext gc, double width, double height) {
    double originX = getOriginX(width);
    double originY = getOriginY(height);
    gc.setFill(Color.rgb(255, 255, 255, 0.22));
    int verticalSteps = (int) Math.ceil(Math.max(originY, height - originY) / GRID_SPACING_PX);
    int horizontalSteps = (int) Math.ceil(Math.max(originX, width - originX) / GRID_SPACING_PX);
    for (int row = -verticalSteps; row <= verticalSteps; row++) {
      double y = originY + row * GRID_SPACING_PX;
      if (y < 0 || y > height) {
        continue;
      }
      for (int column = -horizontalSteps; column <= horizontalSteps; column++) {
        double x = originX + column * GRID_SPACING_PX;
        if (x < 0 || x > width) {
          continue;
        }
        gc.fillOval(x - 1.0, y - 1.0, 2.0, 2.0);
      }
    }
  }

  private void drawAxes(GraphicsContext gc, double width, double height) {
    gc.save();
    try {
      double originX = getOriginX(width);
      double originY = getOriginY(height);
      gc.setStroke(Color.rgb(255, 255, 255, 0.42));
      gc.setLineWidth(1.2);
      gc.strokeLine(originX, 0, originX, height);
      gc.strokeLine(0, originY, width, originY);

      gc.setFont(Font.font("Inter", 10));
      gc.setTextBaseline(VPos.TOP);
      gc.setTextAlign(TextAlignment.CENTER);
      gc.setStroke(Color.rgb(228, 228, 231, 0.55));
      gc.setFill(Color.rgb(228, 228, 231, 0.78));
      gc.setLineWidth(1.0);

      double unitsPerMeter = isMillimeterMode() ? 1000.0 : 1.0;
      double tickStep = isMillimeterMode()
              ? pixelsPerMeter < 700.0 ? 100.0 : pixelsPerMeter < 1400.0 ? 50.0 : 20.0
              : pixelsPerMeter < 60.0 ? 2.0 : pixelsPerMeter < 180.0 ? 1.0 : 0.5;
      double tickStepMeters = tickStep / unitsPerMeter;
      String unitLabel = isMillimeterMode() ? "mm" : "m";
      int firstXTick = (int) Math.ceil((-originX / pixelsPerMeter) / tickStepMeters);
      int lastXTick = (int) Math.floor(((width - originX) / pixelsPerMeter) / tickStepMeters);
      for (int tick = firstXTick; tick <= lastXTick; tick++) {
        if (tick == 0) {
          continue;
        }
        double tickValue = tick * tickStep;
        double x = originX + tick * tickStepMeters * pixelsPerMeter;
        gc.strokeLine(x, originY - 4, x, originY + 4);
        double labelY = originY <= 18 ? originY + 6 : originY - 16;
        labelY = clamp(labelY, 0, Math.max(0, height - 12));
        double labelX = clamp(x, 20, Math.max(20, width - 20));
        gc.fillText(formatAxisTick(tickValue, unitLabel), labelX, labelY);
      }

      int firstYTick = (int) Math.ceil(((originY - height) / pixelsPerMeter) / tickStepMeters);
      int lastYTick = (int) Math.floor((originY / pixelsPerMeter) / tickStepMeters);
      gc.setTextAlign(originX < 36 ? TextAlignment.LEFT : TextAlignment.RIGHT);
      for (int tick = firstYTick; tick <= lastYTick; tick++) {
        if (tick == 0) {
          continue;
        }
        double tickValue = tick * tickStep;
        double y = originY - tick * tickStepMeters * pixelsPerMeter;
        gc.strokeLine(originX - 4, y, originX + 4, y);
        double labelX = originX < 36 ? originX + 8 : originX - 8;
        double labelY = clamp(y - 6, 0, Math.max(0, height - 12));
        gc.fillText(formatAxisTick(tickValue, unitLabel), labelX, labelY);
      }

      gc.setFill(Color.web("#f4f4f5"));
      gc.fillOval(originX - 3.5, originY - 3.5, 7.0, 7.0);
      gc.setStroke(Color.web("#18181b"));
      gc.setLineWidth(1.0);
      gc.strokeOval(originX - 3.5, originY - 3.5, 7.0, 7.0);
      gc.setFill(Color.web("#f4f4f5"));
      gc.setTextAlign(originX < width / 2.0 ? TextAlignment.LEFT : TextAlignment.RIGHT);
      double originLabelX = originX < width / 2.0 ? originX + 7 : originX - 7;
      double originLabelY = originY < height / 2.0 ? originY + 7 : originY - 17;
      gc.fillText("(0, 0)", originLabelX, clamp(originLabelY, 0, Math.max(0, height - 12)));
    } finally {
      gc.restore();
    }
  }

  private String formatAxisTick(double value, String unit) {
    String formatted = value == Math.rint(value)
            ? Long.toString((long) value)
            : String.format(java.util.Locale.ROOT, "%.1f", value);
    return formatted + unit;
  }

  private void drawFieldLines(GraphicsContext gc, List<List<Vector>> fieldLines) {
    gc.setStroke(Color.web("#38bdf8"));
    gc.setFill(Color.web("#38bdf8"));
    gc.setLineWidth(1.5);

    for (List<Vector> path : fieldLines) {
      if (path.size() < 2) {
        continue;
      }

      gc.beginPath();
      Vector start = path.get(0);
      gc.moveTo(toPixelX(start.getX()), toPixelY(start.getY()));

      for (int i = 1; i < path.size(); i++) {
        Vector point = path.get(i);
        gc.lineTo(toPixelX(point.getX()), toPixelY(point.getY()));
      }
      gc.stroke();
      drawArrowsAlongPath(gc, path);
    }
  }

  private void drawVectorField(GraphicsContext gc, List<PointCharge> charges,
                               List<FieldSample> fieldSamples) {
    gc.setLineWidth(1.4);
    gc.setLineCap(StrokeLineCap.ROUND);
    double eHalf = (FieldEngine.K * UNIT_CHARGE_COULOMBS) / Math.pow(1.2, 2);
    for (FieldSample sample : fieldSamples) {
      double x = toPixelX(sample.position().getX());
      double y = toPixelY(sample.position().getY());
      boolean insideCharge = isInsideCharge(x, y, charges);
      double magnitude = sample.field().magnitude();
      if (insideCharge || magnitude == 0.0 || !Double.isFinite(magnitude)) {
        continue;
      }

      double intensity = clamp(Math.pow(magnitude / (magnitude + eHalf), 0.65), 0.0, 1.0);
      Color color = vectorColor(intensity);
      gc.setStroke(color);
      gc.setFill(color);
      gc.fillOval(x - 1.2, y - 1.2, 2.4, 2.4);
      drawVectorArrow(gc, x, y,
              Math.atan2(-sample.field().getY(), sample.field().getX()));
    }
    gc.setGlobalAlpha(1.0);
  }

  private Color vectorColor(double intensity) {
    if (intensity < 0.35) {
      return VIRIDIS_INDIGO.interpolate(VIRIDIS_TEAL, intensity / 0.35);
    }
    if (intensity < 0.70) {
      return VIRIDIS_TEAL.interpolate(VIRIDIS_GREEN, (intensity - 0.35) / 0.35);
    }
    return VIRIDIS_GREEN.interpolate(VIRIDIS_YELLOW, (intensity - 0.70) / 0.30);
  }

  private void drawVectorArrow(GraphicsContext gc, double tailX, double tailY, double angle) {
    double tipX = tailX + VECTOR_ARROW_LENGTH_PX * Math.cos(angle);
    double tipY = tailY + VECTOR_ARROW_LENGTH_PX * Math.sin(angle);
    double wingLength = 5.0;
    double wingAngle = Math.toRadians(28);

    double wing1X = tipX - wingLength * Math.cos(angle - wingAngle);
    double wing1Y = tipY - wingLength * Math.sin(angle - wingAngle);
    double wing2X = tipX - wingLength * Math.cos(angle + wingAngle);
    double wing2Y = tipY - wingLength * Math.sin(angle + wingAngle);

    gc.strokeLine(tailX, tailY, tipX, tipY);
    gc.strokeLine(wing1X, wing1Y, tipX, tipY);
    gc.strokeLine(wing2X, wing2Y, tipX, tipY);
  }

  private boolean isInsideCharge(double x, double y, List<PointCharge> charges) {
    for (PointCharge charge : charges) {
      double chargeX = toPixelX(charge.getPosition().getX());
      double chargeY = toPixelY(charge.getPosition().getY());
      if (Math.hypot(x - chargeX, y - chargeY) < getChargeRadiusPx(charge) + 6.0) {
        return true;
      }
    }
    return false;
  }

  private void drawArrowsAlongPath(GraphicsContext gc, List<Vector> path) {
    double distanceAlongPath = 0.0;
    double nextArrowDistance = FIELD_LINE_ARROW_SPACING_PX / 2.0;
    int arrowsDrawn = 0;

    for (int i = 1; i < path.size(); i++) {
      Vector previous = path.get(i - 1);
      Vector current = path.get(i);
      double x1 = toPixelX(previous.getX());
      double y1 = toPixelY(previous.getY());
      double x2 = toPixelX(current.getX());
      double y2 = toPixelY(current.getY());
      double segmentLength = Math.hypot(x2 - x1, y2 - y1);

      while (segmentLength > 0.0 && distanceAlongPath + segmentLength >= nextArrowDistance) {
        double segmentOffset = nextArrowDistance - distanceAlongPath;
        double ratio = segmentOffset / segmentLength;
        double arrowX = x1 + (x2 - x1) * ratio;
        double arrowY = y1 + (y2 - y1) * ratio;
        drawArrowHead(gc, arrowX, arrowY, Math.atan2(y2 - y1, x2 - x1));
        arrowsDrawn++;
        nextArrowDistance += FIELD_LINE_ARROW_SPACING_PX;
      }

      distanceAlongPath += segmentLength;
    }

    if (arrowsDrawn == 0 && distanceAlongPath > CHARGE_RADIUS_PX * 2.5) {
      int mid = path.size() / 2;
      Vector previous = path.get(mid - 1);
      Vector current = path.get(mid);
      double x1 = toPixelX(previous.getX());
      double y1 = toPixelY(previous.getY());
      double x2 = toPixelX(current.getX());
      double y2 = toPixelY(current.getY());
      drawArrowHead(gc, x1, y1, Math.atan2(y2 - y1, x2 - x1));
    }
  }

  public static double getChargeRadiusPx(PointCharge charge) {
    double chargeUnits = Math.abs(charge.getCharge()) / UNIT_CHARGE_COULOMBS;
    double scale = 1.0 + 0.04 * Math.min(9.0, Math.max(0.0, chargeUnits - 1.0));
    return CHARGE_RADIUS_PX * scale;
  }

  private void drawCharge(GraphicsContext gc, PointCharge charge) {
    double px = toPixelX(charge.getPosition().getX());
    double py = toPixelY(charge.getPosition().getY());
    double radius = getChargeRadiusPx(charge);
    boolean isPositive = charge.getCharge() > 0;
    double chargeUnits = Math.abs(charge.getCharge()) / UNIT_CHARGE_COULOMBS;
    double haloRadius = CHARGE_RADIUS_PX * 3.8 * (1.0 + 0.06 * Math.log1p(chargeUnits));

    RadialGradient halo = isPositive
            ? new RadialGradient(0, 0, px, py, haloRadius, false, CycleMethod.NO_CYCLE,
            new Stop(0.0, Color.rgb(239, 68, 68, 0.55)),
            new Stop(0.45, Color.rgb(220, 38, 38, 0.18)),
            new Stop(1.0, Color.rgb(220, 38, 38, 0.0)))
            : new RadialGradient(0, 0, px, py, haloRadius, false, CycleMethod.NO_CYCLE,
            new Stop(0.0, Color.rgb(59, 130, 246, 0.60)),
            new Stop(0.45, Color.rgb(37, 99, 235, 0.20)),
            new Stop(1.0, Color.rgb(37, 99, 235, 0.0)));
    gc.setFill(halo);
    gc.fillOval(px - haloRadius, py - haloRadius, haloRadius * 2, haloRadius * 2);

    RadialGradient sphere = isPositive
            ? new RadialGradient(-45, 0.35, px, py, radius, false, CycleMethod.NO_CYCLE,
            new Stop(0.0, Color.web("#fca5a5")),
            new Stop(0.35, Color.web("#ef4444")),
            new Stop(1.0, Color.web("#991b1b")))
            : new RadialGradient(-45, 0.35, px, py, radius, false, CycleMethod.NO_CYCLE,
            new Stop(0.0, Color.web("#93c5fd")),
            new Stop(0.35, Color.web("#2563eb")),
            new Stop(1.0, Color.web("#1e3a8a")));
    gc.setFill(sphere);
    gc.fillOval(px - radius, py - radius, radius * 2, radius * 2);

    if (charge == highlightedCharge) {
      double selectionRadius = radius + 4.0;
      gc.setStroke(Color.rgb(255, 255, 255, 0.65));
      gc.setLineWidth(1.0);
      gc.setLineDashes(3.0, 3.0);
      gc.strokeOval(px - selectionRadius, py - selectionRadius,
              selectionRadius * 2, selectionRadius * 2);
      gc.setLineDashes();
    }

    double symbolHalfLength = radius * 0.32;
    gc.setStroke(Color.WHITE);
    gc.setLineWidth(2.2);
    gc.setLineCap(StrokeLineCap.ROUND);
    gc.strokeLine(px - symbolHalfLength, py, px + symbolHalfLength, py);
    if (isPositive) {
      gc.strokeLine(px, py - symbolHalfLength, px, py + symbolHalfLength);
    }

    gc.setFill(Color.web("#e4e4e7"));
    gc.setFont(Font.font("Inter", 11.5));
    gc.setTextAlign(TextAlignment.CENTER);
    gc.setTextBaseline(VPos.TOP);
    gc.fillText(formatChargeLabel(charge.getCharge()), px, py + radius + 6);
  }

  private String formatChargeLabel(double chargeCoulombs) {
    double magnitude = Math.abs(chargeCoulombs);
    double displayValue;
    String unit;
    if (magnitude >= 1.0) {
      displayValue = chargeCoulombs;
      unit = "C";
    } else if (magnitude >= 1e-3) {
      displayValue = chargeCoulombs * 1e3;
      unit = "mC";
    } else if (magnitude >= 1e-6) {
      displayValue = chargeCoulombs * 1e6;
      unit = "µC";
    } else {
      displayValue = chargeCoulombs * 1e9;
      unit = "nC";
    }
    return String.format(java.util.Locale.ROOT, "%+.2g %s", displayValue, unit);
  }

  private void drawProbeOverlay(GraphicsContext gc) {
    double x = toPixelX(probePosition.getX());
    double y = toPixelY(probePosition.getY());

    gc.setStroke(Color.rgb(228, 228, 231, 0.75));
    gc.setLineWidth(1.2);
    gc.strokeOval(x - 3.5, y - 3.5, 7.0, 7.0);

    int lineCount = 4;
    double lineHeight = 16.0;
    double verticalPadding = 10.0;
    double cardWidth = 350;
    double cardHeight = verticalPadding * 2 + lineCount * lineHeight;
    double cardX = 12;
    double cardY = getHeight() - cardHeight - 12;
    gc.setFill(Color.rgb(24, 24, 27, 0.85));
    gc.fillRoundRect(cardX, cardY, cardWidth, cardHeight, 10, 10);
    gc.setStroke(Color.web("#3f3f46"));
    gc.setLineWidth(1.0);
    gc.strokeRoundRect(cardX, cardY, cardWidth, cardHeight, 10, 10);

    gc.setFill(Color.web("#e4e4e7"));
    gc.setFont(Font.font("Consolas", 13));
    gc.setTextAlign(TextAlignment.LEFT);
    gc.setTextBaseline(VPos.TOP);
    double textX = cardX + 12;
    double textY = cardY + verticalPadding;
    double positionScale = isMillimeterMode() ? 1000.0 : 1.0;
    String positionUnit = isMillimeterMode() ? "mm" : "m";
    gc.fillText(String.format(java.util.Locale.ROOT, "Pos: (%.2f %s, %.2f %s)",
            probePosition.getX() * positionScale, positionUnit,
            probePosition.getY() * positionScale, positionUnit), textX, textY);
    gc.fillText(String.format(java.util.Locale.ROOT, "Ex: %+.3e N/C | Ey: %+.3e N/C",
            probeField.getX(), probeField.getY()), textX, textY + lineHeight);
    gc.fillText(String.format(java.util.Locale.ROOT, "|E|: %.3e N/C",
            probeField.magnitude()), textX, textY + lineHeight * 2);
    gc.fillText(String.format(java.util.Locale.ROOT, "V: %+.3e V", probePotential),
            textX, textY + lineHeight * 3);
  }

  private void drawVectorLegend(GraphicsContext gc) {
    double eMax = (FieldEngine.K * UNIT_CHARGE_COULOMBS)
            / Math.pow(CHARGE_RADIUS_PX / pixelsPerMeter, 2);
    double panelWidth = 300;
    double panelHeight = 52;
    double margin = 12;
    double panelX = getWidth() - panelWidth - margin;
    double panelY = getHeight() - panelHeight - margin;
    double barX = panelX + 10;
    double barY = panelY + 10;
    double barWidth = panelWidth - 20;
    double barHeight = 8;

    gc.setFill(Color.rgb(24, 24, 27, 0.85));
    gc.fillRoundRect(panelX, panelY, panelWidth, panelHeight, 8, 8);
    gc.setStroke(Color.web("#3f3f46"));
    gc.setLineWidth(1.0);
    gc.strokeRoundRect(panelX, panelY, panelWidth, panelHeight, 8, 8);
    gc.setFill(VIRIDIS_GRADIENT);
    gc.fillRoundRect(barX, barY, barWidth, barHeight, 4, 4);

    gc.setStroke(Color.rgb(255, 255, 255, 0.75));
    gc.setLineWidth(1.0);
    gc.strokeLine(barX, barY - 2, barX, barY + barHeight + 2);
    gc.strokeLine(barX + barWidth / 2, barY - 2,
            barX + barWidth / 2, barY + barHeight + 2);
    gc.strokeLine(barX + barWidth, barY - 2,
            barX + barWidth, barY + barHeight + 2);

    gc.setFill(Color.web("#d4d4d8"));
    gc.setFont(Font.font("Inter", 12));
    gc.setTextBaseline(VPos.TOP);
    gc.setTextAlign(TextAlignment.LEFT);
    gc.fillText("0", barX, barY + 14);
    gc.setTextAlign(TextAlignment.CENTER);
    gc.fillText("E_half", barX + barWidth / 2, barY + 14);
    gc.setTextAlign(TextAlignment.RIGHT);
    gc.fillText(String.format(java.util.Locale.ROOT, "≥ E_max: %.2e N/C", eMax),
            barX + barWidth, barY + 14);
  }

  private void drawArrowHead(GraphicsContext gc, double x, double y, double angle) {
    double arrowLength = 8.0;
    double arrowAngle = Math.toRadians(28);

    double xArrow1 = x - arrowLength * Math.cos(angle - arrowAngle);
    double yArrow1 = y - arrowLength * Math.sin(angle - arrowAngle);
    double xArrow2 = x - arrowLength * Math.cos(angle + arrowAngle);
    double yArrow2 = y - arrowLength * Math.sin(angle + arrowAngle);

    gc.fillPolygon(new double[] { x, xArrow1, xArrow2 },
            new double[] { y, yArrow1, yArrow2 }, 3);
  }

  private double clamp(double value, double minimum, double maximum) {
    return Math.max(minimum, Math.min(maximum, value));
  }

  public double toPixelX(double metersX) {
    return getOriginX(getWidth()) + (metersX * pixelsPerMeter);
  }

  public double toPixelY(double metersY) {
    return getOriginY(getHeight()) - (metersY * pixelsPerMeter);
  }

  public double toMetersX(double pixelsX) {
    return (pixelsX - getOriginX(getWidth())) / pixelsPerMeter;
  }

  public double toMetersY(double pixelsY) {
    return (getOriginY(getHeight()) - pixelsY) / pixelsPerMeter;
  }
  private List<List<Vector>> equipotentialLines = List.of();

  public void setEquipotentialLines(List<List<Vector>> equipotentialLines) {
    this.equipotentialLines = equipotentialLines == null ? List.of() : equipotentialLines;
  }

  private void drawEquipotentialLines(GraphicsContext gc) {
    if (equipotentialLines == null || equipotentialLines.isEmpty()) {
      return;
    }
    gc.save();
    try {
      gc.setStroke(Color.web("#34d399", 0.85));
      gc.setLineWidth(1.3);
      gc.setLineDashes(6.0, 4.0);
      for (List<Vector> segment : equipotentialLines) {
        if (segment.size() < 2) {
          continue;
        }
        Vector p1 = segment.get(0);
        Vector p2 = segment.get(1);
        gc.strokeLine(toPixelX(p1.getX()), toPixelY(p1.getY()),
                toPixelX(p2.getX()), toPixelY(p2.getY()));
      }
    } finally {
      gc.restore();
    }
  }
}