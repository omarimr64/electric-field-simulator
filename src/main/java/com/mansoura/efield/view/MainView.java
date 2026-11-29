package com.mansoura.efield.view;

import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Pane;

public class MainView extends BorderPane {

  private final SimulationCanvas canvas;
  private final TopNavBar topNavBar;

  public MainView(double canvasWidth, double canvasHeight) {
    canvas = new SimulationCanvas(canvasWidth, canvasHeight);
    topNavBar = new TopNavBar();

    Pane canvasContainer = new Pane(canvas);
    canvas.widthProperty().bind(canvasContainer.widthProperty());
    canvas.heightProperty().bind(canvasContainer.heightProperty());

    setPrefSize(canvasWidth, canvasHeight + 38);
    this.setTop(topNavBar);
    this.setCenter(canvasContainer);
  }

  public SimulationCanvas getCanvas() {
    return canvas;
  }

  public boolean isPositiveSelected() {
    return topNavBar.isPositiveSelected();
  }

  public Button getClearBtn() {
    return topNavBar.getClearBtn();
  }

  public Button getCustomChargeBtn() {
    return topNavBar.getCustomChargeBtn();
  }

  public TopNavBar getTopNavBar() {
    return topNavBar;
  }
}
