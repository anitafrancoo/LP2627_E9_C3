package e9.c3.controller;

import java.net.ConnectException;
import java.net.http.HttpTimeoutException;
import java.util.Arrays;
import java.util.List;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import e9.c3.dto.EquipamentoCreateRequest;
import e9.c3.dto.EquipamentoDTO;
import e9.c3.dto.TipoEquipamento;
import e9.c3.service.ApiService;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Window;

public class EquipamentoController {
	
	@FXML 
	private TableView<EquipamentoDTO> equipamentosTable;
	
    @FXML 
    private TableColumn<EquipamentoDTO, Long> idColumn;
    
    @FXML 
    private TableColumn<EquipamentoDTO, String> nomeColumn, marcaColumn, modeloColumn, estadoColumn;

    @FXML 
    private TextField nomeField, marcaField, modeloField, serieField, valorField, caucaoField;
    
    @FXML 
    private ComboBox<String> tipoCombo;
    
    @FXML private Button criarButton, eliminarButton;

    private final ApiService api = new ApiService();
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    @FXML
    private void initialize() {
        equipamentosTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        idColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().id()));
        nomeColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().nome()));
        marcaColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().marca()));
        modeloColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().modelo()));
        estadoColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().estado()));
        equipamentosTable.setPlaceholder(new Label("Sem equipamentos."));
        
        tipoCombo.getItems().setAll(
                Arrays.stream(TipoEquipamento.values()).map(Enum::name).toList());

        // só se pode eliminar com um equipamento selecionado
        eliminarButton.disableProperty().bind(
                equipamentosTable.getSelectionModel().selectedItemProperty().isNull());

        onAtualizar();
    }
    
    
    // GET /api/equipamentos
    @FXML
    private void onAtualizar() {
        Task<List<EquipamentoDTO>> task = new Task<>() {
            @Override
            protected List<EquipamentoDTO> call() throws Exception {
                return objectMapper.readValue(api.listarEquipamentos(),
                        new TypeReference<List<EquipamentoDTO>>() {});
            }
        };

        task.setOnSucceeded(event -> equipamentosTable.getItems().setAll(task.getValue()));

        task.setOnFailed(event -> mostrarErro("Não foi possível carregar os equipamentos",
                textoErro(task.getException())));

        Thread worker = new Thread(task, "load-equipamentos");
        worker.setDaemon(true);
        worker.start();
    }
    
    // POST /api/equipamentos
    @FXML
    private void onCriar() {
        String nome = nomeField.getText().strip();
        String marca = marcaField.getText().strip();
        String modelo = modeloField.getText().strip();
        String serie = serieField.getText().strip();
        String tipo = tipoCombo.getValue();

        if (nome.isEmpty() || marca.isEmpty() || modelo.isEmpty() || serie.isEmpty() || tipo == null) {
            mostrarErro("Dados inválidos", "Preenche nome, marca, modelo, n.º de série e tipo.");
            return;
        }
        Double valor = lerPositivo(valorField, "O valor");
        if (valor == null) return;
        Double caucao = lerPositivo(caucaoField, "A caução");
        if (caucao == null) return;

        EquipamentoCreateRequest pedido =
                new EquipamentoCreateRequest(nome, valor, "DISPONIVEL", modelo, marca, serie, caucao, tipo);

        Task<ApiService.Resposta> task = new Task<>() {
            @Override
            protected ApiService.Resposta call() throws Exception {
                String json = objectMapper.writeValueAsString(pedido);
                return api.criarEquipamento(json);
            }
        };

        task.setOnSucceeded(event -> {
            criarButton.setDisable(false);
            ApiService.Resposta resposta = task.getValue();
            if (!resposta.sucesso()) {
                mostrarErro("Não foi possível criar o equipamento", ApiService.mensagemDeErro(resposta));
                return;
            }
            limparFormulario();
            onAtualizar();
        });

        task.setOnFailed(event -> {
            criarButton.setDisable(false);
            mostrarErro("Sem ligação à API", ApiService.mensagemSemLigacao(task.getException()));
        });

        criarButton.setDisable(true);
        Thread worker = new Thread(task, "create-equipamento");
        worker.setDaemon(true);
        worker.start();
    }
    
    // DELETE /api/equipamentos/{id}
    @FXML
    private void onEliminar() {
        EquipamentoDTO sel = equipamentosTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;

        Alert confirmacao = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacao.initOwner(janela());
        confirmacao.setHeaderText("Eliminar " + sel.nome() + "?");
        confirmacao.setContentText("Equipamento n.º " + sel.id());
        if (confirmacao.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        Task<ApiService.Resposta> task = new Task<>() {
            @Override
            protected ApiService.Resposta call() throws Exception {
                return api.eliminarEquipamento(sel.id());
            }
        };

        task.setOnSucceeded(event -> {
            ApiService.Resposta r = task.getValue();
            if (!r.sucesso()) {
                String extra = (r.status() == 500 || r.status() == 400)
                        ? "\n(Um equipamento com manutenções associadas não pode ser eliminado.)"
                        : "";
                mostrarErro("Não foi possível eliminar o equipamento",
                        ApiService.mensagemDeErro(r) + extra);
                return;
            }
            onAtualizar();
        });

        task.setOnFailed(event -> mostrarErro("Sem ligação à API",
                ApiService.mensagemSemLigacao(task.getException())));

        Thread worker = new Thread(task, "delete-equipamento");
        worker.setDaemon(true);
        worker.start();
    }
    
    private Double lerPositivo(TextField campo, String nome) {
        try {
            double v = Double.parseDouble(campo.getText().strip().replace(',', '.'));
            if (v > 0) return v;
        } catch (NumberFormatException ignorado) {
        }
        mostrarErro("Dados inválidos", nome + " tem de ser um número maior que zero.");
        return null;
    }

    private void limparFormulario() {
        nomeField.clear();
        marcaField.clear();
        modeloField.clear();
        serieField.clear();
        valorField.clear();
        caucaoField.clear();
        tipoCombo.setValue(null);
    }

    private String textoErro(Throwable e) {
        if (e instanceof ConnectException || e instanceof HttpTimeoutException) {
            return ApiService.mensagemSemLigacao(e);
        }
        return e.getMessage() == null ? "Erro inesperado." : e.getMessage();
    }

    private void mostrarErro(String cabecalho, String mensagem) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(janela());
        alert.setHeaderText(cabecalho);
        alert.setContentText(mensagem);
        alert.showAndWait();
    }

    private Window janela() {
        return equipamentosTable.getScene().getWindow();
    }

    
    
    

}
