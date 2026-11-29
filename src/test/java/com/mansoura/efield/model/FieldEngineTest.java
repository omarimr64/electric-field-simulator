package com.mansoura.efield.model;

import junit.framework.TestCase;

public class FieldEngineTest extends TestCase {

  public void testElectricPotentialSumsContributionsFromAllCharges() {
    FieldEngine engine = new FieldEngine();
    engine.addCharge(new PointCharge(0, 0, 1e-6));
    engine.addCharge(new PointCharge(2, 0, -2e-6));

    double potential = engine.calculateElectricPotential(new Vector(1, 0));

    assertEquals(-FieldEngine.K * 1e-6, potential, 1e-9);
  }

  public void testElectricPotentialClampsDistanceNearCharge() {
    FieldEngine engine = new FieldEngine();
    engine.addCharge(new PointCharge(0, 0, 1e-6));

    double potential = engine.calculateElectricPotential(new Vector(0, 0));

    assertEquals(FieldEngine.K * 1e-6 / 1e-3, potential, 1e-6);
  }

  public void testElectricPotentialUsesUpdatedChargeMagnitude() {
    FieldEngine engine = new FieldEngine();
    PointCharge charge = new PointCharge(0, 0, 1e-6);
    engine.addCharge(charge);
    charge.setCharge(-2e-6);

    double potential = engine.calculateElectricPotential(new Vector(1, 0));

    assertEquals(-2 * FieldEngine.K * 1e-6, potential, 1e-9);
  }
}
