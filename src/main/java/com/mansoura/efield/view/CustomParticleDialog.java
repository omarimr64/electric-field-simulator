package com.mansoura.efield.view;

import com.mansoura.efield.model.TestParticle;
import com.mansoura.efield.model.Vector;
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
import javafx.scene.paint.Color;
import javafx.stage.Window;

public class CustomParticleDialog extends BaseDialog<TestParticle> {

  private final TextField nameField = new TextField();
  private final TextField chargeField = new TextField("1.0");
  private final ComboBox<String> chargeUnitSelector = new ComboBox<>();
  private final TextField massField = new TextField("1.0");
  private final ComboBox<String> massUnitSelector = new ComboBox<>();
  private final TextField xField = new TextField("0.0");
  private final TextField yField = new TextField("0.0");
  private final TextField vxField = new TextField("0.0");
  private final TextField vyField = new TextField("0.0");

  public CustomParticleDialog(Window owner) {
    super(owner, "Create Custom Particle");
    nameField.setPromptText("Optional particle name");
    chargeUnitSelector.getItems().addAll("e", "nC", "µC", "C");
    chargeUnitSelector.setValue("e");
    massUnitSelector.getItems().addAll("mₑ", "mₚ", "kg");
    massUnitSelector.setValue("mₑ");

    styleInput(nameField);
    styleInput(chargeField);
    styleInput(massField);
    styleInput(xField);
    styleInput(yField);
    styleInput(vxField);
    styleInput(vyField);
    styleSelector(chargeUnitSelector);
    styleSelector(massUnitSelector);

    HBox chargeRow = new HBox(12,
        labeledControl("Charge", chargeField),
        labeledControl("Unit", chargeUnitSelector));
    chargeRow.setAlignment(Pos.CENTER_LEFT);
    HBox.setHgrow(chargeRow.getChildren().get(0), Priority.ALWAYS);

    HBox massRow = new HBox(12,
        labeledControl("Mass", massField),
        labeledControl("Unit", massUnitSelector));
    massRow.setAlignment(Pos.CENTER_LEFT);
    HBox.setHgrow(massRow.getChildren().get(0), Priority.ALWAYS);

    Label positionLabel = sectionLabel("Initial Position (meters)");
    HBox positionRow = new HBox(12,
        labeledControl("X", xField),
        labeledControl("Y", yField));
    HBox.setHgrow(positionRow.getChildren().get(0), Priority.ALWAYS);
    HBox.setHgrow(positionRow.getChildren().get(1), Priority.ALWAYS);

    Label velocityLabel = sectionLabel("Initial Velocity (m/s)");
    HBox velocityRow = new HBox(12,
        labeledControl("Vx", vxField),
        labeledControl("Vy", vyField));
    HBox.setHgrow(velocityRow.getChildren().get(0), Priority.ALWAYS);
    HBox.setHgrow(velocityRow.getChildren().get(1), Priority.ALWAYS);

    VBox form = new VBox(10,
        labeledControl("Name", nameField),
        chargeRow,
        massRow,
        positionLabel,
        positionRow,
        velocityLabel,
        velocityRow);
    form.setPadding(Insets.EMPTY);
    setContent(form);
  }

  @Override
  protected TestParticle createResult() {
    double chargeValue = parseNumber(chargeField, "Charge");
    double massValue = parseNumber(massField, "Mass");
    double x = parseNumber(xField, "X");
    double y = parseNumber(yField, "Y");
    double vx = parseNumber(vxField, "Vx");
    double vy = parseNumber(vyField, "Vy");
    if (chargeUnitSelector.getValue() == null) {
      throw new IllegalArgumentException("Select a charge unit.");
    }
    if (massUnitSelector.getValue() == null) {
      throw new IllegalArgumentException("Select a mass unit.");
    }

    double charge = chargeValue * chargeMultiplier(chargeUnitSelector.getValue());
    double mass = massValue * massMultiplier(massUnitSelector.getValue());
    if (!Double.isFinite(charge)) {
      throw new IllegalArgumentException("Charge must be finite.");
    }
    if (!Double.isFinite(mass) || mass <= 0.0) {
      throw new IllegalArgumentException("Mass must be finite and greater than zero.");
    }

    String name = nameField.getText() == null ? "" : nameField.getText().trim();
    if (name.isBlank()) {
      name = TestParticle.nextCustomParticleName();
    }
    Color color = charge > 0.0
        ? Color.web("#34d399")
        : charge < 0.0 ? Color.web("#a78bfa") : Color.web("#fbbf24");
    return new TestParticle(name, "q", charge, mass,
        new Vector(x, y), new Vector(vx, vy), color);
  }

  private double chargeMultiplier(String unit) {
    return switch (unit) {
      case "e" -> TestParticle.ELEMENTARY_CHARGE_COULOMBS;
      case "nC" -> 1e-9;
      case "µC" -> 1e-6;
      case "C" -> 1.0;
      default -> throw new IllegalArgumentException("Select a valid charge unit.");
    };
  }

  private double massMultiplier(String unit) {
    return switch (unit) {
      case "mₑ" -> TestParticle.ELECTRON_MASS_KG;
      case "mₚ" -> TestParticle.PROTON_MASS_KG;
      case "kg" -> 1.0;
      default -> throw new IllegalArgumentException("Select a valid mass unit.");
    };
  }

  private double parseNumber(TextField field, String label) {
    String text = field.getText();
    if (text == null || text.isBlank()) {
      throw new IllegalArgumentException(label + " is required.");
    }
    try {
      double value = Double.parseDouble(text.trim());
      if (!Double.isFinite(value)) {
        throw new IllegalArgumentException(label + " must be finite.");
      }
      return value;
    } catch (NumberFormatException exception) {
      throw new IllegalArgumentException(label + " must be a valid number.");
    }
  }

  private VBox labeledControl(String title, Node control) {
    Label label = sectionLabel(title);
    if (control instanceof Region region) {
      region.setMaxWidth(Double.MAX_VALUE);
    }
    VBox field = new VBox(5, label, control);
    VBox.setVgrow(control, Priority.NEVER);
    return field;
  }

  private Label sectionLabel(String text) {
    Label label = new Label(text);
    label.setStyle("-fx-text-fill: #d4d4d8; -fx-font-size: 11px;");
    return label;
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

  private void styleSelector(ComboBox<String> selector) {
    selector.setMaxWidth(Double.MAX_VALUE);
    selector.setStyle("-fx-background-color: #27272a; -fx-border-color: #3f3f46; "
        + "-fx-border-radius: 4; -fx-background-radius: 4; -fx-text-fill: #f4f4f5; "
        + "-fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
    selector.setButtonCell(createUnitCell(false));
    selector.setCellFactory(listView -> {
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
      cell.hoverProperty().addListener((observable, wasHovered, isHovered) ->
          applyUnitCellStyle(cell, true));
      cell.selectedProperty().addListener((observable, wasSelected, isSelected) ->
          applyUnitCellStyle(cell, true));
    }
    return cell;
  }

  private void applyUnitCellStyle(ListCell<String> cell, boolean popupCell) {
    boolean highlighted = popupCell && (cell.isHover() || cell.isSelected());
    String background = highlighted ? "#3f3f46" : "#27272a";
    cell.setStyle("-fx-background-color: " + background
        + "; -fx-text-fill: #f4f4f5; -fx-padding: 6 8 6 8;");
  }
}
