package e9.c3.controller;

import com.fasterxml.jackson.databind.ObjectMapper;

import e9.c3.dto.LoginDTO;
import e9.c3.dto.UtilizadorDTO;
import e9.c3.service.ApiService;
import e9.c3.util.Sessao;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

public class LoginController {

    @FXML
    private TextField txtEmail;

    @FXML
    private PasswordField txtPassword;

    @FXML
    private Button btnEntrar;

    private final ApiService api = new ApiService();
    private final ObjectMapper objectMapper = new ObjectMapper();

    // POST /api/login
    @FXML
    private void onLogin() {

        String email = txtEmail.getText().strip();
        String password = txtPassword.getText();

        // Verifica se os campos estão preenchidos
        if (email.isEmpty() || password.isEmpty()) {
            mostrarErro("Login", "Preenche o email e a password.");
            return;
        }

        Task<ApiService.Resposta> task = new Task<>() {
            @Override
            protected ApiService.Resposta call() throws Exception {

                String json = objectMapper.writeValueAsString(
                    new LoginDTO(email, password)
                );

                return api.postComResposta("/api/login", json);
            }
        };

        task.setOnSucceeded(event -> {

            btnEntrar.setDisable(false);

            ApiService.Resposta resposta = task.getValue();

            if (!resposta.sucesso()) {

                String mensagem;

                if (resposta.status() == 401) {
                    mensagem = "Email ou password inválidos.";
                } else {
                    mensagem = ApiService.mensagemDeErro(resposta);
                }

                mostrarErro("Login inválido", mensagem);
                return;
            }

            try {
                UtilizadorDTO utilizador = objectMapper.readValue(
                    resposta.corpo(),
                    UtilizadorDTO.class
                );

                Sessao.iniciar(utilizador);

                abrirMenuPorPapel();

            } catch (Exception e) {
                Sessao.terminar();
                mostrarErro("Erro no login", e.getMessage());
            }
        });

        task.setOnFailed(event -> {

            btnEntrar.setDisable(false);

            mostrarErro(
                "Sem ligação à API",
                ApiService.mensagemSemLigacao(task.getException())
            );
        });

        btnEntrar.setDisable(true);

        Thread worker = new Thread(task, "login");
        worker.setDaemon(true);
        worker.start();
    }

    // Abre o formulário de registo
    @FXML
    private void onRegistar() {

        try {
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/registo-view.fxml")
            );

            Parent root = loader.load();

            Stage stage = new Stage();
            stage.setTitle("Criar conta");
            stage.setScene(new Scene(root));
            stage.initOwner(janela());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.show();

        } catch (Exception e) {
            mostrarErro(
                "Não foi possível abrir o formulário",
                e.getMessage()
            );
        }
    }

    // Abre o menu correspondente ao tipo de utilizador
    private void abrirMenuPorPapel() throws Exception {

        String caminho;
        String titulo;

        if (Sessao.isAdmin()) {
            caminho = "/menu-admin-view.fxml";
            titulo = "Menu do administrador";

        } else if (Sessao.isCliente()) {
            caminho = "/menu-cliente-view.fxml";
            titulo = "Menu do cliente";

        } else {
            Sessao.terminar();

            mostrarErro(
                "Papel desconhecido",
                "A API devolveu um papel que o cliente não reconhece."
            );

            return;
        }

        FXMLLoader loader = new FXMLLoader(
            getClass().getResource(caminho)
        );

        Parent root = loader.load();

        Stage stage = new Stage();
        stage.setTitle(titulo);
        stage.setScene(new Scene(root));
        stage.show();

        // Fecha a janela de login
        ((Stage) janela()).close();
    }

    private void mostrarErro(String cabecalho, String mensagem) {

        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(janela());
        alert.setHeaderText(cabecalho);
        alert.setContentText(mensagem);
        alert.showAndWait();
    }

    private Window janela() {
        return txtEmail.getScene().getWindow();
    }
}
