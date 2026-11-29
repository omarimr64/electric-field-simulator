package com.mansoura.efield.view;

import com.mansoura.efield.model.OriginMode;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.EnumMap;
import java.util.Map;

public class OriginDialog extends BaseDialog<OriginMode> {

  private final ToggleGroup originGroup = new ToggleGroup();
  private final Map<OriginMode, RadioButton> originButtons = new EnumMap<>(OriginMode.class);

  public OriginDialog(Window owner, OriginMode currentMode) {
    super(owner, "Choose Simulation Origin");

    VBox options = new VBox(10);
    options.setPadding(new Insets(2, 0, 2, 0));
    for (OriginMode mode : OriginMode.values()) {
      RadioButton button = new RadioButton(mode.toString());
      button.setToggleGroup(originGroup);
      button.setStyle("-fx-text-fill: #e4e4e7; -fx-font-size: 12px; -fx-mark-color: #3b82f6;");
      originButtons.put(mode, button);
      options.getChildren().add(button);
    }
    RadioButton selectedButton = originButtons.get(currentMode);
    if (selectedButton == null) {
      throw new IllegalArgumentException("Select a valid origin mode.");
    }
    selectedButton.setSelected(true);

    setContent(options);
  }

  @Override
  protected OriginMode createResult() {
    if (originGroup.getSelectedToggle() == null) {
      throw new IllegalArgumentException("Select an origin position.");
    }
    for (Map.Entry<OriginMode, RadioButton> entry : originButtons.entrySet()) {
      if (entry.getValue().isSelected()) {
        return entry.getKey();
      }
    }
    throw new IllegalArgumentException("Select a valid origin position.");
  }
}