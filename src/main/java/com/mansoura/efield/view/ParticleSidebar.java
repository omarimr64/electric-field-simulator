package com.mansoura.efield.view;

import com.mansoura.efield.model.TestParticle;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;

public class ParticleSidebar extends VBox {

  public static final double WIDTH = 268.0;

  private final Label countBadge = new Label("0");
  private final Button clearAllButton = new Button("Clear All");
  private final VBox cardsContainer = new VBox(8);
  private final Map<TestParticle, ParticleCard> cards = new IdentityHashMap<>();
  private List<TestParticle> displayedParticles = List.of();
  private TestParticle selectedParticle;
  private Consumer<TestParticle> onDeleteParticle = particle -> {};
  private Consumer<TestParticle> onParticleHover = particle -> {};
  private Consumer<TestParticle> onParticleSelected = particle -> {};
  private Consumer<TestParticle> onParticleNameChanged = particle -> {};
  private Runnable onClearAll = () -> {};

  public ParticleSidebar() {
    setMinWidth(WIDTH);
    setPrefWidth(WIDTH);
    setMaxWidth(WIDTH);
    setPadding(new Insets(12, 10, 12, 10));
    setSpacing(12);
    setStyle("-fx-background-color: #121215; "
        + "-fx-border-color: transparent #27272a transparent transparent; "
        + "-fx-border-width: 0 1 0 0;");
    Label title = new Label("Test Particles");
    title.setStyle("-fx-text-fill: #f4f4f5; -fx-font-size: 15px; -fx-font-weight: bold;");
    countBadge.setAlignment(Pos.CENTER);
    countBadge.setMinWidth(20);
    countBadge.setStyle("-fx-background-color: #27272a; -fx-background-radius: 9; "
        + "-fx-text-fill: #e4e4e7; -fx-font-size: 12.5px; -fx-font-weight: bold; "
        + "-fx-padding: 2 6;");

    Region headerSpacer = new Region();
    HBox.setHgrow(headerSpacer, Priority.ALWAYS);
    clearAllButton.setCursor(Cursor.HAND);
    clearAllButton.setStyle("-fx-background-color: transparent; -fx-text-fill: #a1a1aa; "
        + "-fx-font-size: 12.5px; -fx-padding: 3 4;");
    clearAllButton.setOnAction(event -> onClearAll.run());

    HBox header = new HBox(6, title, countBadge, headerSpacer, clearAllButton);
    header.setAlignment(Pos.CENTER_LEFT);

    cardsContainer.setFillWidth(true);
    cardsContainer.setStyle("-fx-background-color: #121215;");
    ScrollPane scrollPane = new ScrollPane(cardsContainer);
    scrollPane.setFitToWidth(true);
    scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
    scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
    scrollPane.setStyle("-fx-background-color: transparent; -fx-background: #121215; "
        + "-fx-border-color: transparent;");
    VBox.setVgrow(scrollPane, Priority.ALWAYS);
    getChildren().addAll(header, scrollPane);
  }

  public void setOnDeleteParticle(Consumer<TestParticle> callback) {
    onDeleteParticle = callback == null ? particle -> {} : callback;
  }

  public void setOnParticleHover(Consumer<TestParticle> callback) {
    onParticleHover = callback == null ? particle -> {} : callback;
  }

  public void setOnParticleSelected(Consumer<TestParticle> callback) {
    onParticleSelected = callback == null ? particle -> {} : callback;
  }

  public void setOnParticleNameChanged(Consumer<TestParticle> callback) {
    onParticleNameChanged = callback == null ? particle -> {} : callback;
  }

  public void setOnClearAll(Runnable callback) {
    onClearAll = callback == null ? () -> {} : callback;
  }

  public TestParticle getSelectedParticle() {
    return selectedParticle;
  }

