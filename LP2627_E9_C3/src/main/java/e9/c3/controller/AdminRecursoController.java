package e9.c3.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import e9.c3.dto.EstadoRecurso;
import e9.c3.dto.RecursoDTO;
import e9.c3.dto.TipoEspaco;
import e9.c3.service.ApiService;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

public class AdminRecursoController {

    @FXML
    private TextField pesquisaField;

    @FXML
    private Button pesquisarButton;

    @FXML
    private Button disponiveisButton;

    @FXML
    private Button criarEspacoButton;

    @FXML
    private Button editarRecursoButton;

    @FXML
    private Button alterarEstadoButton;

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

    @FXML
    private TableColumn<RecursoDTO, String> colLocalizacao;

    @FXML
    private TableColumn<RecursoDTO, TipoEspaco> colTipo;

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
        colLocalizacao.setCellValueFactory(
                cell -> new ReadOnlyStringWrapper(cell.getValue().localizacao()));
        colTipo.setCellValueFactory(
                cell -> new ReadOnlyObjectWrapper<>(cell.getValue().tipo()));

        recursosTable.setPlaceholder(
                new Label("Pesquisa ou clica em Disponíveis para gerir recursos."));

        var noSelection = recursosTable.getSelectionModel().selectedItemProperty().isNull();
        editarRecursoButton.disableProperty().bind(noSelection);
        alterarEstadoButton.disableProperty().bind(noSelection);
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

        Thread worker = new Thread(task, "admin-pesquisar-recursos");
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

        Thread worker = new Thread(task, "admin-listar-disponiveis");
        worker.setDaemon(true);
        worker.start();
    }

    @FXML
    private void onCriarEspaco() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    AdminRecursoController.class.getResource("/espaco-form.fxml")
            );
            Stage formStage = new Stage();
            formStage.setScene(new Scene(loader.load()));
            formStage.setTitle("Criar Espaço");
            if (janela() != null) {
                formStage.initOwner(janela());
            }
            formStage.initModality(Modality.WINDOW_MODAL);

            EspacoFormController formController = loader.getController();
            formStage.showAndWait();

            if (formController.isEspacoCriado()) {
                onListarDisponiveis();
            }
        } catch (IOException e) {
            mostrarErro("Não foi possível abrir o formulário de espaço", e.getMessage());
        }
    }

    @FXML
    private void onEditarRecurso() {
        RecursoDTO selecionado = recursosTable.getSelectionModel().getSelectedItem();
        if (selecionado == null) {
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(
                    AdminRecursoController.class.getResource("/recurso-form.fxml")
            );
            Stage formStage = new Stage();
            formStage.setScene(new Scene(loader.load()));
            formStage.setTitle("Editar Recurso");
            if (janela() != null) {
                formStage.initOwner(janela());
            }
            formStage.initModality(Modality.WINDOW_MODAL);

            RecursoFormController formController = loader.getController();
            formController.loadRecurso(selecionado);
            formStage.showAndWait();

            if (formController.isRecursoGuardado()) {
                onPesquisar();
            }
        } catch (IOException e) {
            mostrarErro("Não foi possível abrir o formulário de recurso", e.getMessage());
        }
    }

    @FXML
    private void onAlterarEstado() {
        RecursoDTO selecionado = recursosTable.getSelectionModel().getSelectedItem();
        if (selecionado == null || selecionado.id() == null) {
            return;
        }

        List<EstadoRecurso> estados = Arrays.asList(EstadoRecurso.values());
        if (estados.isEmpty()) {
            return;
        }

        EstadoRecurso inicial = selecionado.estado() != null ? selecionado.estado() : estados.get(0);
        ChoiceDialog<EstadoRecurso> dialog = new ChoiceDialog<>(inicial, estados);
        dialog.setTitle("Alterar Estado");
        dialog.setHeaderText("Recurso: " + selecionado.nome() + " (ID " + selecionado.id() + ")");
        dialog.setContentText("Novo estado:");
        if (janela() != null) {
            dialog.initOwner(janela());
        }

        Optional<EstadoRecurso> escolha = dialog.showAndWait();
        if (escolha.isEmpty()) {
            return;
        }

        long id = selecionado.id();
        EstadoRecurso novoEstado = escolha.get();
        setBotoesDesativados(true);

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                String json = objectMapper.writeValueAsString(Map.of("estado", novoEstado));
                apiService.alterarEstadoRecurso(id, json);
                return null;
            }
        };

        task.setOnSucceeded(event -> {
            setBotoesDesativados(false);
            onPesquisar();
        });

        task.setOnFailed(event -> {
            setBotoesDesativados(false);
            mostrarErro("Não foi possível alterar o estado", task.getException().getMessage());
        });

        Thread worker = new Thread(task, "alterar-estado-recurso");
        worker.setDaemon(true);
        worker.start();
    }

    private void setBotoesDesativados(boolean desativados) {
        pesquisarButton.setDisable(desativados);
        disponiveisButton.setDisable(desativados);
        criarEspacoButton.setDisable(desativados);
    }

    private void mostrarErro(String header, String mensagem) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        if (janela() != null) {
            alert.initOwner(janela());
        }
        alert.setHeaderText(header);
        alert.setContentText(mensagem);
        alert.showAndWait();
    }

    private Window janela() {
        return recursosTable.getScene() != null ? recursosTable.getScene().getWindow() : null;
    }
}
