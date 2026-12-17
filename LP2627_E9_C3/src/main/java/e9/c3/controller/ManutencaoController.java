package e9.c3.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import e9.c3.dto.*;
import e9.c3.service.ApiService;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

public class ManutencaoController {
	@FXML 
	private Label equipamentoLabel;
    @FXML 
    private TextArea motivoArea, observacoesArea;
    @FXML 
    private DatePicker inicioPicker, previstaPicker;
    @FXML 
    private TextField custoField;
    @FXML 
    private Button registarButton;

    private final ApiService api = new ApiService();
    private EquipamentoDTO equipamento;
    private boolean registada;
    
    @FXML private void initialize() { 
    	inicioPicker.setValue(LocalDate.now()); 
    }
    
    public void setEquipamento(EquipamentoDTO eq) {
        this.equipamento = eq;
        equipamentoLabel.setText(eq.nome() + " (" + eq.marca() + " " + eq.modelo() + ")");
    }
    public boolean isRegistada() { 
    	return registada; 
    }
    
    @FXML
    private void onRegistar() {
    	String motivo = motivoArea.getText().strip();
        LocalDate inicio = inicioPicker.getValue();
        LocalDate prevista = previstaPicker.getValue();
        
     // o motivo e data de início são obrigatórios; a data prevista e observações são opcionais
        if (motivo.isEmpty()) { Alertas.erro("Dados inválidos", "O motivo é obrigatório."); return; }
        if (inicio == null) { Alertas.erro("Dados inválidos", "A data de início é obrigatória."); return; }
        if (prevista != null && prevista.isBefore(inicio)) {
            Alertas.erro("Dados inválidos", "A data prevista não pode ser anterior à data de início.");
            return;
        }
        
        BigDecimal custo = BigDecimal.ZERO;
        String txt = custoField.getText().strip().replace(',', '.');
        if (!txt.isEmpty()) {
            try {
                custo = new BigDecimal(txt);
                if (custo.signum() < 0) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                Alertas.erro("Dados inválidos", "O custo tem de ser um número positivo.");
                return;
            }
        }
        
        var pedido = new ManutencaoRequest(inicio, prevista, motivo, custo, observacoesArea.getText().strip());
        String path = "/api/manutencoes/equipamento/" + equipamento.id() + "/utilizador/" + Sessao.id();

        registarButton.setDisable(true);
        Async.run(() -> api.post(path, Json.MAPPER.writeValueAsString(pedido)),
                r -> { registada = true; fechar(); },
                e -> { registarButton.setDisable(false); Alertas.erro("Não foi possível registar a manutenção", e); });
    	
    }
    
    @FXML 
    private void onCancelar() { 
    	fechar(); 
    }
    private void fechar() { 
    	((Stage) equipamentoLabel.getScene().getWindow()).close(); 
    }
        

}
