package e9.c3.controller;

import java.io.IOException;

import e9.c3.util.Sessao;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

public class MenuAdminController {

    @FXML
    private Label lblBemVindo;

    @FXML
    private void initialize() {
        if (Sessao.estaAutenticado()) {
            lblBemVindo.setText("Administrador: " + Sessao.getUtilizador().nome());
        }
    }

    // Abre o ecrã de gestão de recursos
    @FXML
    private void onGestaoRecursos() {
        try {
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/main-view.fxml")
            );

            Parent root = loader.load();

            Stage stage = new Stage();
            stage.setTitle("Gestão de recursos");
            stage.setScene(new Scene(root));
            stage.show();

        } catch (IOException e) {
            mostrarErro("Não foi possível abrir o ecrã de gestão", e.getMessage());
        }
    }
    
    @FXML
    private void onAbrirAdminRecursos() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/admin-recursos-view.fxml")
            );
            Stage stage = new Stage();
            stage.setTitle("Administração — Espaços e Recursos");
            stage.setScene(new Scene(loader.load()));
            if (lblBemVindo.getScene() != null) {
                stage.initOwner(lblBemVindo.getScene().getWindow());
                stage.initModality(Modality.WINDOW_MODAL);
            }
            stage.show();
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setHeaderText("Erro ao abrir a janela de administração");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    @FXML
    private void onTerminarSessao() {
        try {
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/login-view.fxml")
            );

            Parent root = loader.load();

            Stage stage = new Stage();
            stage.setTitle("Login");
            stage.setScene(new Scene(root));
            stage.show();

            Sessao.terminar();
            ((Stage) janela()).close();

        } catch (IOException e) {
            mostrarErro("Não foi possível abrir o login", e.getMessage());
        }
    }

    private void mostrarErro(String cabecalho, String mensagem) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(janela());
        alert.setHeaderText(cabecalho);
        alert.setContentText(mensagem);
        alert.showAndWait();
    }

    private Window janela() {
        return lblBemVindo.getScene().getWindow();
    }
    
    //Manutenções
    @FXML
    private void onEquipamentos() {
        abrirJanela("/equipamento-view.fxml", "Equipamentos");
    }

    @FXML
    private void onManutencoes() {
        abrirJanela("/manutencao-view.fxml", "Manutenções");
    }

    private void abrirJanela(String caminho, String titulo) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(caminho));
            Parent root = loader.load();

            Stage stage = new Stage();
            stage.setTitle(titulo);
            stage.setScene(new Scene(root));
            stage.show();

        } catch (IOException e) {
            mostrarErro("Não foi possível abrir o ecrã", e.getMessage());
        }
    }
}