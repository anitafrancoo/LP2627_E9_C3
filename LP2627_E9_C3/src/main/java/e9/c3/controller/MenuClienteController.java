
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
            lblBemVindo.setText(
                    "Cliente: " + Sessao.getUtilizador().nome());
        }
    }

    @FXML
    private void onAbrirAreaPessoal() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/area-pessoal-view.fxml"));

            Parent root = loader.load();

            Stage stage = new Stage();
            stage.setTitle("Área pessoal");
            stage.setScene(new Scene(root));
            stage.initOwner(janela());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.show();

        } catch (IOException e) {
            mostrarErro("Erro ao abrir a área pessoal", e.getMessage());
        }
    }

    @FXML
    private void onAbrirRecursosCliente() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/cliente-recursos-view.fxml"));

            Stage stage = new Stage();
            stage.setTitle("Recursos — Cliente");
            stage.setScene(new Scene(loader.load()));
            stage.initOwner(janela());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.show();

        } catch (IOException e) {
            mostrarErro("Erro ao abrir a janela de recursos",
                    e.getMessage());
        }
    }

    @FXML
    private void onTerminarSessao() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/login-view.fxml"));

            Parent root = loader.load();

            Stage stage = new Stage();
            stage.setTitle("Login");
            stage.setScene(new Scene(root));
            stage.show();

            Sessao.terminar();
            ((Stage) janela()).close();

        } catch (IOException e) {
            mostrarErro("Não foi possível abrir o login",
                    e.getMessage());
        }
    }
    
    @FXML
    private void onReservarRecurso() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/reserva-form.fxml"));
            Parent root = loader.load();

            ReservaFormController controller = loader.getController();
            controller.setClienteAutenticado();

            Stage stage = new Stage();
            stage.setTitle("Nova reserva");
            stage.setScene(new Scene(root));
            stage.initOwner(janela());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.showAndWait();

            if (controller.isGuardado()) {
                new Alert(Alert.AlertType.INFORMATION, "Reserva criada com sucesso!" ).showAndWait();
            }

        } catch (IOException e) {
            mostrarErro("Erro ao abrir a reserva", e.getMessage());
        }
    }
    
    @FXML
    private void onMinhasReservas() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/minhas-reservas-view.fxml"));

            Stage stage = new Stage();
            stage.setTitle("Minhas reservas");
            stage.setScene(new Scene(loader.load()));
            stage.initOwner(janela());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.show();

        } catch (IOException e) {
            mostrarErro("Erro ao abrir as reservas", e.getMessage());
        }
    }

    private Window janela() {
        return lblBemVindo.getScene().getWindow();
    }

    private void mostrarErro(String titulo, String mensagem) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(janela());
        alert.setHeaderText(titulo);
        alert.setContentText(mensagem);
        alert.showAndWait();
    }
}
