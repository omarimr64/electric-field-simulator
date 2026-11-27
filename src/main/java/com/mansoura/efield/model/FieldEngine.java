package com.mansoura.efield.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class FieldEngine {
  // Coulomb's constant in SI units (N * m^2 / C^2)
  public static final double K = 8.9875517923e9;

  // Minimum distance threshold to prevent division by zero near point charges
  private static final double MIN_DISTANCE = 1e-3;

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

  // Calculates the net scalar electric potential (in Volts) at a given point.
  public double calculatePotentialAt(Vector point) {
    double totalPotential = 0.0;

    for (PointCharge q : charges) {
      double r = point.subtract(q.getPosition()).magnitude();
      if (r < MIN_DISTANCE) {
        continue;
      }
      totalPotential += (K * q.getCharge()) / r;
    }

    return totalPotential;
  }

  // Traces a single electric field line starting from a given point using Euler
  // method.
  public List<Vector> traceFieldLine(Vector startPoint, double stepSize, int maxSteps, double width, double height,
      boolean forward) {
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
      if (current.getX() < 0 || current.getX() > width || current.getY() < 0 || current.getY() > height) {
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