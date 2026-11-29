package com.mansoura.efield.model;

import junit.framework.TestCase;

import java.util.List;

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

  public void testFieldLineCountUsesLogarithmicChargeRatio() {
    FieldEngine engine = new FieldEngine();
    PointCharge referenceCharge = new PointCharge(0, 0, 1e-6);
    PointCharge largerCharge = new PointCharge(1, 0, Math.exp(2) * 1e-6);
    engine.addCharge(referenceCharge);
    engine.addCharge(largerCharge);

    assertEquals(FieldEngine.MIN_LINES_PER_CHARGE, engine.getFieldLineCount(referenceCharge));
    assertEquals(20, engine.getFieldLineCount(largerCharge));
  }

  public void testFieldLineCountIsCappedForLargeSingleCharge() {
    FieldEngine engine = new FieldEngine();
    PointCharge charge = new PointCharge(0, 0, 1000);
    engine.addCharge(charge);

    assertEquals(FieldEngine.MAX_LINES_PER_CHARGE, engine.getFieldLineCount(charge));
  }

  public void testFieldSamplingIsCenteredAndIncludesAllQuadrants() {
    FieldEngine engine = new FieldEngine();

    List<FieldSample> samples = engine.sampleField(0.28, 0.28, 0.28);

    assertEquals(9, samples.size());
    assertTrue(samples.stream().anyMatch(sample ->
        sample.position().getX() < 0 && sample.position().getY() > 0));
    assertTrue(samples.stream().anyMatch(sample ->
        sample.position().getX() > 0 && sample.position().getY() > 0));
    assertTrue(samples.stream().anyMatch(sample ->
        sample.position().getX() < 0 && sample.position().getY() < 0));
    assertTrue(samples.stream().anyMatch(sample ->
        sample.position().getX() > 0 && sample.position().getY() < 0));
    assertTrue(samples.stream().anyMatch(sample ->
        sample.position().getX() == 0 && sample.position().getY() == 0));
  }

  public void testBoundedFieldSamplingStaysWithinWorldBounds() {
    FieldEngine engine = new FieldEngine();

    List<FieldSample> samples = engine.sampleField(-0.15, 0.3, -0.3, 0.15, 0.15);

    assertEquals(16, samples.size());
    assertTrue(samples.stream().allMatch(sample -> sample.position().getX() >= -0.15
        && sample.position().getX() <= 0.3
        && sample.position().getY() >= -0.3
        && sample.position().getY() <= 0.15));
    assertTrue(samples.stream().anyMatch(sample ->
        sample.position().getX() == 0 && sample.position().getY() == 0));
  }

  public void testFieldLineTracingAllowsNegativeCartesianCoordinates() {
    FieldEngine engine = new FieldEngine();
    engine.addCharge(new PointCharge(0, 0, 1e-6));

    List<Vector> path = engine.traceFieldLine(new Vector(-0.1, 0), 0.05, 10, 0.2, 0.2, true);

    assertTrue(path.get(path.size() - 1).getX() < -0.2);
  }

  public void testFieldLineTracingUsesActiveParticleField() {
    FieldEngine engine = new FieldEngine();
    engine.addParticle(new TestParticle(new Vector(0, 0), new Vector(0, 0),
        1e-6, 1.0, "test", javafx.scene.paint.Color.CYAN));

    List<Vector> path = engine.traceFieldLine(new Vector(0.3, 0), 0.02, 10, 1.0, 1.0, true);

    assertTrue(path.get(path.size() - 1).getX() > 0.3);
  }

  public void testFieldLineStopsAtActiveParticleCoreWithoutOvershooting() {
    FieldEngine engine = new FieldEngine();
    engine.addCharge(new PointCharge(-1, 0, 1e-6));
    TestParticle particle = new TestParticle(new Vector(0, 0), new Vector(0, 0),
        -1e-6, 1.0, "test", javafx.scene.paint.Color.CYAN);
    engine.addParticle(particle);

    List<Vector> path = engine.traceFieldLine(new Vector(-0.8, 0), 0.05, 100, 2.0, 2.0, true);
    Vector endpoint = path.get(path.size() - 1);

    assertEquals(FieldEngine.PARTICLE_RADIUS_METERS,
        endpoint.subtract(particle.getPosition()).magnitude(), 1e-9);
  }

  public void testParticleDeactivatesWhenItsPathCrossesAChargeCore() {
    FieldEngine engine = new FieldEngine();
    engine.addCharge(new PointCharge(0, 0, 1e-6));
    TestParticle particle = new TestParticle(
        new Vector(-0.5, 0), new Vector(10, 0), 0.0, 1.0, "test",
        javafx.scene.paint.Color.CYAN);
    engine.addParticle(particle);

    engine.stepParticles(0.05);

    assertFalse(particle.isActive());
  }

  public void testTimeScaleIsClampedToSupportedRange() {
    FieldEngine engine = new FieldEngine();

    engine.setTimeScale(0.01);
    assertEquals(0.1, engine.getTimeScale(), 0.0);
    engine.setTimeScale(8.0);
    assertEquals(5.0, engine.getTimeScale(), 0.0);
  }

  public void testParticleStepUsesTimeScaleWithSubsteps() {
    FieldEngine engine = new FieldEngine();
    TestParticle particle = new TestParticle(
        new Vector(0, 0), new Vector(1, 0), 0.0, 1.0, "test",
        javafx.scene.paint.Color.CYAN);
    engine.addParticle(particle);
    engine.setTimeScale(2.0);

    engine.stepParticles(0.5);

    assertEquals(1.0, particle.getPosition().getX(), 1e-12);
  }
}
