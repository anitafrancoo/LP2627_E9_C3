package e9.c3.controller;

import java.time.LocalDate;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;

import e9.c3.dto.CriarReservaRequest;
import e9.c3.dto.ReagendarReservaRequest;
import e9.c3.dto.ReservaDTO;
import e9.c3.service.ApiService;
import e9.c3.util.Sessao;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class ReservaFormController {

    @FXML private Label tituloLabel;
    @FXML private TextField recursoIdField;
    @FXML private TextField clienteIdField;
    @FXML private DatePicker inicioPicker;
    @FXML private DatePicker fimPicker;
    @FXML private Button guardarButton;
    @FXML private Button cancelarButton;

    private final ApiService apiService = new ApiService();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private boolean guardado = false;

    //só tem valor quando o formulário está a ser usado para REAGENDAR
    private UUID reservaEmEdicao = null;

    public boolean isGuardado() {
        return guardado;
    }

    //põe o formulário em modo "reagendar": mostra a reserva e bloqueia os ids
    public void setReserva(ReservaDTO reserva) {
        reservaEmEdicao = reserva.id();
        tituloLabel.setText("Reagendar reserva");
        recursoIdField.setText(String.valueOf(reserva.recursoId()));
        clienteIdField.setText(String.valueOf(reserva.clienteId()));
        recursoIdField.setDisable(true);
        clienteIdField.setDisable(true);
        //as datas chegam como texto ("2026-12-10") e o DatePicker precisa de LocalDate
        inicioPicker.setValue(LocalDate.parse(reserva.dataInicio()));
        fimPicker.setValue(LocalDate.parse(reserva.dataFim()));
    }
    
    public void setClienteAutenticado() {
        clienteIdField.setText(String.valueOf(Sessao.getUtilizador().id()));
        clienteIdField.setDisable(true);
    }

    @FXML
    private void onGuardar() {
        LocalDate inicio = inicioPicker.getValue();
        LocalDate fim = fimPicker.getValue();
        if (inicio == null || fim == null) {
            avisar("Escolha a data de início e a data de fim.");
            return;
        }

        Task<Void> task;

        if (reservaEmEdicao == null) {
            //validar os ids e criar
            Long recursoId;
            UUID clienteId;
            try {
                recursoId = Long.parseLong(recursoIdField.getText().trim());
            } catch (NumberFormatException e) {
                avisar("O ID do recurso tem de ser um número.");
                return;
            }
            try {
                clienteId = UUID.fromString(clienteIdField.getText().trim());
            } catch (IllegalArgumentException e) {
                avisar("O ID do cliente não é um UUID válido.");
                return;
            }

            CriarReservaRequest pedido = new CriarReservaRequest(recursoId, clienteId, inicio.toString(), fim.toString());
            task = new Task<>() {
                @Override
                protected Void call() throws Exception {
                    apiService.criarReserva(objectMapper.writeValueAsString(pedido));
                    return null;
                }
            };
        } else {
            //REAGENDAR: só as datas novas
            UUID id = reservaEmEdicao;
            ReagendarReservaRequest pedido =
                    new ReagendarReservaRequest(inicio.toString(), fim.toString());
            task = new Task<>() {
                @Override
                protected Void call() throws Exception {
                    apiService.reagendarReserva(id.toString(), objectMapper.writeValueAsString(pedido));
                    return null;
                }
            };
        }

        task.setOnSucceeded(event -> {
            guardado = true;
            fechar();
        });

        task.setOnFailed(event -> {
            guardarButton.setDisable(false);
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setHeaderText(reservaEmEdicao == null
                    ? "Não foi possível criar a reserva."
                    : "Não foi possível reagendar a reserva.");
            alert.setContentText(traduzir(task.getException()));
            alert.showAndWait();
        });

        guardarButton.setDisable(true);
        Thread worker = new Thread(task, "guardar-reserva");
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

    //o ApiService só diz "A API devolveu HTTP 404.", por isso traduzimos o código
    private String traduzir(Throwable erro) {
        String mensagem = String.valueOf(erro.getMessage());
        if (mensagem.contains("HTTP 400")) return "Dados inválidos. Verifique as datas.";
        if (mensagem.contains("HTTP 404")) {
            return reservaEmEdicao == null
                    ? "O recurso ou o cliente não foram encontrados."
                    : "A reserva não foi encontrada.";
        }
        return mensagem;
    }
}