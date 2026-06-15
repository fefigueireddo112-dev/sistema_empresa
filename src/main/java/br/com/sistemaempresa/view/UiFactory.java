package br.com.sistemaempresa.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

final class UiFactory {
    private UiFactory() {
    }

    static VBox section(String title, Node... children) {
        Label label = new Label(title);
        label.getStyleClass().add("section-title");
        label.setWrapText(true);
        VBox box = new VBox(12);
        box.getStyleClass().add("section");
        box.getChildren().add(label);
        box.getChildren().addAll(children);
        VBox.setVgrow(box, Priority.ALWAYS);
        return box;
    }

    static VBox metric(String title, String value) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("metric-title");
        titleLabel.setWrapText(true);
        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("metric-value");
        valueLabel.setWrapText(true);
        VBox card = new VBox(8, titleLabel, valueLabel);
        card.getStyleClass().add("metric-card");
        card.setMinWidth(220);
        card.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    static TextField searchField(String prompt) {
        TextField field = new TextField();
        field.setPromptText(prompt);
        field.getStyleClass().add("search-field");
        return field;
    }

    static Button primaryButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("primary-button");
        button.setWrapText(true);
        button.setMinHeight(38);
        return button;
    }

    static Button secondaryButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("secondary-button");
        button.setWrapText(true);
        button.setMinHeight(38);
        return button;
    }

    static HBox toolbar(Node... nodes) {
        HBox box = new HBox(10, nodes);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setPadding(new Insets(0, 0, 8, 0));
        box.setFillHeight(true);
        return box;
    }

    static HBox brandLockup(boolean compact) {
        Label name = new Label(compact ? "ORION" : "ORION MIDIAS DIGITAIS");
        name.getStyleClass().add(compact ? "brand-name-compact" : "brand-name");
        Label descriptor = new Label("Performance Digital");
        descriptor.getStyleClass().add("brand-descriptor");

        VBox text = compact ? new VBox(name) : new VBox(2, name, descriptor);
        HBox lockup = new HBox(text);
        lockup.getStyleClass().add("brand-lockup");
        lockup.setAlignment(Pos.CENTER_LEFT);
        return lockup;
    }
}
