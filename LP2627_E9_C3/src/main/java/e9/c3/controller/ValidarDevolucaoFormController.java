package e9.c3.controller;

import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;

import e9.c3.dto.DevolucaoDTO;
import e9.c3.dto.ValidarDevolucaoRequest;
import e9.c3.service.ApiService;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class ValidarDevolucaoFormController {

    @FXML private TextField devolucaoIdField;
    @FXML private TextField comprovativoField;
    @FXML private CheckBox danificadoCheck;
    @FXML private Button validarButton;
    @FXML private Button cancelarButton;

    private final ApiService apiService = new ApiService();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @FXML
    private void onValidar() {
        //primeiro valida o que foi escrito, antes de falar com a API
        UUID id = lerUuid(devolucaoIdField.getText());
        if (id == null) {
            avisar("O ID da devolução não é um UUID válido.");
            return;
        }
        String comprovativo = comprovativoField.getText().trim();
        if (comprovativo.isEmpty()) {
            avisar("O comprovativo é obrigatório para validar.");
            return;
        }

        //depois só enviamos "danificado" se a caixa estiver marcada. Sem marca vai null, que quer dizer "não alterar"
        Boolean danificado = danificadoCheck.isSelected() ? Boolean.TRUE : null;
        ValidarDevolucaoRequest pedido = new ValidarDevolucaoRequest(comprovativo, danificado);

        //por ultimo em segundo plano: valida (PUT) e depois vai buscar a devolução atualizada (GET)
        Task<DevolucaoDTO> task = new Task<>() {
            @Override
            protected DevolucaoDTO call() throws Exception {
                apiService.validateReturn(id.toString(), objectMapper.writeValueAsString(pedido));
                String json = apiService.buscarDevolucao(id.toString());
                return objectMapper.readValue(json, DevolucaoDTO.class);
            }
        };

        task.setOnSucceeded(event -> {
            ResultadoDevolucao.mostrar(task.getValue());
            fechar();
        });

        task.setOnFailed(event -> {
            validarButton.setDisable(false);
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setHeaderText("Não foi possível validar a devolução");
            alert.setContentText(traduzir(task.getException()));
            alert.showAndWait();
        });

        validarButton.setDisable(true);
        Thread worker = new Thread(task, "validar-devolucao");
        worker.setDaemon(true);
        worker.start();
    }

    @FXML
    private void onCancelar() {
        fechar();
    }

    private void fechar() {
        ((Stage) cancelarButton.getScene().getWindow()).close();
    }

    private void avisar(String mensagem) {
        new Alert(Alert.AlertType.WARNING, mensagem).showAndWait();
    }

    //devolve o UUID, ou null se o texto não for um UUID válido
    private UUID lerUuid(String texto) {
        try {
            return UUID.fromString(texto.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String traduzir(Throwable erro) {
        String mensagem = String.valueOf(erro.getMessage());
        if (mensagem.contains("HTTP 400")) return "O comprovativo é obrigatório.";
        if (mensagem.contains("HTTP 404")) return "A devolução não foi encontrada.";
        return mensagem;
    }
}