  public void updateParticles(List<TestParticle> particles,
      ToDoubleFunction<TestParticle> externalPotentialProvider) {
    List<TestParticle> activeParticles = particles.stream()
        .filter(particle -> particle.isActive() || particle.isCaptured())
        .toList();
    countBadge.setText(Integer.toString(activeParticles.size()));
    clearAllButton.setDisable(particles.isEmpty());

    boolean listChanged = !sameParticleOrder(displayedParticles, activeParticles);
    TestParticle newestParticle = null;
    if (listChanged) {
      for (TestParticle particle : activeParticles) {
        if (!displayedParticles.contains(particle)) {
          newestParticle = particle;
        }
      }
      Iterator<TestParticle> iterator = cards.keySet().iterator();
      while (iterator.hasNext()) {
        if (!activeParticles.contains(iterator.next())) {
          iterator.remove();
        }
      }
      List<ParticleCard> orderedCards = new ArrayList<>(activeParticles.size());
      for (TestParticle particle : activeParticles) {
        orderedCards.add(cards.computeIfAbsent(particle, key -> new ParticleCard(key)));
      }
      cardsContainer.getChildren().setAll(orderedCards.stream().map(card -> card.root).toList());
      displayedParticles = List.copyOf(activeParticles);
    }

    for (TestParticle particle : activeParticles) {
      cards.get(particle).update(externalPotentialProvider.applyAsDouble(particle));
    }

    if (newestParticle != null) {
      selectParticle(newestParticle);
    } else if (selectedParticle == null || !activeParticles.contains(selectedParticle)) {
      selectParticle(activeParticles.isEmpty() ? null : activeParticles.get(activeParticles.size() - 1));
    } else {
      applySelectionStyles();
    }
  }

  private void selectParticle(TestParticle particle) {
    if (selectedParticle == particle) {
      applySelectionStyles();
      return;
    }
    selectedParticle = particle;
    applySelectionStyles();
    onParticleSelected.accept(particle);
  }

  private void applySelectionStyles() {
    for (ParticleCard card : cards.values()) {
      card.applyCardStyle(card.root.isHover());
    }
  }

  private boolean sameParticleOrder(List<TestParticle> first, List<TestParticle> second) {
    if (first.size() != second.size()) {
      return false;
    }
    for (int i = 0; i < first.size(); i++) {
      if (first.get(i) != second.get(i)) {
        return false;
      }
    }
    return true;
  }

  private final class ParticleCard {
    private final TestParticle particle;
    private final VBox root = new VBox(5);
    private final Circle statusDot = new Circle(4);
    private final Label symbolLabel = new Label();
    private final Label nameLabel = new Label();
    private final Label capturedBadge = new Label("Captured");
    private final TextField nameField = new TextField();
    private final Label speedLabel = new Label();
    private final Label positionLabel = new Label();
    private final Label potentialLabel = new Label();
    private boolean editingName;

