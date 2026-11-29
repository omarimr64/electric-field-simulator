package com.mansoura.efield.view;

import com.mansoura.efield.model.OriginMode;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

public class TopNavBar extends HBox {

  private final ToggleButton fieldLinesButton;
  private final ToggleButton vectorFieldButton;
  private final ToggleButton positiveChargeButton;
  private final ToggleButton negativeChargeButton;
  private final Button originButton;
  private final Button customChargeButton;
  private final Button clearButton;

  public TopNavBar() {
    setAlignment(javafx.geometry.Pos.CENTER_LEFT);
    setSpacing(10);
    setPadding(new Insets(6, 14, 6, 14));
    setMinHeight(38);
    setPrefHeight(38);
    setMaxHeight(38);
    setStyle("-fx-background-color: #1f1f23; "
        + "-fx-border-color: transparent transparent #323238 transparent; "
        + "-fx-border-width: 0 0 1 0;");

    Label title = new Label("E-Field Simulator");
    title.setTextFill(Color.WHITE);
    title.setFont(Font.font("Inter", FontWeight.BOLD, 12));

    ToggleGroup modeGroup = new ToggleGroup();
    fieldLinesButton = new ToggleButton("Field Lines");
    vectorFieldButton = new ToggleButton("Vector Field");
    fieldLinesButton.setToggleGroup(modeGroup);
    vectorFieldButton.setToggleGroup(modeGroup);
    fieldLinesButton.setSelected(true);
    styleToggle(fieldLinesButton);
    styleToggle(vectorFieldButton);

    originButton = new Button("Origin: Center");
    originButton.setStyle("-fx-background-color: transparent; -fx-text-fill: #a1a1aa; "
      + "-fx-font-size: 11px; -fx-border-color: #45454d; -fx-border-radius: 4; "
      + "-fx-background-radius: 4;");

    Region spacer = new Region();
    HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);

    ToggleGroup chargeTypeGroup = new ToggleGroup();
    positiveChargeButton = new ToggleButton("+ Positive");
    negativeChargeButton = new ToggleButton("- Negative");
    positiveChargeButton.setToggleGroup(chargeTypeGroup);
    negativeChargeButton.setToggleGroup(chargeTypeGroup);
    positiveChargeButton.setSelected(true);
    positiveChargeButton.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; "
        + "-fx-font-size: 11px; -fx-background-radius: 4;");
    negativeChargeButton.setStyle("-fx-background-color: #3b82f6; -fx-text-fill: white; "
        + "-fx-font-size: 11px; -fx-background-radius: 4;");

    customChargeButton = new Button("+ Custom");
    customChargeButton.setStyle("-fx-background-color: #52525b; -fx-text-fill: white; "
        + "-fx-font-size: 11px; -fx-background-radius: 4;");

    clearButton = new Button("Clear");
    clearButton.setStyle("-fx-background-color: transparent; -fx-text-fill: #a1a1aa; "
        + "-fx-font-size: 11px; -fx-border-color: #45454d; -fx-border-radius: 4; "
        + "-fx-background-radius: 4;");

    getChildren().addAll(title, fieldLinesButton, vectorFieldButton, originButton, spacer,
        positiveChargeButton, negativeChargeButton, customChargeButton, clearButton);
  }

  private void styleToggle(ToggleButton button) {
    button.setStyle("-fx-background-color: #303037; -fx-text-fill: #d4d4d8; "
        + "-fx-font-size: 11px; -fx-background-radius: 4;");
    button.selectedProperty().addListener((observable, wasSelected, isSelected) ->
        button.setStyle(isSelected
            ? "-fx-background-color: #52525b; -fx-text-fill: white; -fx-font-size: 11px; -fx-background-radius: 4;"
            : "-fx-background-color: #303037; -fx-text-fill: #d4d4d8; -fx-font-size: 11px; -fx-background-radius: 4;"));
  }

  public boolean isPositiveSelected() {
    return positiveChargeButton.isSelected();
  }

  public boolean isVectorFieldSelected() {
    return vectorFieldButton.isSelected();
  }

  public ToggleButton getFieldLinesButton() {
    return fieldLinesButton;
  }

  public ToggleButton getVectorFieldButton() {
    return vectorFieldButton;
  }

  public Button getClearBtn() {
    return clearButton;
  }

  public Button getCustomChargeBtn() {
    return customChargeButton;
  }

  public Button getOriginButton() {
    return originButton;
  }

  public void setOriginLabel(OriginMode mode) {
    originButton.setText("Origin: " + mode);
  }
}
