package com.mansoura.efield.model;

import javafx.scene.paint.Color;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class TestParticle {

  public static final double PARTICLE_SCALE = 1e12;
  public static final double ELECTRON_CHARGE_COULOMBS = -1.602e-19 * PARTICLE_SCALE;
  public static final double ELECTRON_MASS_KG = 9.109e-31 * PARTICLE_SCALE;
  public static final double TIME_SCALE = 1e-7;
  public static final int MAX_TRAIL_POSITIONS = 55;
  private static final Map<String, AtomicInteger> TYPE_NAME_COUNTERS = new ConcurrentHashMap<>();

  private Vector position;
  private Vector velocity;
  private Vector acceleration;
  private final double charge;
  private final double mass;
  private final String symbol;
  private final Color trailColor;
  private final Deque<Vector> trail = new ArrayDeque<>();
  private String name;
  private boolean active = true;

  public TestParticle(Vector position, Vector velocity, double charge, double mass,
      String symbol, Color trailColor) {
    this(position, velocity, charge, mass, symbol, trailColor, getDefaultTypeName(symbol));
  }

  public TestParticle(Vector position, Vector velocity, double charge, double mass,
      String symbol, Color trailColor, String typeName) {
    if (position == null || velocity == null || symbol == null || trailColor == null
        || typeName == null || typeName.isBlank()
        || !Double.isFinite(charge) || !Double.isFinite(mass) || mass <= 0.0) {
      throw new IllegalArgumentException("Particle properties must be valid and mass must be positive.");
    }
    this.position = position;
    this.velocity = velocity;
    this.acceleration = new Vector(0, 0);
    this.charge = charge;
    this.mass = mass;
    this.symbol = symbol;
    this.trailColor = trailColor;
    name = nextName(typeName.trim());
    trail.addLast(position);
  }

  public static TestParticle createElectron(Vector position, Vector initialVelocity) {
    return new TestParticle(position, initialVelocity, ELECTRON_CHARGE_COULOMBS,
        ELECTRON_MASS_KG, "e⁻", Color.web("#38bdf8"), "Electron");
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

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean active) {
    this.active = active;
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
    validateStep(dt, currentField);
    validateStep(dt, nextField);

    Vector currentAcceleration = accelerationFrom(currentField);
    Vector nextPosition = position.add(velocity.scale(dt))
        .add(currentAcceleration.scale(0.5 * dt * dt));
    Vector nextAcceleration = accelerationFrom(nextField);
    velocity = velocity.add(currentAcceleration.add(nextAcceleration).scale(0.5 * dt));
    position = nextPosition;
    acceleration = nextAcceleration;
    appendTrailPosition(position);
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
}
