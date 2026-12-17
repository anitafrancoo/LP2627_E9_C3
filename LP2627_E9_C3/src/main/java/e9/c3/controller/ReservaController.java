package e9.c3.controller;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import e9.c3.dto.ReservaDTO;
import e9.c3.service.ApiService;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class ReservaController {

    //estes campos ligam-se aos elementos do FXML pelo nome (fx:id)
    @FXML private TableView<ReservaDTO> reservasTable;
    @FXML private TableColumn<ReservaDTO, String> reservaIdColumn;
    @FXML private TableColumn<ReservaDTO, Long> recursoColumn;
    @FXML private TableColumn<ReservaDTO, String> clienteColumn;
    @FXML private TableColumn<ReservaDTO, String> inicioColumn;
    @FXML private TableColumn<ReservaDTO, String> fimColumn;
    @FXML private TableColumn<ReservaDTO, String> estadoColumn;
    @FXML private TableColumn<ReservaDTO, BigDecimal> precoColumn;

    @FXML private Button atualizarButton;
    @FXML private Button reagendarButton;
    @FXML private Button devolverButton;

    private final ApiService apiService = new ApiService();
    private final ObjectMapper objectMapper = new ObjectMapper();

    //o JavaFX chama este método sozinho, depois de ligar os campos acima ao FXML
    @FXML
    private void initialize() {
        reservasTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        //cada coluna diz que valor da reserva (ReservaDTO) mostrar
        reservaIdColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(curto(c.getValue().id())));
        recursoColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().recursoId()));
        clienteColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(curto(c.getValue().clienteId())));
        inicioColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().dataInicio()));
        fimColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().dataFim()));
        estadoColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().estado()));
        precoColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().precoFinal()));

        reservasTable.setPlaceholder(new Label("Clique em Atualizar para mostrar as reservas."));

        //reagendar e Devolver só ficam ativos quando há uma reserva selecionada
        var semSelecao = reservasTable.getSelectionModel().selectedItemProperty().isNull();
        reagendarButton.disableProperty().bind(semSelecao.or(atualizarButton.disableProperty()));
        devolverButton.disableProperty().bind(semSelecao.or(atualizarButton.disableProperty()));
    }

    @FXML
    private void onAtualizar() {
        //o pedido corre num "Task" (em segundo plano), para a janela não bloquear
        Task<List<ReservaDTO>> task = new Task<>() {
            @Override
            protected List<ReservaDTO> call() throws Exception {
                String json = apiService.listarReservas();
                return objectMapper.readValue(json, new TypeReference<List<ReservaDTO>>() {});
            }
        };

        task.setOnSucceeded(event -> {
            reservasTable.getItems().setAll(task.getValue());
            reservasTable.setPlaceholder(new Label("Não existem reservas."));
            atualizarButton.setDisable(false);
        });

        task.setOnFailed(event -> {
            atualizarButton.setDisable(false);
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setHeaderText("Não foi possível mostrar as reservas.");
            alert.setContentText(task.getException().getMessage());
            alert.showAndWait();
        });

        atualizarButton.setDisable(true);
        Thread worker = new Thread(task, "mostrar-reservas");
        worker.setDaemon(true);
        worker.start();
    }

   
    @FXML
    private void onNova() {
        abrirFormulario("Nova reserva", null);
    }

    @FXML
    private void onReagendar() {
        ReservaDTO selecionada = reservasTable.getSelectionModel().getSelectedItem();
        if (selecionada == null) return;
        //a lambda diz o que fazer com o formulário antes de ele abrir
        abrirFormulario("Reagendar reserva", form -> form.setReserva(selecionada));
    }

    //abre o formulário numa janela própria. "preparar" é opcional: é a ação a fazer com o controller do formulário antes de ele aparecer (por exemplo, mostrar a reserva).
    private void abrirFormulario(String titulo, Consumer<ReservaFormController> preparar) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/reserva-form.fxml"));
            Parent root = loader.load();
            ReservaFormController form = loader.getController();
            if (preparar != null) {
                preparar.accept(form);
            }

            Stage dialogo = new Stage();
            dialogo.setTitle(titulo);
            dialogo.initOwner(reservasTable.getScene().getWindow());
            dialogo.initModality(Modality.APPLICATION_MODAL);   
            dialogo.setScene(new Scene(root));
            dialogo.showAndWait();                               

            if (form.isGuardado()) {
                onAtualizar();                                  
            }
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setHeaderText("Não foi possível abrir o formulário.");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }
    @FXML
    private void onDevolver() {
        ReservaDTO selecionada = reservasTable.getSelectionModel().getSelectedItem();
        if (selecionada == null) return;

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/devolucao-form.fxml"));
            Parent root = loader.load();
            DevolucaoFormController form = loader.getController();
            form.setReserva(selecionada);

            Stage dialogo = new Stage();
            dialogo.setTitle("Devolver reserva");
            dialogo.initOwner(reservasTable.getScene().getWindow());
            dialogo.initModality(Modality.APPLICATION_MODAL);
            dialogo.setScene(new Scene(root));
            dialogo.showAndWait();
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setHeaderText("Não foi possível abrir o formulário.");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }
    
    @FXML
    private void onValidar() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/validar-form.fxml"));
            Parent root = loader.load();

            Stage dialogo = new Stage();
            dialogo.setTitle("Validar devolução");
            dialogo.initOwner(reservasTable.getScene().getWindow());
            dialogo.initModality(Modality.APPLICATION_MODAL);
            dialogo.setScene(new Scene(root));
            dialogo.showAndWait();
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setHeaderText("Não foi possível abrir o formulário.");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }
    
    //mostra só os primeiros 8 caracteres do UUID, para a tabela não ficar enorme
    private String curto(UUID id) {
        return id == null ? "" : id.toString().substring(0, 8);
    }
}