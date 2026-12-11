package com.mansoura.efield.view;

import java.util.Locale;

import com.mansoura.efield.model.OriginMode;
import javafx.geometry.Insets;
import javafx.geometry.Side;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Slider;
import javafx.scene.control.Tooltip;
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
  private final ToggleButton equipotentialButton;
  private final Button originButton;
  private final Button addChargeButton;
  private final Button clearButton;
  private final Button playPauseButton;
  private final Slider timeScaleSlider;
  private final Button timeScaleResetButton;
  private final Label timeScaleReadout;
  private final MenuItem positiveChargeItem;
  private final MenuItem negativeChargeItem;
  private final MenuItem customChargeItem;
  private final MenuItem launchElectronItem;
  private final MenuItem launchProtonItem;
  private final MenuItem customParticleItem;

  public TopNavBar() {
    setAlignment(javafx.geometry.Pos.CENTER_LEFT);
    setSpacing(10);
    setPadding(new Insets(1, 14, 1, 14));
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
    fieldLinesButton.setCursor(Cursor.HAND);
    vectorFieldButton = new ToggleButton("Vector Field");
    vectorFieldButton.setCursor(Cursor.HAND);
    fieldLinesButton.setToggleGroup(modeGroup);
    vectorFieldButton.setToggleGroup(modeGroup);
    fieldLinesButton.setSelected(true);
    styleToggle(fieldLinesButton);
    styleToggle(vectorFieldButton);

    equipotentialButton = new ToggleButton("Equipotential");
    equipotentialButton.setCursor(Cursor.HAND);
    equipotentialButton.setSelected(false);
    equipotentialButton.setTooltip(new Tooltip("Show or hide equipotential contour lines"));
    styleToggle(equipotentialButton);

    originButton = new Button("Origin: Center");
    originButton.setCursor(Cursor.HAND);
    originButton.setStyle("-fx-background-color: transparent; -fx-text-fill: #a1a1aa; "
            + "-fx-font-size: 11px; -fx-border-color: #45454d; -fx-border-radius: 4; "
            + "-fx-background-radius: 4;");

    Region spacer = new Region();
    HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);

    addChargeButton = new Button("+");
    addChargeButton.setMinSize(34, 34);
    addChargeButton.setPrefSize(34, 34);
    addChargeButton.setMaxSize(34, 34);
    addChargeButton.setCursor(Cursor.HAND);
    addChargeButton.hoverProperty().addListener((observable, wasHovered, isHovered) -> styleAddButton(isHovered));
    styleAddButton(false);

    positiveChargeItem = new MenuItem("Positive Charge (+)");
    negativeChargeItem = new MenuItem("Negative Charge (-)");
    customChargeItem = new MenuItem("Custom Charge...");
    launchElectronItem = new MenuItem("Electron (e⁻)");
    launchProtonItem = new MenuItem("Proton (p⁺)");
    customParticleItem = new MenuItem("Custom Particle...");
    ContextMenu addMenu = new ContextMenu(
            positiveChargeItem,
            negativeChargeItem,
            customChargeItem,
            new SeparatorMenuItem(),
            launchElectronItem,
            launchProtonItem,
            customParticleItem);
    addMenu.setStyle("-fx-background-color: #1f1f23; -fx-background-radius: 8; "
            + "-fx-border-color: #3f3f46; -fx-border-width: 1; -fx-border-radius: 8; "
            + "-fx-padding: 6; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");

    String menuStylesheet = getClass()
            .getResource("/com/mansoura/efield/view/dark-menu.css").toExternalForm();
    addMenu.setOnShowing(event -> {
      if (!addMenu.getScene().getStylesheets().contains(menuStylesheet)) {
        addMenu.getScene().getStylesheets().add(menuStylesheet);
      }
    });
    addChargeButton.setOnAction(event -> {
      if (addMenu.isShowing()) {
        addMenu.hide();
      } else {
        addMenu.show(addChargeButton, Side.BOTTOM, 0, 6);
      }
    });

    clearButton = new Button("Clear");
    clearButton.setCursor(Cursor.HAND);
    clearButton.setStyle("-fx-background-color: transparent; -fx-text-fill: #a1a1aa; "
            + "-fx-font-size: 11px; -fx-border-color: #45454d; -fx-border-radius: 4; "
            + "-fx-background-radius: 4;");

    playPauseButton = new Button("▶️");
    playPauseButton.setCursor(Cursor.HAND);
    playPauseButton.setDisable(true);
    playPauseButton.setStyle("-fx-background-color: transparent; -fx-text-fill: #a1a1aa; "
            + "-fx-font-size: 12px; -fx-border-color: #45454d; -fx-border-radius: 4; "
            + "-fx-background-radius: 4;");

    timeScaleSlider = new Slider(0.1, 5.0, 1.0);
    timeScaleSlider.setCursor(Cursor.HAND);
    timeScaleSlider.setMinWidth(66);
    timeScaleSlider.setPrefWidth(82);
    timeScaleSlider.setMaxWidth(90);
    timeScaleSlider.setTooltip(new Tooltip("Particle simulation time scale"));
    timeScaleSlider.setStyle("-fx-control-inner-background: #27272a; -fx-accent: #3b82f6; "
            + "-fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
    Label timeScaleLabel = new Label("Time");
    timeScaleLabel.setStyle("-fx-text-fill: #a1a1aa; -fx-font-size: 9px;");

    timeScaleResetButton = new Button("1.0x");
    timeScaleResetButton.setMinWidth(42);
    timeScaleResetButton.setPrefWidth(42);
    timeScaleResetButton.setCursor(Cursor.HAND);
    timeScaleResetButton.setTooltip(new Tooltip("Reset time scale"));
    timeScaleResetButton.setStyle("-fx-background-color: #27272a; -fx-text-fill: #d4d4d8; "
            + "-fx-font-size: 9px; -fx-padding: 4 5; -fx-border-color: #3f3f46; "
            + "-fx-border-radius: 4; -fx-background-radius: 4;");

    timeScaleReadout = new Label();
    timeScaleReadout.setFont(Font.font("Monospaced", 9));
    timeScaleReadout.setTextFill(Color.web("#e4e4e7"));
    timeScaleSlider.valueProperty()
            .addListener((observable, oldValue, newValue) -> updateTimeScaleReadout(newValue.doubleValue()));
    timeScaleResetButton.setOnAction(event -> timeScaleSlider.setValue(1.0));
    updateTimeScaleReadout(timeScaleSlider.getValue());

    getChildren().addAll(title, fieldLinesButton, vectorFieldButton, equipotentialButton,
            originButton, spacer, addChargeButton, playPauseButton, timeScaleLabel, timeScaleSlider,
            timeScaleResetButton, timeScaleReadout, clearButton);
  }

  private void updateTimeScaleReadout(double scale) {
    timeScaleReadout.setText(String.format(Locale.ROOT, "%.2fx", scale));
  }

  private void styleToggle(ToggleButton button) {
    button.selectedProperty()
            .addListener((observable, wasSelected, isSelected) -> applyToggleStyle(button, isSelected));
    applyToggleStyle(button, button.isSelected());
  }

  private void applyToggleStyle(ToggleButton button, boolean selected) {
    button.setStyle(selected
            ? "-fx-background-color: #52525b; -fx-text-fill: white; "
            + "-fx-font-size: 11px; -fx-background-radius: 4;"
            : "-fx-background-color: #303037; -fx-text-fill: #d4d4d8; "
            + "-fx-font-size: 11px; -fx-background-radius: 4;");
  }

  private void styleAddButton(boolean hovered) {
    String icon = hovered ? "#f4f4f5" : "#a1a1aa";
    addChargeButton.setStyle("-fx-background-color: transparent; -fx-background-insets: 0; "
            + "-fx-border-color: transparent; -fx-border-width: 0; -fx-padding: 0; "
            + "-fx-text-fill: " + icon + "; -fx-font-size: 20px; -fx-font-weight: normal; "
            + "-fx-alignment: center; -fx-focus-color: transparent; "
            + "-fx-faint-focus-color: transparent;");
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

  public ToggleButton getEquipotentialButton() {
    return equipotentialButton;
  }

  public boolean isEquipotentialSelected() {
    return equipotentialButton.isSelected();
  }

  public Button getClearBtn() {
    return clearButton;
  }

  public MenuItem getPositiveChargeItem() {
    return positiveChargeItem;
  }

  public MenuItem getNegativeChargeItem() {
    return negativeChargeItem;
  }

  public MenuItem getCustomChargeItem() {
    return customChargeItem;
  }

  public MenuItem getLaunchElectronItem() {
    return launchElectronItem;
  }

  public MenuItem getLaunchProtonItem() {
    return launchProtonItem;
  }

  public MenuItem getCustomParticleItem() {
    return customParticleItem;
  }

  public Button getPlayPauseButton() {
    return playPauseButton;
  }

  public Slider getTimeScaleSlider() {
    return timeScaleSlider;
  }

  public void setParticlesActive(boolean hasActiveParticles) {
    playPauseButton.setDisable(!hasActiveParticles);
  }

  public void setParticlesRunning(boolean running) {
    playPauseButton.setText(running ? "⏸" : "▶️");
  }

  public Button getOriginButton() {
    return originButton;
  }

  public void setOriginLabel(OriginMode mode) {
    originButton.setText("Origin: " + mode);
  }
}