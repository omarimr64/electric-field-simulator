package com.mansoura.efield.model;

import javafx.scene.paint.Color;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class TestParticle {

  public static final double PARTICLE_SCALE = 1e12;
  public static final double ELEMENTARY_CHARGE_COULOMBS = 1.602e-19 * PARTICLE_SCALE;
  public static final double ELECTRON_CHARGE_COULOMBS = -ELEMENTARY_CHARGE_COULOMBS;
  public static final double ELECTRON_MASS_KG = 9.109e-31 * PARTICLE_SCALE;
  public static final double PROTON_MASS_KG = ELECTRON_MASS_KG * 24.0;
  public static final double TIME_SCALE = 1e-7;
  public static final int MAX_TRAIL_POSITIONS = 55;
  public static final int MAX_TELEMETRY_SAMPLES = 400;
  private static final Map<String, AtomicInteger> TYPE_NAME_COUNTERS = new ConcurrentHashMap<>();
  private static final AtomicInteger protonCounter = new AtomicInteger();
  private static final AtomicInteger customParticleCounter = new AtomicInteger();

  private Vector position;
  private Vector velocity;
  private Vector acceleration;
  private final double charge;
  private final double mass;
  private final String symbol;
  private final Color trailColor;
  private final Deque<Vector> trail = new ArrayDeque<>();
  private final List<TelemetrySample> telemetryHistory = new ArrayList<>();
  private String name;
  private boolean active = true;
  private boolean captured;
  private double elapsedTime;

  public record TelemetrySample(double time, double potential, double potentialEnergy,
      double speed, double acceleration) {
  }

  public TestParticle(Vector position, Vector velocity, double charge, double mass,
      String symbol, Color trailColor) {
    this(generatedName(getDefaultTypeName(symbol)), symbol, charge, mass, position, velocity, trailColor);
  }

  public TestParticle(Vector position, Vector velocity, double charge, double mass,
      String symbol, Color trailColor, String typeName) {
    this(generatedName(typeName), symbol, charge, mass, position, velocity, trailColor);
  }

  public TestParticle(String name, String symbol, double effectiveCharge, double effectiveMass,
      Vector position, Vector initialVelocity, Color color) {
    if (name == null || name.isBlank() || symbol == null || symbol.isBlank() || color == null
        || position == null || initialVelocity == null || !Double.isFinite(effectiveCharge)
        || !Double.isFinite(effectiveMass) || effectiveMass <= 0.0) {
      throw new IllegalArgumentException("Particle properties must be valid and mass must be positive.");
    }
    this.position = position;
    this.velocity = initialVelocity;
    this.acceleration = new Vector(0, 0);
    this.charge = effectiveCharge;
    this.mass = effectiveMass;
    this.symbol = symbol;
    this.trailColor = color;
    this.name = name.trim();
    trail.addLast(position);
  }

  public static TestParticle createElectron(Vector position, Vector initialVelocity) {
    return new TestParticle(position, initialVelocity, ELECTRON_CHARGE_COULOMBS,
        ELECTRON_MASS_KG, "e⁻", Color.web("#38bdf8"), "Electron");
  }

  public static TestParticle createProton(Vector position, Vector initialVelocity) {
    return new TestParticle(nextProtonName(), "p⁺", ELEMENTARY_CHARGE_COULOMBS,
        PROTON_MASS_KG, position, initialVelocity, Color.web("#f87171"));
  }

  public static String nextCustomParticleName() {
    return "Particle " + customParticleCounter.incrementAndGet();
  }

  public static void resetGeneratedParticleCounters() {
    protonCounter.set(0);
    customParticleCounter.set(0);
  }

  public Vector getPosition() {
    return position;
  }

  public Vector getVelocity() {
    return velocity;
  }

  public Vector getAcceleration() {
    return acceleration;
  }

  public double getCharge() {
    return charge;
  }

  public double getMass() {
    return mass;
  }

  public double getElapsedTime() {
    return elapsedTime;
  }

  public String getSymbol() {
    return symbol;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    if (name == null || name.isBlank()) {
      throw new IllegalArgumentException("Particle name must not be blank.");
    }
    this.name = name.trim();
  }

  public Color getTrailColor() {
    return trailColor;
  }

  public Deque<Vector> getTrail() {
    return new ArrayDeque<>(trail);
  }

  public List<TelemetrySample> getTelemetryHistory() {
    return Collections.unmodifiableList(new ArrayList<>(telemetryHistory));
  }

  public boolean isCaptured() {
    return captured;
  }

  void recordInitialTelemetry(double potential) {
    recordTelemetry(0.0, potential);
  }

  void recordCurrentTelemetry(double potential) {
    recordTelemetry(elapsedTime, potential);
  }

  private void recordTelemetry(double time, double potential) {
    double potentialEnergy = charge * potential;
    double speed = velocity.magnitude();
    double accelerationMagnitude = acceleration.magnitude();
    if (!Double.isFinite(time) || !Double.isFinite(potential)
        || !Double.isFinite(potentialEnergy)
        || !Double.isFinite(speed) || !Double.isFinite(accelerationMagnitude)) {
      throw new IllegalArgumentException("Telemetry values must be finite.");
    }
    telemetryHistory.add(new TelemetrySample(
        time, potential, potentialEnergy, speed, accelerationMagnitude));
    if (telemetryHistory.size() > MAX_TELEMETRY_SAMPLES) {
      telemetryHistory.remove(0);
    }
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean active) {
    this.active = active && !captured;
  }

  public void captureAt(Vector surfacePosition) {
    if (surfacePosition == null || !Double.isFinite(surfacePosition.getX())
        || !Double.isFinite(surfacePosition.getY())) {
      throw new IllegalArgumentException("Capture position must be finite.");
    }
    position = surfacePosition;
    velocity = new Vector(0, 0);
    acceleration = new Vector(0, 0);
    captured = true;
    active = false;
    appendTrailPosition(surfacePosition);
  }

  public void setPositionAndResetMotion(Vector position) {
    if (position == null || !Double.isFinite(position.getX()) || !Double.isFinite(position.getY())) {
      throw new IllegalArgumentException("Particle position must be finite.");
    }
    this.position = position;
    velocity = new Vector(0, 0);
    acceleration = new Vector(0, 0);
    trail.clear();
    trail.addLast(position);
  }

  public Vector predictPosition(double dt, Vector netField) {
    validateStep(dt, netField);
    Vector currentAcceleration = accelerationFrom(netField);
    return position.add(velocity.scale(dt)).add(currentAcceleration.scale(0.5 * dt * dt));
  }

  public void step(double dt, Vector netField) {
    step(dt, netField, netField);
  }

  public void step(double dt, Vector currentField, Vector nextField) {
    step(dt, currentField, nextField, 0.0);
  }

  public void step(double effectiveDt, Vector netField, double externalPotential) {
    step(effectiveDt, netField, netField, externalPotential);
  }

  public void step(double effectiveDt, Vector currentField, Vector nextField,
      double externalPotential) {
    if (captured || !active) {
      return;
    }
    validateStep(effectiveDt, currentField);
    validateStep(effectiveDt, nextField);

    Vector currentAcceleration = accelerationFrom(currentField);
    Vector nextPosition = position.add(velocity.scale(effectiveDt))
        .add(currentAcceleration.scale(0.5 * effectiveDt * effectiveDt));
    Vector nextAcceleration = accelerationFrom(nextField);
    velocity = velocity.add(currentAcceleration.add(nextAcceleration).scale(0.5 * effectiveDt));
    position = nextPosition;
    acceleration = nextAcceleration;
    elapsedTime += effectiveDt;
    appendTrailPosition(position);
    recordCurrentTelemetry(externalPotential);
  }

  void advanceToCapture(double effectiveDt, Vector currentField, Vector nextField) {
    validateStep(effectiveDt, currentField);
    validateStep(effectiveDt, nextField);
    Vector currentAcceleration = accelerationFrom(currentField);
    Vector nextAcceleration = accelerationFrom(nextField);
    velocity = velocity.add(currentAcceleration.add(nextAcceleration).scale(0.5 * effectiveDt));
    acceleration = nextAcceleration;
    elapsedTime += effectiveDt;
  }

  private Vector accelerationFrom(Vector netField) {
    return netField.scale(charge / mass);
  }

  private void appendTrailPosition(Vector nextPosition) {
    trail.addLast(nextPosition);
    while (trail.size() > MAX_TRAIL_POSITIONS) {
      trail.removeFirst();
    }
  }

  private void validateStep(double dt, Vector netField) {
    if (!Double.isFinite(dt) || dt < 0.0 || netField == null
        || !Double.isFinite(netField.getX()) || !Double.isFinite(netField.getY())) {
      throw new IllegalArgumentException("Particle timestep and field must be finite and valid.");
    }
  }

  private static String getDefaultTypeName(String symbol) {
    if ("e⁻".equals(symbol)) {
      return "Electron";
    }
    if ("p⁺".equals(symbol)) {
      return "Proton";
    }
    return "Test Particle";
  }

  private static String nextName(String typeName) {
    int number = TYPE_NAME_COUNTERS
        .computeIfAbsent(typeName, key -> new AtomicInteger())
        .incrementAndGet();
    return typeName + " " + number;
  }

  private static String generatedName(String typeName) {
    if (typeName == null || typeName.isBlank()) {
      throw new IllegalArgumentException("Particle type name must not be blank.");
    }
    String normalizedTypeName = typeName.trim();
    return "Proton".equals(normalizedTypeName)
        ? nextProtonName()
        : nextName(normalizedTypeName);
  }

  private static String nextProtonName() {
    return "Proton " + protonCounter.incrementAndGet();
  }
}
