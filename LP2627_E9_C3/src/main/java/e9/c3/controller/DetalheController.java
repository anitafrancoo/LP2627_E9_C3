package e9.c3.controller;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import com.fasterxml.jackson.core.type.TypeReference;
import e9.c3.dto.*;
import e9.c3.service.ApiService;
import javafx.animation.*;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.util.Duration;

public class DetalheController {
	@FXML 
	private Label tituloLabel, infoLabel, estadoLabel, manutencaoLabel, atualizadoLabel;
    @FXML 
    private TableView<ManutencaoDTO> historicoTable;
    @FXML 
    private TableColumn<ManutencaoDTO, String> inicioColumn, fimColumn, motivoColumn,custoColumn, responsavelColumn, situacaoColumn;
    @FXML private Button concluirButton;

    private final ApiService api = new ApiService();
    private long equipamentoId;
    private ManutencaoDTO manutencaoAtiva;
    private Timeline timeline;
    
    private record Dados(EquipamentoDTO equipamento, List<ManutencaoDTO> historico) {}
    
    @FXML
    private void initialize() {
        historicoTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        historicoTable.setPlaceholder(new Label("Sem manutenções registadas."));
        preencher(inicioColumn, m -> String.valueOf(m.dataManutencao()));
        preencher(fimColumn, m -> m.dataConclusao() == null ? "—" : m.dataConclusao().toString());
        preencher(motivoColumn, ManutencaoDTO::descricao);
        preencher(custoColumn, m -> (m.custo() == null ? "0" : m.custo().toPlainString()) + " €");
        preencher(responsavelColumn, m -> m.utilizadorId().toString().substring(0, 8));
        preencher(situacaoColumn, m -> m.concluida() ? "Concluída" : "Em curso");
    }
    
    private void preencher(TableColumn<ManutencaoDTO, String> col, Function<ManutencaoDTO, String> f) {
        col.setCellValueFactory(c -> new ReadOnlyStringWrapper(f.apply(c.getValue())));
    }
    
    public void setEquipamento(EquipamentoDTO eq) {
        this.equipamentoId = eq.id();
        carregar();
        // "Tempo real": atualiza a cada 10 segundos
        timeline = new Timeline(new KeyFrame(Duration.seconds(10), e -> carregar()));
        timeline.setCycleCount(Animation.INDEFINITE);
        timeline.play();
        tituloLabel.getScene().getWindow().setOnHidden(e -> timeline.stop());
    }
    
    // GET detalhe + GET histórico
    private void carregar() {
        Async.run(() -> {
            EquipamentoDTO eq = Json.MAPPER.readValue(api.get("/api/equipamentos/" + equipamentoId), EquipamentoDTO.class);
            List<ManutencaoDTO> hist = Json.MAPPER.readValue(api.get("/api/manutencoes/equipamento/" + equipamentoId),
                    new TypeReference<List<ManutencaoDTO>>() {});
            return new Dados(eq, hist);
        }, this::mostrar,
           // erro silencioso: mantém os últimos dados e não abre um alerta de 10 em 10 s
           e -> atualizadoLabel.setText("Falha ao atualizar: " + Alertas.mensagem(e)));
    }
    
    private void mostrar(Dados d) {
        EquipamentoDTO e = d.equipamento();
        tituloLabel.setText(e.nome() + " — " + e.marca() + " " + e.modelo());
        infoLabel.setText("N.º de série: " + e.numeroSerie()
                + "\nTipo: " + e.tipo()
                + "\nValor: " + e.valor() + " €"
                + "\nCaução: " + e.caucao() + " €"
                + "\nReservas realizadas: " + e.contadorReservas());

        boolean disponivel = "DISPONIVEL".equals(e.estado());
        estadoLabel.setText(disponivel ? "Disponível" : "Indisponível (" + e.estado() + ")");
        estadoLabel.setStyle(disponivel ? "-fx-text-fill: green; -fx-font-weight: bold;"
                                        : "-fx-text-fill: red; -fx-font-weight: bold;");

        manutencaoAtiva = d.historico().stream().filter(m -> !m.concluida()).findFirst().orElse(null);
        if (manutencaoAtiva == null) {
            manutencaoLabel.setText("Sem manutenção em curso.");
        } else {
            ManutencaoDTO m = manutencaoAtiva;
            manutencaoLabel.setText("EM MANUTENÇÃO"
                    + "\nMotivo: " + m.descricao()
                    + "\nInício: " + m.dataManutencao()
                    + "\nConclusão prevista: " + (m.dataPrevistaConclusao() == null ? "—" : m.dataPrevistaConclusao())
                    + "\nObservações: " + (m.observacoes() == null ? "—" : m.observacoes()));
        }
        boolean podeConcluir = Sessao.isAdmin() && manutencaoAtiva != null;
        concluirButton.setVisible(podeConcluir);
        concluirButton.setManaged(podeConcluir);

        historicoTable.getItems().setAll(d.historico());
        atualizadoLabel.setText("Atualizado às " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
    }
    
    @FXML private void onAtualizar() { 
    	carregar(); 
    }
    
 // PUT /api/manutencoes/{id}/concluir
    @FXML
    private void onConcluir() {
        if (manutencaoAtiva == null) return;
        if (!Alertas.confirmar("Concluir manutenção?", "O equipamento voltará a ficar disponível.")) return;
        UUID manutencaoId = manutencaoAtiva.id();
        Async.run(() -> api.put("/api/manutencoes/" + manutencaoId + "/concluir", null),
                r -> carregar(),
                e -> Alertas.erro("Não foi possível concluir a manutenção", e));
    }

    @FXML private void onFechar() { 
    	((Stage) tituloLabel.getScene().getWindow()).close(); 
    }
}



}
