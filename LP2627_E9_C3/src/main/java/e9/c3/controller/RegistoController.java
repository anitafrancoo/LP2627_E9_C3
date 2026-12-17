package e9.c3.controller;

import com.fasterxml.jackson.databind.ObjectMapper;

import e9.c3.dto.RegistoAdminDTO;
import e9.c3.dto.RegistoClienteDTO;
import e9.c3.service.ApiService;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;

public class RegistoController {

    @FXML
    private ComboBox<String> cbTipo;

    @FXML
    private TextField txtNome;

    @FXML
    private TextField txtEmail;

    @FXML
    private PasswordField txtPassword;

    @FXML
    private TextField txtNumeroCliente;

    @FXML
    private Button btnGravar;

    private final ApiService api = new ApiService();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @FXML
    private void initialize() {
        cbTipo.getItems().addAll("Cliente", "Administrador");
        cbTipo.setValue("Cliente");
        // o número de cliente só se aplica a clientes
        txtNumeroCliente.disableProperty().bind(cbTipo.valueProperty().isNotEqualTo("Cliente"));
    }

    // POST /api/clientes ou POST /api/administradores
    @FXML
    private void onGravar() {
        String nome = txtNome.getText().strip();
        String email = txtEmail.getText().strip();
        String password = txtPassword.getText();
        String numero = txtNumeroCliente.getText().strip();
        boolean cliente = "Cliente".equals(cbTipo.getValue());

        // validação no cliente; as regras completas da password são da API
        if (nome.isEmpty()) {
            mostrar(Alert.AlertType.ERROR, "Dados em falta", "Escreve o nome.");
            return;
        }
        if (!email.contains("@") || email.length() < 5) {
            mostrar(Alert.AlertType.ERROR, "Dados inválidos", "Escreve um email válido.");
            return;
        }
        if (password.length() < 8 || password.length() > 16) {
            mostrar(Alert.AlertType.ERROR, "Dados inválidos",
                    "A password deve ter entre 8 e 16 caracteres.");
            return;
        }
        if (cliente && numero.isEmpty()) {
            mostrar(Alert.AlertType.ERROR, "Dados em falta", "Escreve o número de cliente.");
            return;
        }

        Task<ApiService.Resposta> task = new Task<>() {
            @Override
            protected ApiService.Resposta call() throws Exception {
                if (cliente) {
                    String json = objectMapper.writeValueAsString(
                            new RegistoClienteDTO(nome, email, password, numero));
                    return api.postComResposta("/api/clientes", json);
                }
                String json = objectMapper.writeValueAsString(
                        new RegistoAdminDTO(nome, email, password));
                return api.postComResposta("/api/administradores", json);
            }
        };

        task.setOnSucceeded(event -> {
            btnGravar.setDisable(false);
            ApiService.Resposta resposta = task.getValue();
            if (!resposta.sucesso()) {
                mostrar(Alert.AlertType.ERROR, "Não foi possível criar a conta",
                        ApiService.mensagemDeErro(resposta));
                return;
            }
            mostrar(Alert.AlertType.INFORMATION, "Conta criada", "Já podes fazer login.");
            ((Stage) janela()).close();
        });

        task.setOnFailed(event -> {
            btnGravar.setDisable(false);
            mostrar(Alert.AlertType.ERROR, "Sem ligação à API",
                    ApiService.mensagemSemLigacao(task.getException()));
        });

        btnGravar.setDisable(true);
        Thread worker = new Thread(task, "registo");
        worker.setDaemon(true);
        worker.start();
    }

    @FXML
    private void onCancelar() {
        ((Stage) janela()).close();
    }

    private void mostrar(Alert.AlertType tipo, String cabecalho, String mensagem) {
        Alert alert = new Alert(tipo);
        alert.initOwner(janela());
        alert.setHeaderText(cabecalho);
        alert.setContentText(mensagem);
        alert.showAndWait();
    }

    private Window janela() {
        return txtNome.getScene().getWindow();
    }
}