    private ParticleCard(TestParticle particle) {
      this.particle = particle;
      symbolLabel.setFont(Font.font("Inter", 12.5));
      symbolLabel.setStyle("-fx-text-fill: #d4d4d8; -fx-background-color: #27272a; "
          + "-fx-background-radius: 4; -fx-padding: 3 5;");
      nameLabel.setMaxWidth(145);
      nameLabel.setFont(Font.font("Inter", FontWeight.SEMI_BOLD, 14));
      nameLabel.setStyle("-fx-text-fill: #f4f4f5; -fx-text-overrun: ellipsis;");
      nameLabel.setCursor(Cursor.HAND);
      nameLabel.setOnMouseClicked(event -> {
        event.consume();
        beginNameEdit();
      });
      capturedBadge.setStyle("-fx-background-color: #3b2b13; -fx-text-fill: #fbbf24; "
          + "-fx-font-size: 9px; -fx-background-radius: 4; -fx-padding: 2 5;");
      capturedBadge.setManaged(false);
      capturedBadge.setVisible(false);

      nameField.setStyle("-fx-background-color: #27272a; -fx-control-inner-background: #27272a; "
          + "-fx-text-fill: #f4f4f5; -fx-padding: 3 5; "
          + "-fx-border-color: #3b82f6; -fx-border-radius: 3; -fx-background-radius: 3; "
          + "-fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
      nameField.setFont(Font.font("Inter", FontWeight.SEMI_BOLD, 14));
      nameField.setPrefWidth(125);
      nameField.setMaxWidth(132);
      nameField.setManaged(false);
      nameField.setVisible(false);
      nameField.setOnAction(event -> finishNameEdit());
      nameField.focusedProperty().addListener((observable, wasFocused, isFocused) -> {
        if (!isFocused) {
          finishNameEdit();
        }
      });
      nameField.setOnKeyPressed(event -> {
        if (event.getCode() == KeyCode.ESCAPE) {
          nameField.setText(particle.getName());
          finishNameEdit();
          event.consume();
        }
      });

      Button deleteButton = new Button("×");
      deleteButton.setCursor(Cursor.HAND);
      deleteButton.setFocusTraversable(false);
      deleteButton.setStyle("-fx-background-color: transparent; -fx-text-fill: #a1a1aa; "
          + "-fx-font-size: 13px; -fx-padding: 0 2;");
      deleteButton.setOnAction(event -> onDeleteParticle.accept(particle));

      Region identitySpacer = new Region();
      HBox.setHgrow(identitySpacer, Priority.ALWAYS);
      HBox identity = new HBox(5, statusDot, symbolLabel, nameLabel, nameField,
          capturedBadge, identitySpacer, deleteButton);
      identity.setAlignment(Pos.CENTER_LEFT);
      speedLabel.setFont(Font.font("Monospaced", 12.5));
      positionLabel.setFont(Font.font("Monospaced", 12.5));
      potentialLabel.setFont(Font.font("Monospaced", 12.5));
      speedLabel.setTextFill(Color.web("#d4d4d8"));
      positionLabel.setTextFill(Color.web("#a1a1aa"));
      potentialLabel.setTextFill(Color.web("#4ade80"));
      root.setPadding(new Insets(10, 12, 10, 12));
      root.setStyle("-fx-background-color: #1f1f23; -fx-border-color: #3f3f46; "
          + "-fx-border-width: 1; -fx-border-radius: 6; -fx-background-radius: 6;");
      root.getChildren().addAll(identity, speedLabel, positionLabel, potentialLabel);
      root.setOnMouseEntered(event -> {
        applyCardStyle(true);
        onParticleHover.accept(particle);
      });
      root.setOnMouseExited(event -> {
        applyCardStyle(false);
        onParticleHover.accept(null);
      });
      root.setOnMouseClicked(event -> {
        selectParticle(particle);
      });
    }

    private void update(double externalPotential) {
      statusDot.setFill(particle.getTrailColor());
      symbolLabel.setText(particle.getSymbol());
      if (!editingName) {
        nameLabel.setText(particle.getName());
      }
      capturedBadge.setManaged(particle.isCaptured());
      capturedBadge.setVisible(particle.isCaptured());
      nameLabel.setMaxWidth(particle.isCaptured() ? 100.0 : 145.0);
      nameField.setMaxWidth(particle.isCaptured() ? 85.0 : 132.0);
      speedLabel.setText(String.format(Locale.ROOT, "|v| %.2e m/s",
          particle.getVelocity().magnitude()));
      positionLabel.setText(String.format(Locale.ROOT, "x %.3f, y %.3f m",
          particle.getPosition().getX(), particle.getPosition().getY()));
      potentialLabel.setText(formatPotential(externalPotential));
    }

    private String formatPotential(double potential) {
      double magnitude = Math.abs(potential);
      if (magnitude >= 1_000.0) {
        return String.format(Locale.ROOT, "V: %+.2f kV", potential / 1_000.0);
      }
      if (magnitude > 0.0 && magnitude < 1.0) {
        return String.format(Locale.ROOT, "V: %+.2f mV", potential * 1_000.0);
      }
      return String.format(Locale.ROOT, "V: %+.2f V", potential);
    }

    private void beginNameEdit() {
      editingName = true;
      nameField.setText(particle.getName());
      nameLabel.setManaged(false);
      nameLabel.setVisible(false);
      nameField.setManaged(true);
      nameField.setVisible(true);
      nameField.requestFocus();
      nameField.selectAll();
    }

    private void finishNameEdit() {
      if (!editingName) {
        return;
      }
      editingName = false;
      String updatedName = nameField.getText();
      if (updatedName != null && !updatedName.isBlank()) {
        particle.setName(updatedName);
      }
      nameLabel.setText(particle.getName());
      nameField.setManaged(false);
      nameField.setVisible(false);
      nameLabel.setManaged(true);
      nameLabel.setVisible(true);
      onParticleNameChanged.accept(particle);
    }

    private void applyCardStyle(boolean hovered) {
      boolean selected = selectedParticle == particle;
      String border = selected ? "#3b82f6" : hovered ? "#52525b" : "#3f3f46";
      root.setStyle("-fx-background-color: " + (hovered ? "#242429" : "#1f1f23")
          + "; -fx-border-color: " + border + "; "
          + "-fx-border-width: 1; -fx-border-radius: 6; -fx-background-radius: 6;");
    }
  }
}
