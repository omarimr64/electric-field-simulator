// PointCharge.java
package com.mansoura.efield.model;

public class PointCharge {
  private Vector position;
  private double charge; // in coulombs

  public PointCharge(double x, double y, double charge) {
    this.position = new Vector(x, y);
    this.charge = charge;
  }

  public Vector getPosition() {
    return position;
  }

  public void setPosition(double x, double y) {
    this.position = new Vector(x, y);
  }

  public double getCharge() {
    return charge;
  }

  public void setCharge(double charge) {
    this.charge = charge;
  }
}