package com.mansoura.efield.view;

import com.mansoura.efield.model.PointCharge;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.Locale;

public class ChargeDialog extends BaseDialog<PointCharge> {

  private final double maxAbsX;
  private final double maxAbsY;
  private final TextField chargeValueField = new TextField();
  private final ComboBox<String> unitSelector = new ComboBox<>();
  private final TextField xField = new TextField();
  private final TextField yField = new TextField();

  public ChargeDialog(Window owner, double maxAbsX, double maxAbsY, double x, double y) {
    this(owner, maxAbsX, maxAbsY, x, y, null);
  }

  public ChargeDialog(Window owner, double maxAbsX, double maxAbsY, PointCharge charge) {
    this(owner, maxAbsX, maxAbsY, charge.getPosition().getX(), charge.getPosition().getY(), charge);
  }

  private ChargeDialog(Window owner, double maxAbsX, double maxAbsY, double x, double y,
      PointCharge existingCharge) {
    super(owner, existingCharge == null ? "Configure Point Charge" : "Edit Point Charge");
    this.maxAbsX = maxAbsX;
    this.maxAbsY = maxAbsY;

    unitSelector.getItems().addAll("nC", "µC", "mC", "C");
    unitSelector.setValue("µC");
    styleUnitSelector();

    double displayCharge = 1.0;
    if (existingCharge != null) {
      ChargeDisplay chargeDisplay = toDisplayUnit(existingCharge.getCharge());
      displayCharge = chargeDisplay.value();
      unitSelector.setValue(chargeDisplay.unit());
    }
    chargeValueField.setText(Double.toString(displayCharge));
    xField.setText(formatPosition(x));
    yField.setText(formatPosition(y));

    styleInput(chargeValueField);
    styleInput(xField);
    styleInput(yField);

    VBox chargeField = labeledControl("Charge value", chargeValueField);
    VBox unitField = labeledControl("Unit", unitSelector);
    HBox chargeRow = new HBox(12, chargeField, unitField);
    chargeRow.setAlignment(Pos.CENTER_LEFT);
    HBox.setHgrow(chargeField, Priority.ALWAYS);

    Label positionLabel = new Label("Position (meters)");
    styleLabel(positionLabel);
    HBox positionRow = new HBox(12,
        labeledControl("X", xField),
        labeledControl("Y", yField));
    HBox.setHgrow(positionRow.getChildren().get(0), Priority.ALWAYS);
    HBox.setHgrow(positionRow.getChildren().get(1), Priority.ALWAYS);

    VBox form = new VBox(12, chargeRow, positionLabel, positionRow);
    form.setPadding(new Insets(0));
    setContent(form);
  }

  @Override
  protected PointCharge createResult() {
    double chargeValue = parseNumber(chargeValueField, "Charge value");
    double x = parseNumber(xField, "X");
    double y = parseNumber(yField, "Y");
    if (unitSelector.getValue() == null) {
      throw new IllegalArgumentException("Select a charge unit.");
    }
    double multiplier = unitMultiplier(unitSelector.getValue());
    double charge = chargeValue * multiplier;
    if (!Double.isFinite(charge) || charge == 0.0) {
      throw new IllegalArgumentException("Charge value must be finite and non-zero.");
    }
    if (Math.abs(x) > maxAbsX || Math.abs(y) > maxAbsY) {
      throw new IllegalArgumentException(String.format(Locale.ROOT,
          "Position must be within the canvas (X: -%.3f to %.3f m, Y: -%.3f to %.3f m).",
          maxAbsX, maxAbsX, maxAbsY, maxAbsY));
    }

    return new PointCharge(x, y, charge);
  }

  private ChargeDisplay toDisplayUnit(double chargeCoulombs) {
    double magnitude = Math.abs(chargeCoulombs);
    String unit;
    if (magnitude >= 1.0) {
      unit = "C";
    } else if (magnitude >= 1e-3) {
      unit = "mC";
    } else if (magnitude >= 1e-6) {
      unit = "µC";
    } else {
      unit = "nC";
    }
    return new ChargeDisplay(chargeCoulombs / unitMultiplier(unit), unit);
  }

