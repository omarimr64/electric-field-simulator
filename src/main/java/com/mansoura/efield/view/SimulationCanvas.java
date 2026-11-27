package com.mansoura.efield.view;

import com.mansoura.efield.model.PointCharge;
import com.mansoura.efield.model.Vector;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;
import javafx.geometry.VPos;

import java.util.List;

public class SimulationCanvas extends Canvas {

  // Scale factor: 1 meter in Model = 100 pixels on screen
  public static final double PIXELS_PER_METER = 100.0;
  private static final double CHARGE_RADIUS_PX = 16.0;

  public SimulationCanvas(double widthPx, double heightPx) {
    super(widthPx, heightPx);
  }

  // Clears the canvas and redraws the background grid, field lines, and charges.
  public void render(List<PointCharge> charges, List<List<Vector>> fieldLines) {
    GraphicsContext gc = getGraphicsContext2D();
    double width = getWidth();
    double height = getHeight();

    // 1. Dark background
    gc.setFill(Color.web("#0f172a"));
    gc.fillRect(0, 0, width, height);

    // 2. Subtle reference grid (every 1 meter = 100 px)
    drawGrid(gc, width, height);

    // 3. Draw Electric Field Lines
    gc.setStroke(Color.web("#38bdf8")); // Cyan-blue lines
    gc.setLineWidth(1.5);
    for (List<Vector> path : fieldLines) {
      if (path.size() < 2)
        continue;

      gc.beginPath();
      Vector start = path.get(0);
      gc.moveTo(toPixelX(start.getX()), toPixelY(start.getY()));

      for (int i = 1; i < path.size(); i++) {
        Vector pt = path.get(i);
        gc.lineTo(toPixelX(pt.getX()), toPixelY(pt.getY()));
      }
      gc.stroke();
    }

    // 4. Draw Point Charges on top of lines
    for (PointCharge charge : charges) {
      drawCharge(gc, charge);
    }
  }

  private void drawGrid(GraphicsContext gc, double width, double height) {
    gc.setStroke(Color.web("#1e293b"));
    gc.setLineWidth(1.0);

    for (double x = 0; x <= width; x += PIXELS_PER_METER) {
      gc.strokeLine(x, 0, x, height);
    }
    for (double y = 0; y <= height; y += PIXELS_PER_METER) {
      gc.strokeLine(0, y, width, y);
    }
  }

  private void drawCharge(GraphicsContext gc, PointCharge charge) {
    double px = toPixelX(charge.getPosition().getX());
    double py = toPixelY(charge.getPosition().getY());
    boolean isPositive = charge.getCharge() > 0;

    // Circle fill
    gc.setFill(isPositive ? Color.web("#ef4444") : Color.web("#3b82f6"));
    gc.fillOval(px - CHARGE_RADIUS_PX, py - CHARGE_RADIUS_PX, CHARGE_RADIUS_PX * 2, CHARGE_RADIUS_PX * 2);

    // White border
    gc.setStroke(Color.WHITE);
    gc.setLineWidth(2.0);
    gc.strokeOval(px - CHARGE_RADIUS_PX, py - CHARGE_RADIUS_PX, CHARGE_RADIUS_PX * 2, CHARGE_RADIUS_PX * 2);

    // "+" or "-" sign in the center
    gc.setFill(Color.WHITE);
    gc.setFont(Font.font("Inter", 18));
    gc.setTextAlign(TextAlignment.CENTER);
    gc.setTextBaseline(VPos.CENTER);
    gc.fillText(isPositive ? "+" : "-", px, py);
  }

  // Coordinate conversion helpers
  public double toPixelX(double metersX) {
    return metersX * PIXELS_PER_METER;
  }

  public double toPixelY(double metersY) {
    return metersY * PIXELS_PER_METER;
  }

  public double toMetersX(double pixelsX) {
    return pixelsX / PIXELS_PER_METER;
  }

  public double toMetersY(double pixelsY) {
    return pixelsY / PIXELS_PER_METER;
  }
}