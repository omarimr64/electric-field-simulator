package com.mansoura.efield.model;

import javafx.scene.paint.Color;
import junit.framework.TestCase;

public class TestParticleTest extends TestCase {

  public void testVelocityVerletUpdatesPositionVelocityAndAcceleration() {
    TestParticle particle = new TestParticle(
        new Vector(0, 0), new Vector(0, 0), 1.0, 1.0, "test", Color.CYAN);

    particle.step(1.0, new Vector(2, 0));

    assertEquals(1.0, particle.getPosition().getX(), 1e-12);
    assertEquals(2.0, particle.getVelocity().getX(), 1e-12);
    assertEquals(2.0, particle.getAcceleration().getX(), 1e-12);
    assertEquals(1.0, particle.getElapsedTime(), 1e-12);
    assertEquals(1.0, particle.getTelemetryHistory().get(0).time(), 1e-12);
  }

  public void testTrailIsCappedToRecentPositions() {
    TestParticle particle = new TestParticle(
        new Vector(0, 0), new Vector(1, 0), 0.0, 1.0, "test", Color.CYAN);

    for (int i = 0; i < TestParticle.MAX_TRAIL_POSITIONS + 10; i++) {
      particle.step(1.0, new Vector(0, 0));
    }

    assertEquals(TestParticle.MAX_TRAIL_POSITIONS, particle.getTrail().size());
    assertEquals(11.0, particle.getTrail().getFirst().getX(), 1e-12);
  }

  public void testElectronFactoryUsesNegativeChargeAndSymbol() {
    TestParticle electron = TestParticle.createElectron(new Vector(1, 2), new Vector(3, 4));

    assertTrue(electron.getCharge() < 0);
    assertEquals("e⁻", electron.getSymbol());
    assertTrue(electron.getName().startsWith("Electron "));
    assertEquals(3.0, electron.getVelocity().getX(), 0.0);
  }

  public void testParticleNamesAreSequentialPerExplicitType() {
    TestParticle first = new TestParticle(
        new Vector(0, 0), new Vector(0, 0), 1.0, 1.0, "p⁺", Color.RED, "Proton");
    TestParticle second = new TestParticle(
        new Vector(0, 0), new Vector(0, 0), 1.0, 1.0, "p⁺", Color.RED, "Proton");
    int firstNumber = Integer.parseInt(first.getName().substring("Proton ".length()));
    int secondNumber = Integer.parseInt(second.getName().substring("Proton ".length()));

    assertEquals(firstNumber + 1, secondNumber);
    first.setName("Proton Alpha");
    assertEquals("Proton Alpha", first.getName());
  }

  public void testProtonFactoryUsesPositiveChargeHeavierMassAndResettableNames() {
    TestParticle.resetGeneratedParticleCounters();
    TestParticle first = TestParticle.createProton(new Vector(0, 0), new Vector(0, 0));
    TestParticle second = new TestParticle(new Vector(0, 0), new Vector(0, 0),
        TestParticle.ELEMENTARY_CHARGE_COULOMBS, TestParticle.PROTON_MASS_KG,
        "p⁺", Color.web("#f87171"));

    assertEquals("Proton 1", first.getName());
    assertEquals("Proton 2", second.getName());
    assertTrue(first.getCharge() > 0.0);
    assertTrue(first.getMass() > TestParticle.ELECTRON_MASS_KG);

    FieldEngine engine = new FieldEngine();
    engine.addParticle(first);
    engine.clearParticles();
    assertEquals("Proton 1",
        TestParticle.createProton(new Vector(0, 0), new Vector(0, 0)).getName());
  }

  public void testGeneralParticleConstructorKeepsProvidedProperties() {
    TestParticle particle = new TestParticle("Custom", "q", -2.0, 3.0,
        new Vector(1, 2), new Vector(4, 5), Color.VIOLET);

    assertEquals("Custom", particle.getName());
    assertEquals("q", particle.getSymbol());
    assertEquals(-2.0, particle.getCharge(), 0.0);
    assertEquals(3.0, particle.getMass(), 0.0);
    assertEquals(1.0, particle.getPosition().getX(), 0.0);
    assertEquals(4.0, particle.getVelocity().getX(), 0.0);
    assertEquals(Color.VIOLET, particle.getTrailColor());
  }
}
