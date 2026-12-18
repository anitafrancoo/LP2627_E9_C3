package e9.c3.controller;

import java.math.BigDecimal;
import java.net.ConnectException;
import java.net.http.HttpTimeoutException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import e9.c3.dto.EquipamentoDTO;
import e9.c3.dto.ManutencaoDTO;
import e9.c3.dto.ManutencaoRequest;
import e9.c3.service.ApiService;
import e9.c3.util.Sessao;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Window;

public class ManutencaoController {
	
	// formulário
    @FXML 
    private ComboBox<EquipamentoDTO> equipamentoCombo;
    
    @FXML 
    private TextArea motivoArea, observacoesArea;
    
    @FXML 
    private DatePicker inicioPicker, previstaPicker;
    
    @FXML 
    private TextField custoField;
    
    @FXML 
    private Button registarButton;

    // lista
    @FXML 
    private TableView<ManutencaoDTO> manutencoesTable;
    
    @FXML 
    private TableColumn<ManutencaoDTO, String> equipamentoColumn, inicioColumn, previstaColumn,
            fimColumn, motivoColumn, custoColumn, situacaoColumn;
    
    @FXML 
    private Button concluirButton, eliminarButton;

    private final ApiService api = new ApiService();
    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    private Map<Long, String> nomes = new HashMap<>();

