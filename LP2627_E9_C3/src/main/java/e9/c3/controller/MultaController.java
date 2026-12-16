package e9.c3.controller;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;
import com.fasterxml.jackson.databind.ObjectMapper;
import e9.c3.dto.MultaDTO;
import e9.c3.dto.ReturnRequest;
import e9.c3.dto.ReturnSummaryDTO;
import e9.c3.service.ApiService;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

public class MultaController {
    @FXML private VBox form;
    @FXML private ComboBox<ReturnSummaryDTO> returnBox;
    @FXML private TextField proofField;
    @FXML private CheckBox damagedBox;
    @FXML private Label details;
    @FXML private Label fineResult;
    @FXML private Button validateButton;

    private final ApiService api = new ApiService();
    private final ObjectMapper mapper = new ObjectMapper();

    @FXML
    private void onLoadReturns() {
        Task<ReturnSummaryDTO[]> task = new Task<>() {
            protected ReturnSummaryDTO[] call() throws Exception {
                return mapper.readValue(api.listReturns(), ReturnSummaryDTO[].class);
            }
        };
        task.setOnSucceeded(event -> {
            ReturnSummaryDTO[] items = task.getValue();
            Arrays.sort(items, Comparator.comparing(ReturnSummaryDTO::resource));
            returnBox.getItems().setAll(items);
            returnBox.setValue(null);
            onSelect();
            details.setText(items.length == 0 ? "No returns found." : "Choose a return.");
            form.setDisable(false);
        });
        task.setOnFailed(event -> {
            form.setDisable(false);
            fineResult.setText("Could not load returns. Check the API.");
        });
        form.setDisable(true);
        fineResult.setText("Loading...");
        new Thread(task).start();
    }

    @FXML
    private void onSelect() {
        ReturnSummaryDTO item = returnBox.getValue();
        proofField.clear();
        fineResult.setText("");
        damagedBox.setSelected(item != null && item.damaged());
        validateButton.setDisable(item == null || item.validated());
        if (item == null) return;
        String status = item.validated() ? "Validated" : "Pending";
        details.setText(String.format(Locale.UK, "%s | EUR %.2f | %s%nReturn ID: %s",
                item.resource(), item.value(), status, item.id()));
    }

    @FXML
    private void onViewFines() {
        loadFines(null);
    }

    @FXML
    private void onValidateReturn() {
        String proof = proofField.getText().trim();
        if (proof.isEmpty()) {
            fineResult.setText("Enter proof of return.");
            return;
        }
        loadFines(new ReturnRequest(proof, damagedBox.isSelected()));
    }

    // Only the validation button sends a PUT. Both buttons read the saved fines.
    private void loadFines(ReturnRequest request) {
        ReturnSummaryDTO item = returnBox.getValue();
        if (item == null) {
            fineResult.setText("Choose a return first.");
            return;
        }
        Task<MultaDTO[]> task = new Task<>() {
            protected MultaDTO[] call() throws Exception {
                if (request != null) {
                    api.validateReturn(item.id(), mapper.writeValueAsString(request));
                }
                return mapper.readValue(api.getFines(item.id()), MultaDTO[].class);
            }
        };
        task.setOnSucceeded(event -> {
            form.setDisable(false);
            if (request != null) {
                int index = returnBox.getSelectionModel().getSelectedIndex();
                var updated = new ReturnSummaryDTO(item.id(), item.resource(), item.value(),
                        item.daysLate(), item.damaged() || request.damaged(), true);
                returnBox.getItems().set(index, updated);
                returnBox.getSelectionModel().select(index);
                onSelect();
            }
            showFines(task.getValue());
        });
        task.setOnFailed(event -> {
            form.setDisable(false);
            fineResult.setText("Could not confirm the result. Reload returns before retrying.");
        });
        form.setDisable(true);
        fineResult.setText("Loading...");
        new Thread(task).start();
    }

    private void showFines(MultaDTO[] fines) {
        if (fines.length == 0) {
            fineResult.setText("No fines.");
            return;
        }
        String text = "";
        for (MultaDTO fine : fines) {
            String type = fine.type().equals("AVARIA") ? "Damage" : "Late return";
            text += String.format(Locale.UK, "%s: EUR %.2f%n", type, fine.amount());
            if (fine.warning() != null) text += fine.warning() + "\n";
        }
        fineResult.setText(text.trim());
    }
}
