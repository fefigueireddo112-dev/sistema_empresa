package br.com.sistemaempresa.view;

import br.com.sistemaempresa.model.Funcionario;
import br.com.sistemaempresa.service.AuthService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public class LoginView {
    private final AuthService authService;
    private final Consumer<Funcionario> onLoginSuccess;
    private final BorderPane root = new BorderPane();

    public LoginView(AuthService authService, Consumer<Funcionario> onLoginSuccess) {
        this.authService = authService;
        this.onLoginSuccess = onLoginSuccess;
        build();
    }

    public Parent getRoot() {
        return root;
    }

    private void build() {
        root.getStyleClass().add("login-root");

        Label title = new Label("CRM Comercial Orion");
        title.getStyleClass().add("login-title");
        Label subtitle = new Label("Gestao de clientes, contratos, metas e performance digital.");
        subtitle.getStyleClass().add("login-subtitle");

        TextField usuario = new TextField();
        usuario.setPromptText("Usuário");
        usuario.setMaxWidth(320);

        PasswordField senha = new PasswordField();
        senha.setPromptText("Senha");
        senha.setMaxWidth(320);

        Label feedback = new Label();
        feedback.getStyleClass().add("login-feedback");

        Button entrar = UiFactory.primaryButton("Entrar");
        entrar.setDefaultButton(true);
        entrar.setMaxWidth(320);
        entrar.setOnAction(event -> login(usuario, senha, feedback));
        senha.setOnAction(event -> login(usuario, senha, feedback));

        Label hint = new Label("Informe suas credenciais para acessar o CRM.");
        hint.getStyleClass().add("login-hint");

        VBox card = new VBox(12, title, subtitle, usuario, senha, entrar, feedback, hint);
        card.getStyleClass().add("login-card");
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(28));
        card.setMaxWidth(420);

        ImageView backgroundLogo = logoBackground();
        StackPane stage = new StackPane(backgroundLogo, card);
        stage.getStyleClass().add("login-stage");
        StackPane.setAlignment(backgroundLogo, Pos.CENTER_RIGHT);
        StackPane.setAlignment(card, Pos.CENTER_LEFT);

        root.setCenter(stage);
        BorderPane.setAlignment(stage, Pos.CENTER);
        root.setPadding(new Insets(40));
    }

    private void login(TextField usuario, PasswordField senha, Label feedback) {
        authService.login(usuario.getText(), senha.getText()).ifPresentOrElse(onLoginSuccess, () -> {
            feedback.setText("Usuario ou senha invalidos.");
            senha.clear();
            senha.requestFocus();
        });
    }

    private ImageView logoBackground() {
        var resource = getClass().getResource("/images/orion-logo.jpeg");
        ImageView logo = new ImageView();
        if (resource != null) {
            logo.setImage(new Image(resource.toExternalForm()));
        }
        logo.getStyleClass().add("login-logo-background");
        logo.setPreserveRatio(true);
        logo.setFitWidth(520);
        logo.setMouseTransparent(true);
        return logo;
    }
}
