package e9.c3.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import e9.c3.dto.EstadoRecurso;
import e9.c3.dto.TipoEspaco;
import e9.c3.service.ApiService;
import java.util.LinkedHashMap;
import java.util.Map;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class EspacoFormController {

    @FXML
    private TextField nomeField;

    @FXML
    private TextField valorField;

    @FXML
    private TextField capacidadeField;

    @FXML
    private TextField localizacaoField;

    @FXML
    private ComboBox<TipoEspaco> tipoComboBox;

    @FXML
    private Button saveButton;

    @FXML
    private Button cancelButton;

    private final ApiService apiService = new ApiService();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private boolean espacoCriado;

    @FXML
    private void initialize() {
        tipoComboBox.getItems().addAll(TipoEspaco.values());
        if (!tipoComboBox.getItems().isEmpty()) {
            tipoComboBox.getSelectionModel().selectFirst();
        }
    }

    @FXML
    private void onSave() {
        String nome = nomeField.getText().strip();
        if (nome.isEmpty()) {
            showError("Indica o nome do espaço.");
            return;
        }

        double valor;
        try {
            valor = Double.parseDouble(valorField.getText().strip());
        } catch (NumberFormatException e) {
            showError("Indica o valor como um número válido.");
            return;
        }

        int capacidade;
        try {
            capacidade = Integer.parseInt(capacidadeField.getText().strip());
        } catch (NumberFormatException e) {
            showError("Indica a capacidade como um número inteiro.");
            return;
        }

        String localizacao = localizacaoField.getText().strip();
        if (localizacao.isEmpty()) {
            showError("Indica a localização do espaço.");
            return;
        }

        TipoEspaco tipo = tipoComboBox.getValue();
        if (tipo == null) {
            showError("Seleciona o tipo de espaço.");
            return;
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("nome", nome);
        payload.put("valor", valor);
        payload.put("capacidade", capacidade);
        payload.put("localizacao", localizacao);
        payload.put("tipo", tipo);
        payload.put("estado", EstadoRecurso.DISPONIVEL);

        Stage formStage = (Stage) nomeField.getScene().getWindow();
        formStage.setOnCloseRequest(event -> {
            if (saveButton.isDisabled()) {
                event.consume();
            }
        });

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                String json = objectMapper.writeValueAsString(payload);
                apiService.criarEspaco(json);
                return null;
            }
        };

        task.setOnSucceeded(event -> {
            espacoCriado = true;
            formStage.close();
        });

        task.setOnFailed(event -> {
            saveButton.setDisable(false);
            cancelButton.setDisable(false);
            showError(task.getException().getMessage());
        });

        saveButton.setDisable(true);
        cancelButton.setDisable(true);
        Thread worker = new Thread(task, "criar-espaco");
        worker.setDaemon(true);
        worker.start();
    }

    @FXML
    private void onCancel() {
        if (!saveButton.isDisabled()) {
            Stage formStage = (Stage) nomeField.getScene().getWindow();
            formStage.close();
        }
    }

    public boolean isEspacoCriado() {
        return espacoCriado;
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(nomeField.getScene().getWindow());
        alert.setHeaderText("Não foi possível guardar o espaço");
        alert.setContentText(message);
        alert.showAndWait();
    }
}
