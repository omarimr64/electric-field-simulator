// PointCharge.java
package com.mansoura.efield.model;

public class PointCharge {
  private Vector position;
  private double chargeCoulombs;

  public PointCharge(double x, double y, double chargeCoulombs) {
    this.position = new Vector(x, y);
    this.chargeCoulombs = chargeCoulombs;
  }

  public Vector getPosition() {
    return position;
  }

  public void setPosition(double x, double y) {
    this.position = new Vector(x, y);
  }

  public double getCharge() {
    return chargeCoulombs;
  }

  public void setCharge(double chargeCoulombs) {
    this.chargeCoulombs = chargeCoulombs;
  }
}