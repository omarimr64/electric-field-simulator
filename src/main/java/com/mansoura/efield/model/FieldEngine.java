package com.mansoura.efield.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public class FieldEngine {
  // Coulomb's constant in SI units (N * m^2 / C^2)
  public static final double K = 8.9875517923e9;
  public static final int MIN_LINES_PER_CHARGE = 8;
  public static final int MAX_LINES_PER_CHARGE = 32;
  public static final double CHARGE_RADIUS_METERS = 0.16;
  public static final double PARTICLE_RADIUS_METERS = 0.055;
  static final double MIN_POTENTIAL_DISTANCE_METERS = 0.08;
  private static final double PARTICLE_BOUNDS_METERS = 50.0;
  private static final double PARTICLE_CAPTURE_RADIUS_METERS =
      CHARGE_RADIUS_METERS + PARTICLE_RADIUS_METERS;

  // Minimum distance threshold to prevent division by zero near point charges
  private static final double MIN_DISTANCE = 1e-3;
  private static final double MIN_INTERACTION_DIST_METERS = 0.08;
  private static final double PARTICLE_QUERY_EXCLUSION_METERS = 0.02;
  private static final double REFERENCE_CHARGE_COULOMBS = 1e-6;

  private final List<PointCharge> charges = new ArrayList<>();
  private final List<TestParticle> particles = new ArrayList<>();
  private double timeScale = 1.0;
  private double simulationTime;

  public double getTimeScale() {
    return timeScale;
  }

  public double getSimulationTime() {
    return simulationTime;
  }

  public void setTimeScale(double scale) {
    if (!Double.isFinite(scale)) {
      throw new IllegalArgumentException("Time scale must be finite.");
    }
    timeScale = Math.max(0.1, Math.min(5.0, scale));
  }

  public void addCharge(PointCharge charge) {
    charges.add(charge);
  }

  public void removeCharge(PointCharge charge) {
    charges.remove(charge);
  }

  public void clear() {
    clearCharges();
  }

  public void clearCharges() {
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
        samples.add(new FieldSample(position, calculateNetField(position)));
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
        samples.add(new FieldSample(position, calculateNetField(position)));
      }
    }
    return samples;
  }

  public double calculateElectricPotential(Vector point) {
    return calculateElectricPotential(point, null);
  }

  public double calculateElectricPotential(Vector point, TestParticle excludedParticle) {
    double totalPotential = 0.0;

    for (PointCharge q : charges) {
      double r = point.subtract(q.getPosition()).magnitude();
      r = Math.max(r, MIN_POTENTIAL_DISTANCE_METERS);
      totalPotential += (K * q.getCharge()) / r;
    }

    for (TestParticle particle : particles) {
      if (!particle.isActive() || particle == excludedParticle) {
        continue;
      }
      double r = point.subtract(particle.getPosition()).magnitude();
      r = Math.max(r, MIN_POTENTIAL_DISTANCE_METERS);
      totalPotential += (K * particle.getCharge()) / r;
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
      Vector eField = calculateNetField(current);
      double mag = eField.magnitude();

      if (mag < 1e-9) {
        break;
      }

      Vector direction = eField.normalize();
      Vector next = current.add(direction.scale(stepSize * directionSign));
      Vector coreIntersection = findCoreIntersection(current, next);
      current = coreIntersection == null ? next : coreIntersection;
      path.add(current);

      if (coreIntersection != null) {
        break;
      }

      // Stop if out of bounds
      if (Math.abs(current.getX()) > maxHalfWidth || Math.abs(current.getY()) > maxHalfHeight) {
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

  private Vector findCoreIntersection(Vector start, Vector end) {
    Vector firstIntersection = null;
    double firstIntersectionRatio = Double.POSITIVE_INFINITY;
    for (PointCharge charge : charges) {
      double intersectionRatio = getCoreIntersectionRatio(
          start, end, charge.getPosition(), CHARGE_RADIUS_METERS);
      if (intersectionRatio >= 0.0 && intersectionRatio < firstIntersectionRatio) {
        firstIntersectionRatio = intersectionRatio;
      }
    }
    for (TestParticle particle : particles) {
      if (!particle.isActive()) {
        continue;
      }
      double intersectionRatio = getCoreIntersectionRatio(
          start, end, particle.getPosition(), PARTICLE_RADIUS_METERS);
      if (intersectionRatio >= 0.0 && intersectionRatio < firstIntersectionRatio) {
        firstIntersectionRatio = intersectionRatio;
      }
    }
    if (firstIntersectionRatio == Double.POSITIVE_INFINITY) {
      return firstIntersection;
    }
    return start.add(end.subtract(start).scale(firstIntersectionRatio));
  }

  private double getCoreIntersectionRatio(Vector start, Vector end, Vector center, double radius) {
    Vector segment = end.subtract(start);
    Vector offset = start.subtract(center);
    double segmentLengthSquared = segment.dot(segment);
    if (segmentLengthSquared == 0.0) {
      return -1.0;
    }

    double startDistanceSquared = offset.dot(offset);
    double radiusSquared = radius * radius;
    double radialMotion = offset.dot(segment);
    if (startDistanceSquared < radiusSquared) {
      return radialMotion >= 0.0 ? -1.0 : 0.0;
    }
    if (Math.abs(startDistanceSquared - radiusSquared) < 1e-12 && radialMotion < 0.0) {
      return 0.0;
    }
    double linearTerm = 2.0 * offset.dot(segment);
    double constantTerm = startDistanceSquared - radiusSquared;
    double discriminant = linearTerm * linearTerm
        - 4.0 * segmentLengthSquared * constantTerm;
    if (discriminant < 0.0) {
      return -1.0;
    }

    double root = Math.sqrt(discriminant);
    double firstRoot = (-linearTerm - root) / (2.0 * segmentLengthSquared);
    double secondRoot = (-linearTerm + root) / (2.0 * segmentLengthSquared);
    if (firstRoot > 1e-9 && firstRoot <= 1.0) {
      return firstRoot;
    }
    if (secondRoot > 1e-9 && secondRoot <= 1.0) {
      return secondRoot;
    }
    return -1.0;
  }

  public void addParticle(TestParticle particle) {
    if (particle == null) {
      throw new IllegalArgumentException("Particle must not be null.");
    }
    particles.add(particle);
    particle.recordInitialTelemetry(
        calculateElectricPotential(particle.getPosition(), particle));
  }

  public void removeParticle(TestParticle particle) {
    particles.remove(particle);
  }

  public List<TestParticle> getParticles() {
    return Collections.unmodifiableList(particles);
  }

  public void clearParticles() {
    particles.clear();
    TestParticle.resetGeneratedParticleCounters();
  }

  public Vector calculateNetField(Vector point) {
    return calculateNetField(point, null);
  }

  public Vector calculateNetField(Vector point, TestParticle excludedParticle) {
    return calculateNetField(point, excludedParticle, null,
        PARTICLE_QUERY_EXCLUSION_METERS, 0.0);
  }

  public void stepParticles(double effectiveDt) {
    if (!Double.isFinite(effectiveDt) || effectiveDt < 0.0) {
      throw new IllegalArgumentException("Particle timestep must be finite and non-negative.");
    }
    if (effectiveDt == 0.0) {
      return;
    }
    int substeps = timeScale > 1.0 ? (int) Math.ceil(timeScale) : 1;
    double substepDt = effectiveDt / substeps;
    for (int step = 0; step < substeps; step++) {
      stepParticlesOnce(substepDt);
    }
    double nextSimulationTime = simulationTime + effectiveDt;
    if (!Double.isFinite(nextSimulationTime)) {
      throw new IllegalArgumentException("Accumulated simulation time must be finite.");
    }
    simulationTime = nextSimulationTime;
  }

  private void stepParticlesOnce(double dt) {
    List<TestParticle> activeParticles = particles.stream().filter(TestParticle::isActive).toList();
    Map<TestParticle, Vector> currentPositions = new IdentityHashMap<>();
    for (TestParticle particle : activeParticles) {
      currentPositions.put(particle, particle.getPosition());
    }

    Map<TestParticle, Vector> currentFields = new IdentityHashMap<>();
    for (TestParticle particle : activeParticles) {
      currentFields.put(particle, calculateNetField(particle.getPosition(), particle,
          currentPositions, 0.0, MIN_INTERACTION_DIST_METERS));
    }

    Map<TestParticle, Vector> predictedPositions = new IdentityHashMap<>();
    for (TestParticle particle : activeParticles) {
      predictedPositions.put(particle,
          particle.predictPosition(dt, currentFields.get(particle)));
    }

    Map<TestParticle, Vector> nextFields = new IdentityHashMap<>();
    for (TestParticle particle : activeParticles) {
      nextFields.put(particle, calculateNetField(predictedPositions.get(particle), particle,
          predictedPositions, 0.0, MIN_INTERACTION_DIST_METERS));
    }

    for (TestParticle particle : activeParticles) {
      Vector start = currentPositions.get(particle);
      Vector predictedPosition = predictedPositions.get(particle);
      CaptureContact contact = findChargeCapture(start, predictedPosition);
      if (contact != null) {
        Vector impactField = calculateNetField(contact.surfacePosition(), particle,
            predictedPositions, 0.0, MIN_INTERACTION_DIST_METERS);
        particle.advanceToCapture(dt * contact.segmentRatio(),
            currentFields.get(particle), impactField);
        particle.captureAt(contact.surfacePosition());
        particle.recordCurrentTelemetry(
            calculateElectricPotential(contact.surfacePosition(), particle));
      } else {
        particle.step(dt, currentFields.get(particle), nextFields.get(particle),
            calculateElectricPotential(predictedPosition, particle));
      }
      if (!particle.isCaptured() && isParticleOutOfBounds(particle.getPosition())) {
        particle.setActive(false);
      }
    }
  }

  private CaptureContact findChargeCapture(Vector start, Vector end) {
    PointCharge captureCharge = null;
    double captureRatio = Double.POSITIVE_INFINITY;
    for (PointCharge charge : charges) {
      double ratio = getSegmentCircleEntryRatio(
          start, end, charge.getPosition(), PARTICLE_CAPTURE_RADIUS_METERS);
      if (ratio >= 0.0 && ratio < captureRatio) {
        captureCharge = charge;
        captureRatio = ratio;
      }
    }
    if (captureCharge == null) {
      return null;
    }

    Vector center = captureCharge.getPosition();
    Vector intersection = start.add(end.subtract(start).scale(captureRatio));
    Vector radial = intersection.subtract(center);
    if (radial.magnitude() == 0.0) {
      radial = end.subtract(center);
    }
    if (radial.magnitude() == 0.0) {
      radial = start.subtract(center);
    }
    if (radial.magnitude() == 0.0) {
      radial = new Vector(1.0, 0.0);
    }
    Vector surfacePosition = center.add(radial.normalize()
        .scale(PARTICLE_CAPTURE_RADIUS_METERS));
    return new CaptureContact(captureRatio, surfacePosition);
  }

  private double getSegmentCircleEntryRatio(Vector start, Vector end, Vector center,
      double radius) {
    Vector segment = end.subtract(start);
    Vector offset = start.subtract(center);
    double segmentLengthSquared = segment.dot(segment);
    double constantTerm = offset.dot(offset) - radius * radius;
    if (constantTerm <= 0.0) {
      return 0.0;
    }
    if (segmentLengthSquared == 0.0) {
      return -1.0;
    }

    double linearTerm = 2.0 * offset.dot(segment);
    double discriminant = linearTerm * linearTerm
        - 4.0 * segmentLengthSquared * constantTerm;
    if (discriminant < 0.0) {
      return -1.0;
    }

    double ratio = (-linearTerm - Math.sqrt(discriminant))
        / (2.0 * segmentLengthSquared);
    return ratio >= 0.0 && ratio <= 1.0 ? ratio : -1.0;
  }

  private Vector calculateNetField(Vector point, TestParticle excludedParticle,
      Map<TestParticle, Vector> particlePositions, double minimumParticleDistance,
      double softeningDistance) {
    Vector totalField = calculateFieldAt(point);
    for (TestParticle particle : particles) {
      if (!particle.isActive() || particle == excludedParticle) {
        continue;
      }
      Vector sourcePosition = particlePositions == null
          ? particle.getPosition()
          : particlePositions.getOrDefault(particle, particle.getPosition());
      Vector displacement = point.subtract(sourcePosition);
      double distance = displacement.magnitude();
      if (distance == 0.0 || distance < minimumParticleDistance) {
        continue;
      }
      double effectiveDistance = Math.max(distance, softeningDistance);
      double magnitude = K * particle.getCharge() / (effectiveDistance * effectiveDistance);
      totalField = totalField.add(displacement.normalize().scale(magnitude));
    }
    return totalField;
  }

  private boolean isParticleOutOfBounds(Vector position) {
    return Math.abs(position.getX()) > PARTICLE_BOUNDS_METERS
        || Math.abs(position.getY()) > PARTICLE_BOUNDS_METERS;
  }

  private record CaptureContact(double segmentRatio, Vector surfacePosition) {
  }
}