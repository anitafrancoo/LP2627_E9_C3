package e9.c3.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import e9.c3.dto.EstadoRecurso;
import e9.c3.dto.RecursoDTO;
import e9.c3.service.ApiService;
import java.util.List;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Window;

public class ClienteRecursoController {

    @FXML
    private TextField pesquisaField;

    @FXML
    private Button pesquisarButton;

    @FXML
    private Button disponiveisButton;

    @FXML
    private TableView<RecursoDTO> recursosTable;

    @FXML
    private TableColumn<RecursoDTO, Long> colId;

    @FXML
    private TableColumn<RecursoDTO, String> colNome;

    @FXML
    private TableColumn<RecursoDTO, Double> colValor;

    @FXML
    private TableColumn<RecursoDTO, EstadoRecurso> colEstado;

    private final ApiService apiService = new ApiService();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @FXML
    private void initialize() {
        recursosTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        colId.setCellValueFactory(
                cell -> new ReadOnlyObjectWrapper<>(cell.getValue().id()));
        colNome.setCellValueFactory(
                cell -> new ReadOnlyStringWrapper(cell.getValue().nome()));
        colValor.setCellValueFactory(
                cell -> new ReadOnlyObjectWrapper<>(cell.getValue().valor()));
        colEstado.setCellValueFactory(
                cell -> new ReadOnlyObjectWrapper<>(cell.getValue().estado()));

        recursosTable.setPlaceholder(
                new Label("Pesquisa ou clica em Disponíveis para carregar recursos."));
    }

    @FXML
    private void onPesquisar() {
        String termo = pesquisaField.getText() == null ? "" : pesquisaField.getText().trim();
        setBotoesDesativados(true);

        Task<List<RecursoDTO>> task = new Task<>() {
            @Override
            protected List<RecursoDTO> call() throws Exception {
                String json = apiService.pesquisarRecursos(termo);
                return objectMapper.readValue(json, new TypeReference<List<RecursoDTO>>() {});
            }
        };

        task.setOnSucceeded(event -> {
            List<RecursoDTO> resultados = task.getValue();
            recursosTable.getItems().setAll(resultados);
            if (resultados.isEmpty()) {
                recursosTable.setPlaceholder(new Label("Nenhum recurso encontrado."));
            }
            setBotoesDesativados(false);
        });

        task.setOnFailed(event -> {
            setBotoesDesativados(false);
            mostrarErro("Não foi possível pesquisar recursos", task.getException().getMessage());
        });

        Thread worker = new Thread(task, "pesquisar-recursos");
        worker.setDaemon(true);
        worker.start();
    }

    @FXML
    private void onListarDisponiveis() {
        setBotoesDesativados(true);

        Task<List<RecursoDTO>> task = new Task<>() {
            @Override
            protected List<RecursoDTO> call() throws Exception {
                String json = apiService.listarRecursosDisponiveis();
                return objectMapper.readValue(json, new TypeReference<List<RecursoDTO>>() {});
            }
        };

        task.setOnSucceeded(event -> {
            List<RecursoDTO> disponiveis = task.getValue();
            recursosTable.getItems().setAll(disponiveis);
            if (disponiveis.isEmpty()) {
                recursosTable.setPlaceholder(new Label("Nenhum recurso disponível."));
            }
            setBotoesDesativados(false);
        });

        task.setOnFailed(event -> {
            setBotoesDesativados(false);
            mostrarErro("Não foi possível listar recursos disponíveis", task.getException().getMessage());
        });

        Thread worker = new Thread(task, "listar-disponiveis");
        worker.setDaemon(true);
        worker.start();
    }

    private void setBotoesDesativados(boolean desativados) {
        pesquisarButton.setDisable(desativados);
        disponiveisButton.setDisable(desativados);
    }

    private void mostrarErro(String header, String mensagem) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        Window owner = recursosTable.getScene() != null ? recursosTable.getScene().getWindow() : null;
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.setHeaderText(header);
        alert.setContentText(mensagem);
        alert.showAndWait();
    }
}
