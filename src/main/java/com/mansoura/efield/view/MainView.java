package com.mansoura.efield.view;

import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Pane;

public class MainView extends BorderPane {

  private final SimulationCanvas canvas;
  private final TopNavBar topNavBar;
  private final ParticleSidebar particleSidebar;

  public MainView(double canvasWidth, double canvasHeight) {
    canvas = new SimulationCanvas(canvasWidth, canvasHeight);
    topNavBar = new TopNavBar();
    particleSidebar = new ParticleSidebar();

    Pane canvasContainer = new Pane(canvas);
    canvas.widthProperty().bind(canvasContainer.widthProperty());
    canvas.heightProperty().bind(canvasContainer.heightProperty());

    setPrefSize(canvasWidth + ParticleSidebar.WIDTH, canvasHeight + 38);
    this.setLeft(particleSidebar);
    this.setTop(topNavBar);
    this.setCenter(canvasContainer);
  }

  public SimulationCanvas getCanvas() {
    return canvas;
  }

  public Button getClearBtn() {
    return topNavBar.getClearBtn();
  }

  public TopNavBar getTopNavBar() {
    return topNavBar;
  }

  public ParticleSidebar getParticleSidebar() {
    return particleSidebar;
  }
}
