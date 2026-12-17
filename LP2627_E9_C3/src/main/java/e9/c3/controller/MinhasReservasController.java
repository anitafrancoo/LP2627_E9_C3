package e9.c3.controller;

import com.fasterxml.jackson.databind.ObjectMapper;

import e9.c3.dto.ReservaDTO;
import e9.c3.service.ApiService;
import e9.c3.util.Sessao;
import javafx.fxml.FXML;
import javafx.scene.control.ListView;

public class MinhasReservasController {
    @FXML private ListView<String> lista;

    @FXML
    private void initialize() {
        try {
            String json = new ApiService().listarReservas();
            String meuId = String.valueOf(Sessao.getUtilizador().id());

            for (ReservaDTO r : new ObjectMapper().readValue(json, ReservaDTO[].class)) {
                if (String.valueOf(r.clienteId()).equals(meuId)) {
                    lista.getItems().add("Recurso " + r.recursoId() + " | " + r.dataInicio() + " a " + r.dataFim());
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            lista.getItems().add("Erro ao carregar as reservas.");
        }
    }
}