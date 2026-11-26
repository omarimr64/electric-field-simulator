package com.mansoura.efield.model;

public class Vector {
  private final double x;
  private final double y;

  public Vector(double x, double y) {
    this.x = x;
    this.y = y;
  }

  public double getX() {
    return x;
  }

  public double getY() {
    return y;
  }

  public Vector add(Vector other) {
    return new Vector(this.x + other.x, this.y + other.y);
  }

  public Vector subtract(Vector other) {
    return new Vector(this.x - other.x, this.y - other.y);
  }

  public Vector scale(double scalar) {
    return new Vector(this.x * scalar, this.y * scalar);
  }

  public double cross(Vector other) {
    return (this.x * other.y) - (this.y * other.x); //
  }

  public double dot(Vector other) {
    return (this.x * other.x) + (this.y * other.y);
  }

  public double magnitude() {
    return Math.hypot(x, y);
  }

  public Vector normalize() {
    double mag = magnitude();
    if (mag == 0)
      return new Vector(0, 0);
    return new Vector(x / mag, y / mag);
  }
}
