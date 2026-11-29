package com.mansoura.efield.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;

import java.util.Optional;

public abstract class BaseDialog<T> {

  private final Window owner;
  private final Stage stage;
  private final VBox contentArea;
  private final Label validationMessage;
  private T result;
  private double dragOffsetX;
  private double dragOffsetY;

  protected BaseDialog(Window owner, String title) {
    this.owner = owner;
    stage = new Stage(StageStyle.TRANSPARENT);
    if (owner != null) {
      stage.initOwner(owner);
    }
    stage.initModality(Modality.APPLICATION_MODAL);
    stage.setTitle(title);
    stage.setResizable(false);

    Label titleLabel = new Label(title);
    titleLabel.setStyle("-fx-text-fill: #f4f4f5; -fx-font-size: 13px; -fx-font-weight: bold;");

    Button closeButton = new Button("✕");
    closeButton.setFocusTraversable(false);
    closeButton.setStyle("-fx-background-color: transparent; -fx-text-fill: #a1a1aa; "
        + "-fx-font-size: 13px; -fx-background-radius: 4;");
    closeButton.setOnAction(event -> cancel());
    closeButton.setCursor(Cursor.HAND);

    Region headerSpacer = new Region();
    HBox.setHgrow(headerSpacer, Priority.ALWAYS);
    HBox header = new HBox(10, titleLabel, headerSpacer, closeButton);
    header.setAlignment(Pos.CENTER_LEFT);
    header.setPadding(new Insets(10, 14, 10, 16));
    header.setStyle("-fx-border-color: transparent transparent #3f3f46 transparent; "
        + "-fx-border-width: 0 0 1 0;");
    header.setCursor(Cursor.MOVE);
    header.setOnMousePressed(event -> {
      if (closeButton.isHover()) {
        return;
      }
      dragOffsetX = event.getScreenX() - stage.getX();
      dragOffsetY = event.getScreenY() - stage.getY();
    });
    header.setOnMouseDragged(event -> {
      if (closeButton.isHover()) {
        return;
      }
      stage.setX(event.getScreenX() - dragOffsetX);
      stage.setY(event.getScreenY() - dragOffsetY);
    });

    contentArea = new VBox(12);
    contentArea.setPadding(new Insets(16));

    validationMessage = new Label();
    validationMessage.setWrapText(true);
    validationMessage.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 11.5px;");
    validationMessage.setVisible(false);
    validationMessage.setManaged(false);
    contentArea.getChildren().add(validationMessage);

    Button cancelButton = new Button("Cancel");
    cancelButton.setCancelButton(true);
    cancelButton.setStyle("-fx-background-color: #27272a; -fx-text-fill: #e4e4e7; "
        + "-fx-font-size: 11px; -fx-background-radius: 4; -fx-padding: 7 14;");
    cancelButton.setOnAction(event -> cancel());

    Button confirmButton = new Button("Confirm");
    confirmButton.setDefaultButton(true);
    confirmButton.setStyle("-fx-background-color: #3b82f6; -fx-text-fill: white; "
        + "-fx-font-size: 11px; -fx-background-radius: 4; -fx-padding: 7 14;");
    confirmButton.setOnAction(event -> confirm());

    HBox footer = new HBox(8, cancelButton, confirmButton);
    footer.setAlignment(Pos.CENTER_RIGHT);
    footer.setPadding(new Insets(0, 16, 16, 16));

    VBox card = new VBox(header, contentArea, footer);
    card.setStyle("-fx-background-color: #1f1f23; -fx-border-color: #3f3f46; "
        + "-fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8; "
        + "-fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
    card.setEffect(new DropShadow(18, Color.rgb(0, 0, 0, 0.45)));

    Scene scene = new Scene(card);
    scene.setFill(Color.TRANSPARENT);
    scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
      if (event.getCode() == KeyCode.ESCAPE) {
        cancel();
        event.consume();
      } else if (event.getCode() == KeyCode.ENTER) {
        confirm();
        event.consume();
      }
    });
    stage.setScene(scene);
  }

  protected final void setContent(Node content) {
    contentArea.getChildren().add(0, content);
  }

  protected abstract T createResult();

  protected final void setValidationMessage(String message) {
    validationMessage.setText(message == null ? "" : message);
    validationMessage.setManaged(message != null && !message.isBlank());
    validationMessage.setVisible(message != null && !message.isBlank());
  }

  public final Optional<T> showAndWaitResult() {
    result = null;
    stage.sizeToScene();
    if (owner != null && owner.isShowing()) {
      stage.setX(owner.getX() + (owner.getWidth() - stage.getWidth()) / 2);
      stage.setY(owner.getY() + (owner.getHeight() - stage.getHeight()) / 2);
    }
    stage.showAndWait();
    return Optional.ofNullable(result);
  }

  private void confirm() {
    setValidationMessage(null);
    try {
      result = createResult();
      stage.close();
    } catch (IllegalArgumentException exception) {
      setValidationMessage(exception.getMessage());
      stage.sizeToScene();
    }
  }

  private void cancel() {
    result = null;
    stage.close();
  }
}
