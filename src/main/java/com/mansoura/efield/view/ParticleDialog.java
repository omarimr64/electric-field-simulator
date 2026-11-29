package com.mansoura.efield.view;

import com.mansoura.efield.model.Vector;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

public class ParticleDialog extends BaseDialog<Vector> {

  private final TextField xField = new TextField();
  private final TextField yField = new TextField();

  public ParticleDialog(Window owner, Vector position) {
    super(owner, "Edit Electron Position");
    xField.setText(Double.toString(position.getX()));
    yField.setText(Double.toString(position.getY()));
    styleInput(xField);
    styleInput(yField);

    Label positionLabel = new Label("Position (meters)");
    positionLabel.setStyle("-fx-text-fill: #d4d4d8; -fx-font-size: 11px;");
    VBox xInput = labeledInput("X", xField);
    VBox yInput = labeledInput("Y", yField);
    HBox coordinates = new HBox(12, xInput, yInput);
    coordinates.setAlignment(Pos.CENTER_LEFT);
    HBox.setHgrow(xInput, Priority.ALWAYS);
    HBox.setHgrow(yInput, Priority.ALWAYS);

    VBox form = new VBox(10, positionLabel, coordinates);
    form.setPadding(Insets.EMPTY);
    setContent(form);
  }

  @Override
  protected Vector createResult() {
    return new Vector(parseCoordinate(xField, "X"), parseCoordinate(yField, "Y"));
  }

  private VBox labeledInput(String name, TextField input) {
    Label label = new Label(name);
    label.setStyle("-fx-text-fill: #d4d4d8; -fx-font-size: 11px;");
    input.setMaxWidth(Double.MAX_VALUE);
    VBox field = new VBox(5, label, input);
    VBox.setVgrow(input, Priority.NEVER);
    return field;
  }

  private double parseCoordinate(TextField field, String name) {
    String text = field.getText();
    if (text == null || text.isBlank()) {
      throw new IllegalArgumentException(name + " coordinate is required.");
    }
    try {
      double coordinate = Double.parseDouble(text.trim());
      if (!Double.isFinite(coordinate)) {
        throw new IllegalArgumentException(name + " coordinate must be finite.");
      }
      return coordinate;
    } catch (NumberFormatException exception) {
      throw new IllegalArgumentException(name + " coordinate must be a valid number.");
    }
  }

  private void styleInput(TextField field) {
    field.focusedProperty().addListener((observable, wasFocused, isFocused) ->
        applyInputStyle(field, isFocused));
    applyInputStyle(field, false);
  }

  private void applyInputStyle(TextField field, boolean focused) {
    String borderColor = focused ? "#3b82f6" : "#3f3f46";
    field.setStyle("-fx-background-color: #27272a; -fx-control-inner-background: #27272a; "
        + "-fx-text-fill: #f4f4f5; -fx-border-color: " + borderColor + "; "
        + "-fx-border-width: 1; -fx-border-radius: 4; -fx-background-radius: 4; "
        + "-fx-background-insets: 0; -fx-focus-color: transparent; "
        + "-fx-faint-focus-color: transparent; -fx-prompt-text-fill: #71717a;");
  }
}
