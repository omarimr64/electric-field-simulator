package com.mansoura.efield.view;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

public class MainView extends BorderPane {

  private final SimulationCanvas canvas;
  private final ToggleButton positiveChargeBtn;
  private final ToggleButton negativeChargeBtn;
  private final Button clearBtn;

  public MainView(double canvasWidth, double canvasHeight) {
    // 1. Center: Simulation Canvas
    this.canvas = new SimulationCanvas(canvasWidth, canvasHeight);
    setCenter(canvas);

    // 2. Right: Control Sidebar
    VBox sidebar = new VBox(15);
    sidebar.setPadding(new Insets(20));
    sidebar.setPrefWidth(220);
    sidebar.setStyle("-fx-background-color: #1e293b; -fx-border-color: #334155; -fx-border-width: 0 0 0 1;");

    Label titleLabel = new Label("Controls");
    titleLabel.setTextFill(Color.WHITE);
    titleLabel.setFont(Font.font("Inter", FontWeight.BOLD, 16));

    Label hintLabel = new Label("Click on canvas to place a charge:");
    hintLabel.setTextFill(Color.web("#94a3b8"));
    hintLabel.setWrapText(true);
    hintLabel.setFont(Font.font("Inter", 12));

    // Toggle group so only one charge type is active at a time
    ToggleGroup chargeTypeGroup = new ToggleGroup();

    positiveChargeBtn = new ToggleButton("+ Positive (+1 µC)");
    positiveChargeBtn.setToggleGroup(chargeTypeGroup);
    positiveChargeBtn.setSelected(true);
    positiveChargeBtn.setMaxWidth(Double.MAX_VALUE);
    positiveChargeBtn.setStyle("-fx-base: #ef4444; -fx-text-fill: white; -fx-font-weight: bold;");

    negativeChargeBtn = new ToggleButton("- Negative (-1 µC)");
    negativeChargeBtn.setToggleGroup(chargeTypeGroup);
    negativeChargeBtn.setMaxWidth(Double.MAX_VALUE);
    negativeChargeBtn.setStyle("-fx-base: #3b82f6; -fx-text-fill: white; -fx-font-weight: bold;");

    clearBtn = new Button("Clear Canvas");
    clearBtn.setMaxWidth(Double.MAX_VALUE);
    clearBtn.setStyle("-fx-base: #475569; -fx-text-fill: white;");

    sidebar.getChildren().addAll(titleLabel, hintLabel, positiveChargeBtn, negativeChargeBtn, clearBtn);
    setRight(sidebar);
  }

  public SimulationCanvas getCanvas() {
    return canvas;
  }

  public boolean isPositiveSelected() {
    return positiveChargeBtn.isSelected();
  }

  public Button getClearBtn() {
    return clearBtn;
  }
}