    //dos dois GET feitos em conjunto
    private record Dados(List<ManutencaoDTO> manutencoes, List<EquipamentoDTO> equipamentos) {}
    
    
    @FXML
    private void initialize() {
        manutencoesTable.setPlaceholder(new Label("Sem manutenções registadas."));

        equipamentoColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                nomes.getOrDefault(c.getValue().equipamentoId(), "Equipamento #" + c.getValue().equipamentoId())));
        
        inicioColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                String.valueOf(c.getValue().dataManutencao())));
        
        previstaColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().dataPrevistaConclusao() == null ? "—" : c.getValue().dataPrevistaConclusao().toString()));
        
        fimColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().dataConclusao() == null ? "—" : c.getValue().dataConclusao().toString()));
        
        motivoColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().descricao()));
        
        custoColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                (c.getValue().custo() == null ? "0" : c.getValue().custo().toPlainString()) + " €"));
        
        situacaoColumn.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().concluida() ? "Concluída" : "Em curso"));

        inicioPicker.setValue(LocalDate.now());

        //concluir só em manutenções em curso; eliminar só em concluídas (regra da API)
        manutencoesTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, antes, sel) -> atualizarBotoes(sel));
        atualizarBotoes(null);

        onAtualizar();
    }
    
    private void atualizarBotoes(ManutencaoDTO sel) {
        concluirButton.setDisable(sel == null || sel.concluida());
        eliminarButton.setDisable(sel == null || !sel.concluida());
    }
    
    // GET /api/manutencoes  +  GET /api/equipamentos
    /**
     * Método que serve para atualizar as tabelas, tanto a das manutenções
     * como a dos equipamentos 
     * Mostra as novas manutenções criadas e altera/atualiza o estado do equipamento
     */
    @FXML
    private void onAtualizar() {
        Task<Dados> task = new Task<>() {
            @Override
            protected Dados call() throws Exception {
                List<ManutencaoDTO> manutencoes = objectMapper.readValue(
                        api.listarManutencoes(), new TypeReference<List<ManutencaoDTO>>() {});
                List<EquipamentoDTO> equipamentos = objectMapper.readValue(
                        api.listarEquipamentos(), new TypeReference<List<EquipamentoDTO>>() {});
                return new Dados(manutencoes, equipamentos);
            }
        };

        task.setOnSucceeded(event -> {
            Dados d = task.getValue();

            nomes = new HashMap<>();
            for (EquipamentoDTO eq : d.equipamentos()) {
                nomes.put(eq.id(), eq.nome());
            }

            equipamentoCombo.getItems().setAll(d.equipamentos().stream()
                    .filter(eq -> "DISPONIVEL".equals(eq.estado()))
                    .toList());

            manutencoesTable.getItems().setAll(d.manutencoes());
        });

        task.setOnFailed(event -> mostrarErro("Não foi possível carregar os dados",
                textoErro(task.getException())));

        Thread worker = new Thread(task, "load-manutencoes");
        worker.setDaemon(true);
        worker.start();
    }
    
    // POST /api/manutencoes/equipamento/{id}/utilizador/{adminId}
    /**
     * Método que permite ao administrador registar uma manutenção 
     * Após o administrador selecionar essa opção o FXMLLoader chama este método
     * Faz a validação dos campos, e caso exista um erro, devolve logo o erro 
     * e nem chega a comunicar com a API
     */
    @FXML
    private void onRegistar() {
        EquipamentoDTO equipamento = equipamentoCombo.getValue();
        String motivo = motivoArea.getText().strip();
        LocalDate inicio = inicioPicker.getValue();
        LocalDate prevista = previstaPicker.getValue();

        // obrigatórios: equipamento, motivo e data de início; opcionais: data prevista e observações
        if (equipamento == null) {
            mostrarErro("Dados inválidos", "Escolhe um equipamento.");
            return;
        }
        if (motivo.isEmpty()) {
            mostrarErro("Dados inválidos", "O motivo é obrigatório.");
            return;
        }
        if (inicio == null) {
            mostrarErro("Dados inválidos", "A data de início é obrigatória.");
            return;
        }
        if (prevista != null && prevista.isBefore(inicio)) {
            mostrarErro("Dados inválidos", "A data prevista não pode ser anterior à data de início.");
            return;
        }

        BigDecimal custo = BigDecimal.ZERO;
        String textoCusto = custoField.getText().strip().replace(',', '.');
        if (!textoCusto.isEmpty()) {
            try {
                custo = new BigDecimal(textoCusto);
                if (custo.signum() < 0) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                mostrarErro("Dados inválidos", "O custo tem de ser um número positivo.");
                return;
            }
        }
        
        //É aqui que são colocados os dados do formulário. O método cria-o, depois da validação dos dados
        ManutencaoRequest pedido = new ManutencaoRequest(
                inicio,
                prevista,
                motivo,
                custo,
                observacoesArea.getText().strip());

        long equipamentoId = equipamento.id();
        java.util.UUID adminId = Sessao.getUtilizador().id();
        
        //Serve para o pedido correr noutro thread e a janela main não ficar congelada
        Task<ApiService.Resposta> task = new Task<>() {
            @Override
            protected ApiService.Resposta call() throws Exception {
                String json = objectMapper.writeValueAsString(pedido);	//o objectMapper converte o pedido em JSON
                return api.registarManutencao(equipamentoId, adminId, json);	
                //o objeto "api" do tipo Api.Service, monta o caminho 
                //constroí um HttpRequest POST 
                //recebe no ManutencaoController, que passa ao service para a validação dos dados
                //passa pelo repository para aceder à base de dados, e guardá-los
                //responde à api com 201 caso tenha sido bem sucedido 
            }
        };

        task.setOnSucceeded(event -> {
            registarButton.setDisable(false);
            ApiService.Resposta resposta = task.getValue();
            if (!resposta.sucesso()) {
                mostrarErro("Não foi possível registar a manutenção", ApiService.mensagemDeErro(resposta));
                return;
            }
            limparFormulario();
            onAtualizar();
            //se for bem sucedido, limpa os campos e atualiza a lista de manutenções e os equipamentos disponíveis 
        });

        task.setOnFailed(event -> {
            registarButton.setDisable(false);
            mostrarErro("Sem ligação à API", ApiService.mensagemSemLigacao(task.getException()));
        });

        registarButton.setDisable(true);
        Thread worker = new Thread(task, "create-manutencao");
        worker.setDaemon(true);
        worker.start();
    }
    
    // PUT /api/manutencoes/{id}/concluir
    /**
     * Método que permite marcar como concluída uma manutenção
     * confirmar() - apresenta uma mensagem para pedir a confirmação do administrador 
     */
    @FXML
    private void onConcluir() {
        ManutencaoDTO sel = manutencoesTable.getSelectionModel().getSelectedItem();
        if (sel == null || sel.concluida()) return;

        if (!confirmar("Concluir manutenção?", "O equipamento voltará a ficar disponível.")) return;

        Task<ApiService.Resposta> task = new Task<>() {
            @Override
            protected ApiService.Resposta call() throws Exception {
                return api.concluirManutencao(sel.id());
            }
        };

        task.setOnSucceeded(event -> {
            ApiService.Resposta r = task.getValue();
            if (!r.sucesso()) {
                mostrarErro("Não foi possível concluir a manutenção", ApiService.mensagemDeErro(r));
                return;
            }
            onAtualizar();
        });

        task.setOnFailed(event -> mostrarErro("Sem ligação à API",
                ApiService.mensagemSemLigacao(task.getException())));

        Thread worker = new Thread(task, "concluir-manutencao");
        worker.setDaemon(true);
        worker.start();
    }
    
    // DELETE /api/manutencoes/{id}
    /**
     * Método para eliminar uma manutenção
     * Só aquelas que já estão concluídas 
     */
    @FXML
    private void onEliminar() {
        ManutencaoDTO sel = manutencoesTable.getSelectionModel().getSelectedItem();
        if (sel == null) return;

        if (!sel.concluida()) {
            mostrarErro("Operação não permitida", "Só é possível eliminar manutenções concluídas.");
            return;
        }
        if (!confirmar("Eliminar manutenção?", "Esta operação não pode ser anulada.")) return;

        Task<ApiService.Resposta> task = new Task<>() {
            @Override
            protected ApiService.Resposta call() throws Exception {
                return api.eliminarManutencao(sel.id());
            }
        };

        task.setOnSucceeded(event -> {
            ApiService.Resposta r = task.getValue();
            if (!r.sucesso()) {
                mostrarErro("Não foi possível eliminar a manutenção", ApiService.mensagemDeErro(r));
                return;
            }
            onAtualizar();
        });

        task.setOnFailed(event -> mostrarErro("Sem ligação à API",
                ApiService.mensagemSemLigacao(task.getException())));
        
        Thread worker = new Thread(task, "delete-manutencao");
        worker.setDaemon(true);
        worker.start();
    }
    
    //Método auxiliar, apenas para repôr/limpar os campos (exemplo, a data passa a ser a atual)
    private void limparFormulario() {
        equipamentoCombo.setValue(null);
        motivoArea.clear();
        inicioPicker.setValue(LocalDate.now());
        previstaPicker.setValue(null);
        custoField.clear();
        observacoesArea.clear();
    }

    
    private boolean confirmar(String cabecalho, String mensagem) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.initOwner(janela());
        alert.setHeaderText(cabecalho);
        alert.setContentText(mensagem);
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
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
        return manutencoesTable.getScene().getWindow();
    }


}
