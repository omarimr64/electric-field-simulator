package com.mansoura.efield.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class FieldEngine {
  // Coulomb's constant in SI units (N * m^2 / C^2)
  public static final double K = 8.9875517923e9;
  public static final int MIN_LINES_PER_CHARGE = 8;
  public static final int MAX_LINES_PER_CHARGE = 32;

  // Minimum distance threshold to prevent division by zero near point charges
  private static final double MIN_DISTANCE = 1e-3;
  private static final double REFERENCE_CHARGE_COULOMBS = 1e-6;

  private final List<PointCharge> charges = new ArrayList<>();

  public void addCharge(PointCharge charge) {
    charges.add(charge);
  }

  public void removeCharge(PointCharge charge) {
    charges.remove(charge);
  }

  public void clear() {
    charges.clear();
  }

  public List<PointCharge> getCharges() {
    return Collections.unmodifiableList(charges);
  }

  public int getFieldLineCount(PointCharge charge) {
    double magnitude = Math.abs(charge.getCharge());
    if (magnitude == 0.0) {
      return 0;
    }

    double smallestMagnitude = Double.POSITIVE_INFINITY;
    int activeChargeCount = 0;
    for (PointCharge activeCharge : charges) {
      double activeMagnitude = Math.abs(activeCharge.getCharge());
      if (activeMagnitude > 0.0) {
        smallestMagnitude = Math.min(smallestMagnitude, activeMagnitude);
        activeChargeCount++;
      }
    }

    double referenceMagnitude = activeChargeCount <= 1
        ? REFERENCE_CHARGE_COULOMBS
        : smallestMagnitude;
    double normalizedRatio = Math.max(1.0, magnitude / referenceMagnitude);
    double scaledLines = MIN_LINES_PER_CHARGE + 6.0 * Math.log(normalizedRatio);
    if (!Double.isFinite(scaledLines) || scaledLines >= MAX_LINES_PER_CHARGE) {
      return MAX_LINES_PER_CHARGE;
    }
    int lines = (int) Math.round(scaledLines);
    return Math.max(MIN_LINES_PER_CHARGE, Math.min(MAX_LINES_PER_CHARGE, lines));
  }

  // Calculates the net electric field vector (in N/C) at a given point using
  public Vector calculateFieldAt(Vector point) {
    Vector totalField = new Vector(0, 0);

    for (PointCharge q : charges) {
      Vector rVec = point.subtract(q.getPosition());
      double r = rVec.magnitude();

      // Skip calculation if the point is too close to the charge center
      if (r < MIN_DISTANCE) {
        continue;
      }

      // E = (k * q / r^2) * r_hat
      double magnitude = (K * q.getCharge()) / (r * r);
      Vector fieldContribution = rVec.normalize().scale(magnitude);
      totalField = totalField.add(fieldContribution);
    }

    return totalField;
  }

  public List<FieldSample> sampleField(double maxHalfWidth, double maxHalfHeight, double spacing) {
    if (!Double.isFinite(maxHalfWidth) || !Double.isFinite(maxHalfHeight) || !Double.isFinite(spacing)
        || maxHalfWidth < 0 || maxHalfHeight < 0 || spacing <= 0) {
      throw new IllegalArgumentException("Grid dimensions must be non-negative and spacing must be positive.");
    }

    List<FieldSample> samples = new ArrayList<>();
    int horizontalSteps = (int) Math.floor(maxHalfWidth / spacing);
    int verticalSteps = (int) Math.floor(maxHalfHeight / spacing);
    for (int row = -verticalSteps; row <= verticalSteps; row++) {
      double y = row * spacing;
      for (int column = -horizontalSteps; column <= horizontalSteps; column++) {
        double x = column * spacing;
        Vector position = new Vector(x, y);
        samples.add(new FieldSample(position, calculateFieldAt(position)));
      }
    }
    return samples;
  }

  public List<FieldSample> sampleField(double minX, double maxX, double minY, double maxY,
      double spacing) {
    if (!Double.isFinite(minX) || !Double.isFinite(maxX) || !Double.isFinite(minY)
        || !Double.isFinite(maxY) || !Double.isFinite(spacing)
        || minX > maxX || minY > maxY || spacing <= 0) {
      throw new IllegalArgumentException("Grid bounds must be finite and ordered, and spacing must be positive.");
    }

    List<FieldSample> samples = new ArrayList<>();
    int firstColumn = (int) Math.ceil(minX / spacing);
    int lastColumn = (int) Math.floor(maxX / spacing);
    int firstRow = (int) Math.ceil(minY / spacing);
    int lastRow = (int) Math.floor(maxY / spacing);
    for (int row = firstRow; row <= lastRow; row++) {
      double y = row * spacing;
      for (int column = firstColumn; column <= lastColumn; column++) {
        double x = column * spacing;
        Vector position = new Vector(x, y);
        samples.add(new FieldSample(position, calculateFieldAt(position)));
      }
    }
    return samples;
  }

  public double calculateElectricPotential(Vector point) {
    double totalPotential = 0.0;

    for (PointCharge q : charges) {
      double r = point.subtract(q.getPosition()).magnitude();
      r = Math.max(r, MIN_DISTANCE);
      totalPotential += (K * q.getCharge()) / r;
    }

    return totalPotential;
  }

  public double calculatePotentialAt(Vector point) {
    return calculateElectricPotential(point);
  }

  // Traces a single electric field line starting from a given point using Euler
  // method.
  public List<Vector> traceFieldLine(Vector startPoint, double stepSize, int maxSteps,
      double maxHalfWidth, double maxHalfHeight, boolean forward) {
    List<Vector> path = new ArrayList<>();
    Vector current = startPoint;
    path.add(current);

    double directionSign = forward ? 1.0 : -1.0;

    for (int i = 0; i < maxSteps; i++) {
      Vector eField = calculateFieldAt(current);
      double mag = eField.magnitude();

      if (mag < 1e-9) {
        break;
      }

      Vector direction = eField.normalize();
      current = current.add(direction.scale(stepSize * directionSign));
      path.add(current);

      // Stop if out of bounds
      if (Math.abs(current.getX()) > maxHalfWidth || Math.abs(current.getY()) > maxHalfHeight) {
        break;
      }

      // Stop if line hits an opposite charge
      boolean hitOppositeCharge = false;
      for (PointCharge q : charges) {
        boolean isTargetSink = forward ? (q.getCharge() < 0) : (q.getCharge() > 0);
        if (isTargetSink && current.subtract(q.getPosition()).magnitude() < MIN_DISTANCE) {
          hitOppositeCharge = true;
          break;
        }
      }
      if (hitOppositeCharge) {
        break;
      }
    }

    // If traced backward from a negative charge, reverse the list so points always
    // flow in the physical direction of E
    if (!forward) {
      java.util.Collections.reverse(path);
    }

    return path;
  }
}