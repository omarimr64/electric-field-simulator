package com.mansoura.efield.model;

public enum OriginMode {
  CENTER("Center"),
  CENTER_LEFT("Center Left"),
  CENTER_RIGHT("Center Right"),
  UP_LEFT("Up Left"),
  UP_RIGHT("Up Right"),
  DOWN_LEFT("Down Left"),
  DOWN_RIGHT("Down Right");

  private final String label;

  OriginMode(String label) {
    this.label = label;
  }

  @Override
  public String toString() {
    return label;
  }
}