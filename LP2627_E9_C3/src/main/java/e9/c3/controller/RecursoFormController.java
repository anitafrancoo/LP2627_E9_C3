package e9.c3.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import e9.c3.dto.RecursoDTO;
import e9.c3.service.ApiService;
import java.util.LinkedHashMap;
import java.util.Map;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class RecursoFormController {

    @FXML
    private TextField nomeField;

    @FXML
    private TextField valorField;

    @FXML
    private TextField capacidadeField;

    @FXML
    private TextField localizacaoField;

    @FXML
    private Button saveButton;

    @FXML
    private Button cancelButton;

    private final ApiService apiService = new ApiService();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private Long editingId;
    private boolean recursoGuardado;

    public void loadRecurso(RecursoDTO recurso) {
        editingId = recurso.id();
        nomeField.setText(recurso.nome() != null ? recurso.nome() : "");
        valorField.setText(recurso.valor() != null ? Double.toString(recurso.valor()) : "0.0");
        capacidadeField.setText(
                recurso.capacidade() != null ? Integer.toString(recurso.capacidade()) : "1");
        localizacaoField.setText(recurso.localizacao() != null ? recurso.localizacao() : "");
    }

    @FXML
    private void onSave() {
        if (editingId == null) {
            showError("ID do recurso em falta.");
            return;
        }

        String nome = nomeField.getText().strip();
        if (nome.isEmpty()) {
            showError("Indica o nome do recurso.");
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
            showError("Indica a localização do recurso.");
            return;
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("nome", nome);
        payload.put("valor", valor);
        payload.put("capacidade", capacidade);
        payload.put("localizacao", localizacao);

        long id = editingId;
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
                apiService.editarRecurso(id, json);
                return null;
            }
        };

        task.setOnSucceeded(event -> {
            recursoGuardado = true;
            formStage.close();
        });

        task.setOnFailed(event -> {
            saveButton.setDisable(false);
            cancelButton.setDisable(false);
            showError(task.getException().getMessage());
        });

        saveButton.setDisable(true);
        cancelButton.setDisable(true);
        Thread worker = new Thread(task, "editar-recurso");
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

    public boolean isRecursoGuardado() {
        return recursoGuardado;
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(nomeField.getScene().getWindow());
        alert.setHeaderText("Não foi possível guardar o recurso");
        alert.setContentText(message);
        alert.showAndWait();
    }
}
