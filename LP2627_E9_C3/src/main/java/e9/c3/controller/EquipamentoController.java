package e9.c3.controller;

import java.util.List;
import e9.c3.dto.EquipamentoCreateRequest;
import e9.c3.service.ApiService;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

public class EquipamentoController {
	@FXML 
	private TextField nomeField, modeloField, serieField, valorField, caucaoField;
    @FXML 
    private ComboBox<String> marcaCombo, tipoCombo;
    @FXML 
    private Button guardarButton;
    
    private final ApiService api = new ApiService();
    private boolean guardado;
    
    @FXML
    private void initialize() {
        tipoCombo.getItems().setAll("INFORMATICA_TECNOLOGIA", "MULTIMEDIA_AUDIOVISUAL", "MOBILIARIO", "OUTROS");
    }
    
    public void setMarcas(List<String> marcas) { 
    	marcaCombo.getItems().setAll(marcas); 
    }
    public boolean isGuardado() { 
    	return guardado; 
    }
    
    @FXML
    private void onGuardar() {
        String nome = nomeField.getText().strip();
        String marca = marcaCombo.getEditor().getText().strip(); // ComboBox editável: aceita marca nova
        String modelo = modeloField.getText().strip();
        String serie = serieField.getText().strip();
        String tipo = tipoCombo.getValue();
        
        if (nome.isEmpty() || marca.isEmpty() || modelo.isEmpty() || serie.isEmpty() || tipo == null) {
            ApiService.erro("Dados inválidos", "Preencha nome, marca, modelo, n.º de série e tipo.");
            return;
        }
        Double valor = lerPositivo(valorField, "O valor");
        if (valor == null) return;
        Double caucao = lerPositivo(caucaoField, "A caução");
        if (caucao == null) return;
        
        
        var pedido = new EquipamentoCreateRequest(nome, valor, "DISPONIVEL", modelo, marca, serie, caucao, tipo);
        guardarButton.setDisable(true);
        Async.run(() -> api.post("/api/equipamentos", Json.MAPPER.writeValueAsString(pedido)),
                r -> { guardado = true; fechar(); },
                e -> { guardarButton.setDisable(false); ApiService.erro("Não foi possível guardar", e); });
    }
    
    @FXML private void onCancelar() { fechar(); }

    private Double lerPositivo(TextField campo, String nome) {
        try {
            double v = Double.parseDouble(campo.getText().strip().replace(',', '.'));
            if (v > 0) return v;
        } catch (NumberFormatException ignorado) { }
        ApiService.erro("Dados inválidos", nome + " tem de ser um número maior que zero.");
        return null;
    }

    private void fechar() { 
    	((Stage) nomeField.getScene().getWindow()).close(); 
    }


}
