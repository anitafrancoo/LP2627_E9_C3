package e9.c3.controller;

import com.fasterxml.jackson.annotation.ObjectIdGenerators.StringIdGenerator;

import javafx.fxml.FXML;
import javafx.scene.control.TableView;
import java.io.IOException;
import java.util.*;
import java.util.function.Consumer;
import com.fasterxml.jackson.core.type.TypeReference;
import e9.c3.dto.EquipamentoDTO;
import e9.c3.service.ApiService;
import javafx.beans.property.*;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.*;


public class MainController {

    @FXML
    private TableView<?> recursosTable;

    @FXML
    private void initialize() {
        recursosTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    @FXML
    private void onListarRecursos() {
        System.out.println("Botão Listar Recursos clicado.");
    }
    
    
    //Equipamentos
    private static final String TODAS = "Todas as marcas.";
    
    @FXML 
    private TableView<EquipamentoDTO> equipamentosTable;
    @FXML 
    private TableColumn<EquipamentoDTO, Long> idColumn;
    @FXML 
    private TableColumn<EquipamentoDTO, String> nomeColumn, marcaColumn, modeloColumn, estadoColumn;
    @FXML 
    private ComboBox<String> filtroMarca;
    @FXML 
    private Button detalheButton, novoButton, manutencaoButton, eliminarButton;
    
    private final ApiService api = new ApiService();
    private List<EquipamentoDTO> todos = List.of();
    
    @FXML
    private void initialize1() {
        equipamentosTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        idColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().id()));
        nomeColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().nome()));
        marcaColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().marca()));
        modeloColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().modelo()));
        estadoColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().estado()));
        equipamentosTable.setPlaceholder(new Label("Sem equipamentos."));
        
        //Só administradores podem aceder a esta funcionalidade
        for (Button b : List.of(novoButton, manutencaoButton, eliminarButton)) {
            b.setVisible(admin);
            b.setManaged(admin);
        }
        var semSelecao = equipamentosTable.getSelectionModel().selectedItemProperty().isNull();
        detalheButton.disableProperty().bind(semSelecao);
        manutencaoButton.disableProperty().bind(semSelecao);
        eliminarButton.disableProperty().bind(semSelecao);

        onAtualizar();  
    }
    
    // GET /api/equipamentos
    @FXML
    private void onAtualizar() {
        Async.run(() -> Json.MAPPER.readValue(api.get("/api/equipamentos"),
                        new TypeReference<List<EquipamentoDTO>>() {}),
                lista -> {
                    todos = lista;
                    String anterior = filtroMarca.getValue();
                    List<String> marcas = new ArrayList<>(List.of(TODAS));
                    marcas.addAll(marcasExistentes());
                    filtroMarca.getItems().setAll(marcas);
                    filtroMarca.setValue(marcas.contains(anterior) ? anterior : TODAS);
                    onFiltrar();
                },
                e -> Alertas.erro("Não foi possível carregar os equipamentos", e));
    }
    
    // Filtrar equipamentos por marcas
    @FXML
    private void onFiltrar() {
        String marca = filtroMarca.getValue();
        equipamentosTable.getItems().setAll(todos.stream()
                .filter(e -> marca == null || TODAS.equals(marca) || marca.equals(e.marca()))
                .toList());
    }
    
    @FXML
    private void onDetalhe() {
        EquipamentoDTO sel = equipamentosTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        abrir("/detalhe.fxml", "Detalhe do equipamento", (DetalheController c) -> c.setEquipamento(sel));
        onAtualizar(); // o estado pode ter mudado (manutenção concluída)
    }
    
    @FXML
    private void onNovo() {
        EquipamentoController c = abrir("/equipamento-form.fxml", "Novo equipamento",
                (EquipamentoController f) -> f.setMarcas(marcasExistentes()));
        if (c != null && c.isGuardado()) onAtualizar();
    }
    
    
    @FXML
    private void onManutencao() {
        EquipamentoDTO sel = equipamentosTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        if (!"DISPONIVEL".equals(sel.estado())) {
            ApiService.erro("Operação não permitida", "Só é possível colocar em manutenção um equipamento disponível.");
            return;
        }
        ManutencaoController c = abrir("/manutencao-form.fxml", "Colocar em manutenção",
                (ManutencaoController f) -> f.setEquipamento(sel));
        if (c != null && c.isRegistada()) onAtualizar();
    }
    
 // DELETE /api/equipamentos/{id}
    @FXML
    private void onEliminar() {
        EquipamentoDTO sel = equipamentosTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        if (!ApiService.confirmar("Eliminar " + sel.nome() + "?", "Equipamento n.º " + sel.id())) return;
        Async.run(() -> { api.delete("/api/equipamentos/" + sel.id()); return null; },
                r -> onAtualizar(),
                e -> Alertas.erro("Não foi possível eliminar", e));
    }
    
    private List<String> marcasExistentes() {
        return todos.stream().map(EquipamentoDTO::marca).filter(Objects::nonNull)
                .distinct().sorted().toList();
    }


    
    
}