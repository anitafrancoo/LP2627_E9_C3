package e9.c3.controller;

import com.fasterxml.jackson.annotation.ObjectIdGenerators.StringIdGenerator;

import javafx.fxml.FXML;
import javafx.scene.control.TableView;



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
    
    
}