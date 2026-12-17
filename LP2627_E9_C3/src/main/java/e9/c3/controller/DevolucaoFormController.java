package e9.c3.controller;

import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;

import e9.c3.dto.CriarDevolucaoRequest;
import e9.c3.dto.DevolucaoDTO;
import e9.c3.dto.ReservaDTO;
import e9.c3.service.ApiService;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class DevolucaoFormController {

    @FXML private Label reservaLabel;
    @FXML private TextField comprovativoField;
    @FXML private CheckBox danificadoCheck;
    @FXML private Button guardarButton;
    @FXML private Button cancelarButton;

    private final ApiService apiService = new ApiService();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private UUID reservaId;

    //chamado pela janela das reservas, antes do formulário abrir
    public void setReserva(ReservaDTO reserva) {
        reservaId = reserva.id();
        reservaLabel.setText("Reserva " + reserva.id().toString().substring(0, 8) + " | Recurso " + reserva.recursoId() + " | " + reserva.dataInicio() + " a " + reserva.dataFim());
    }

    @FXML
    private void onGuardar() {
        //campo vazio quer dizer "sem comprovativo", e a API recebe null
        String texto = comprovativoField.getText().trim();
        String comprovativo = texto.isEmpty() ? null : texto;

        CriarDevolucaoRequest pedido = new CriarDevolucaoRequest(reservaId, comprovativo, danificadoCheck.isSelected());

        Task<DevolucaoDTO> task = new Task<>() {
            @Override
            protected DevolucaoDTO call() throws Exception {
                String json = apiService.criarDevolucao(objectMapper.writeValueAsString(pedido));
                return objectMapper.readValue(json, DevolucaoDTO.class);
            }
        };

        task.setOnSucceeded(event -> {
            ResultadoDevolucao.mostrar(task.getValue());
            fechar();
        });

        task.setOnFailed(event -> {
            guardarButton.setDisable(false);
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setHeaderText("Não foi possível registar a devolução.");
            alert.setContentText(traduzir(task.getException()));
            alert.showAndWait();
        });

        guardarButton.setDisable(true);
        Thread worker = new Thread(task, "criar-devolucao");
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

    //o ApiService só diz "A API devolveu HTTP 409.", por isso traduzimos o código
    private String traduzir(Throwable erro) {
        String mensagem = String.valueOf(erro.getMessage());
        if (mensagem.contains("HTTP 400")) return "Dados inválidos.";
        if (mensagem.contains("HTTP 404")) return "A reserva não foi encontrada.";
        if (mensagem.contains("HTTP 409")) return "Esta reserva já foi devolvida.";
        return mensagem;
    }
}