  private double unitMultiplier(String unit) {
    return switch (unit) {
      case "nC" -> 1e-9;
      case "µC" -> 1e-6;
      case "mC" -> 1e-3;
      case "C" -> 1.0;
      default -> throw new IllegalArgumentException("Select a valid charge unit.");
    };
  }

  private String formatPosition(double position) {
    return position == 0.0 ? "0.00" : Double.toString(position);
  }

  private double parseNumber(TextField field, String name) {
    String text = field.getText();
    if (text == null || text.isBlank()) {
      throw new IllegalArgumentException(name + " is required.");
    }
    try {
      double value = Double.parseDouble(text.trim());
      if (!Double.isFinite(value)) {
        throw new IllegalArgumentException(name + " must be a finite number.");
      }
      return value;
    } catch (NumberFormatException exception) {
      throw new IllegalArgumentException(name + " must be a valid number.");
    }
  }

  private VBox labeledControl(String title, Node control) {
    Label label = new Label(title);
    styleLabel(label);
    if (control instanceof Region region) {
      region.setMaxWidth(Double.MAX_VALUE);
    }
    VBox field = new VBox(5, label, control);
    VBox.setVgrow(control, Priority.NEVER);
    return field;
  }

  private void styleLabel(Label label) {
    label.setStyle("-fx-text-fill: #d4d4d8; -fx-font-size: 11px;");
  }

  private void styleInput(TextField field) {
    field.focusedProperty().addListener((observable, wasFocused, isFocused) -> applyTextFieldStyle(field, isFocused));
    applyTextFieldStyle(field, false);
  }

  private void applyTextFieldStyle(TextField field, boolean focused) {
    String borderColor = focused ? "#3b82f6" : "#3f3f46";
    field.setStyle("-fx-background-color: #27272a; -fx-control-inner-background: #27272a; "
        + "-fx-text-fill: #f4f4f5; -fx-border-color: " + borderColor + "; "
        + "-fx-border-width: 1; -fx-border-radius: 4; -fx-background-radius: 4; "
        + "-fx-background-insets: 0; -fx-focus-color: transparent; "
        + "-fx-faint-focus-color: transparent; -fx-prompt-text-fill: #71717a;");
  }

  private void styleUnitSelector() {
    unitSelector.setMaxWidth(Double.MAX_VALUE);
    unitSelector.setStyle("-fx-background-color: #27272a; -fx-border-color: #3f3f46; "
        + "-fx-border-radius: 4; -fx-background-radius: 4; -fx-text-fill: #f4f4f5; "
        + "-fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
    unitSelector.setButtonCell(createUnitCell(false));
    unitSelector.setCellFactory(listView -> {
      listView.setStyle("-fx-background-color: #27272a; "
          + "-fx-control-inner-background: #27272a; -fx-border-color: #3f3f46;");
      return createUnitCell(true);
    });
  }

  private ListCell<String> createUnitCell(boolean popupCell) {
    ListCell<String> cell = new ListCell<>() {
      @Override
      protected void updateItem(String item, boolean empty) {
        super.updateItem(item, empty);
        setText(empty ? null : item);
        applyUnitCellStyle(this, popupCell);
      }
    };
    if (popupCell) {
      cell.hoverProperty().addListener((observable, wasHovered, isHovered) -> applyUnitCellStyle(cell, true));
      cell.selectedProperty().addListener((observable, wasSelected, isSelected) -> applyUnitCellStyle(cell, true));
    }
    return cell;
  }

  private void applyUnitCellStyle(ListCell<String> cell, boolean popupCell) {
    boolean highlighted = popupCell && (cell.isHover() || cell.isSelected());
    String background = highlighted ? "#3f3f46" : "#27272a";
    cell.setStyle("-fx-background-color: " + background + "; "
        + "-fx-text-fill: #f4f4f5; -fx-padding: 6 8 6 8;");
  }

  private record ChargeDisplay(double value, String unit) {
  }
}
