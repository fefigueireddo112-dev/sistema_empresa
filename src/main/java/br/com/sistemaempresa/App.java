package br.com.sistemaempresa;

import br.com.sistemaempresa.service.BackupService;
import br.com.sistemaempresa.service.AuthService;
import br.com.sistemaempresa.service.CommercialService;
import br.com.sistemaempresa.service.DatabaseService;
import br.com.sistemaempresa.service.ReportService;
import br.com.sistemaempresa.model.Funcionario;
import br.com.sistemaempresa.view.LoginView;
import br.com.sistemaempresa.view.MainView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.net.URL;
import java.util.Locale;

public class App extends Application {
    private DatabaseService databaseService;
    private BackupService backupService;
    private Stage stage;

    @Override
    public void start(Stage stage) {
        Locale.setDefault(Locale.of("pt", "BR"));
        this.stage = stage;
        databaseService = new DatabaseService();
        databaseService.load();

        backupService = new BackupService(databaseService);
        backupService.createBackup("startup");

        showLogin();
    }

    private void showLogin() {
        AuthService authService = new AuthService(databaseService);
        LoginView loginView = new LoginView(authService, this::showMain);
        Scene scene = new Scene(loginView.getRoot(), 760, 520);
        addStylesheet(scene, "/styles/light.css");

        stage.setTitle("ORION Midias Digitais - Login");
        stage.setMinWidth(720);
        stage.setMinHeight(500);
        stage.setScene(scene);
        stage.show();
    }

    private void showMain(Funcionario loggedUser) {
        CommercialService commercialService = new CommercialService(databaseService);
        ReportService reportService = new ReportService(databaseService, commercialService);

        MainView mainView = new MainView(databaseService, commercialService, reportService, backupService, loggedUser, this::showLogin);
        Scene scene = new Scene(mainView.getRoot(), 1280, 820);
        addStylesheet(scene, "/styles/light.css");
        mainView.setScene(scene);

        stage.setTitle("ORION Midias Digitais - CRM Comercial");
        stage.setMinWidth(1100);
        stage.setMinHeight(720);
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() {
        if (databaseService != null) {
            databaseService.save();
        }
        if (backupService != null) {
            backupService.createBackup("shutdown");
        }
    }

    public static void main(String[] args) {
        launch(args);
    }

    private void addStylesheet(Scene scene, String path) {
        URL stylesheet = getClass().getResource(path);
        if (stylesheet != null) {
            scene.getStylesheets().add(stylesheet.toExternalForm());
        }
    }
}
