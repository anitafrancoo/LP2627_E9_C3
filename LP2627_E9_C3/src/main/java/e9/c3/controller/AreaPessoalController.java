
package e9.c3.controller;

import java.time.format.DateTimeFormatter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import e9.c3.dto.ClienteDTO;
import e9.c3.service.ApiService;
import e9.c3.util.Sessao;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import javafx.stage.Window;

public class AreaPessoalController {

    @FXML
    private Label lblNome;

    @FXML
    private Label lblEmail;

    @FXML
    private Label lblNumeroCliente;

    @FXML
    private Label lblAtrasos;

    @FXML
    private Label lblEstragos;

    @FXML
    private Label lblRestricao;

    @FXML
    private Label lblReservas;

    @FXML
    private Button btnAtualizar;

    private final ApiService api = new ApiService();

    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule());

    @FXML
    private void initialize() {
        carregarDados();
    }

    // GET /api/clientes/{id}
    @FXML
    private void carregarDados() {

        if (Sessao.id() == null) {
            mostrarErro("Sessão inválida",
                    "Não existe um utilizador autenticado.");
            return;
        }

        btnAtualizar.setDisable(true);

        Task<ClienteDTO> task = new Task<>() {
            @Override
            protected ClienteDTO call() throws Exception {

                String json = api.get("/api/clientes/" + Sessao.id());

                return mapper.readValue(json, ClienteDTO.class);
            }
        };

        task.setOnSucceeded(event -> {
            mostrarDados(task.getValue());
            btnAtualizar.setDisable(false);
        });

        task.setOnFailed(event -> {
            btnAtualizar.setDisable(false);

            mostrarErro("Erro ao carregar os dados",
                    task.getException().getMessage());
        });

        Thread worker = new Thread(task, "carregar-area-pessoal");
        worker.setDaemon(true);
        worker.start();
    }

    private void mostrarDados(ClienteDTO cliente) {

        lblNome.setText("Nome: " + cliente.nome());
        lblEmail.setText("Email: " + cliente.email());
        lblNumeroCliente.setText(
                "Número de cliente: " + cliente.numeroCliente());

        lblAtrasos.setText(
                "Número de atrasos: " + valorOuZero(cliente.numeroAtrasos()));

        lblEstragos.setText(
                "Número de estragos: " + valorOuZero(cliente.numeroEstragos()));

        String restricao;

        if (cliente.dataFimRestricao() == null) {
            restricao = "Sem restrição";
        } else {
            restricao = cliente.dataFimRestricao().format(
                    DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        }

        lblRestricao.setText("Fim da restrição: " + restricao);

        lblReservas.setText(
                "Total de reservas: " + cliente.totalReservas());
    }

    private int valorOuZero(Integer valor) {
        return valor == null ? 0 : valor;
    }

    private void mostrarErro(String titulo, String mensagem) {

        Alert alert = new Alert(Alert.AlertType.ERROR);

        Window owner = lblNome.getScene() == null
                ? null
                : lblNome.getScene().getWindow();

        if (owner != null) {
            alert.initOwner(owner);
        }

        alert.setTitle("Área pessoal");
        alert.setHeaderText(titulo);
        alert.setContentText(mensagem);
        alert.showAndWait();
    }

    @FXML
    private void onFechar() {
        Stage stage = (Stage) lblNome.getScene().getWindow();
        stage.close();
    }
}
