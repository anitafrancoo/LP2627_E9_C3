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

public class MenuClienteController {

    @FXML
    private Label lblBemVindo;

    @FXML
    private void initialize() {
        if (Sessao.estaAutenticado()) {
            lblBemVindo.setText("Cliente: " + Sessao.getUtilizador().nome());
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
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.initOwner(janela());
            alert.setHeaderText("Não foi possível abrir o login");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }
    
    @FXML
    private void onAbrirRecursosCliente() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/cliente-recursos-view.fxml")
            );
            Stage stage = new Stage();
            stage.setTitle("Recursos — Cliente");
            stage.setScene(new Scene(loader.load()));
            if (lblBemVindo.getScene() != null) {
                stage.initOwner(lblBemVindo.getScene().getWindow());
                stage.initModality(Modality.WINDOW_MODAL);
            }
            stage.show();
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setHeaderText("Erro ao abrir a janela de recursos");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    private Window janela() {
        return lblBemVindo.getScene().getWindow();
    }
}
