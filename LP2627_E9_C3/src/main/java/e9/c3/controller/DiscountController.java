package e9.c3.controller;

import java.util.List;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import e9.c3.dto.DiscountRequest;
import e9.c3.dto.DiscountDTO;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.VBox;
import e9.c3.service.ApiService;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

public class DiscountController {
    @FXML private TextField percentageField;
    @FXML private ComboBox<String> resourceTypeBox;
    @FXML private VBox form;
    @FXML private ComboBox<DiscountDTO> discountBox;
    @FXML private Button deleteButton;
    @FXML private Label listStatus;
    @FXML private Label resultLabel;

    private final ApiService api = new ApiService();
    private final ObjectMapper mapper = new ObjectMapper();

    // The API expects the original resource codes.
    private final List<String> codes = List.of("GABINETE", "SALA_AULA", "LABORATORIO",
            "AUDITORIO", "INFORMATICA_TECNOLOGIA", "MULTIMEDIA_AUDIOVISUAL", "MOBILIARIO", "OUTROS");

    @FXML
    private void initialize() {
        deleteButton.disableProperty().bind(discountBox.valueProperty().isNull());
        resourceTypeBox.getItems().addAll("Office", "Classroom", "Laboratory", "Auditorium",
                "IT equipment", "Multimedia", "Furniture", "Other");
    }

    private String readForm() {
        double percentage;
        try {
            percentage = Double.parseDouble(percentageField.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            resultLabel.setText("Enter a number for the percentage.");
            return null;
        }
        if (!Double.isFinite(percentage) || percentage < 0 || percentage > 100) {
            resultLabel.setText("Percentage must be between 0 and 100.");
            return null;
        }
        int index = resourceTypeBox.getSelectionModel().getSelectedIndex();
        if (index < 0) {
            resultLabel.setText("Select a resource type.");
            return null;
        }
        DiscountRequest discount = new DiscountRequest(percentage, codes.get(index));
        try {
            return mapper.writeValueAsString(discount);
        } catch (JsonProcessingException e) {
            resultLabel.setText("Could not prepare the request.");
            return null;
        }
    }

    @FXML
    private void onPreview() {
        String json = readForm();
        if (json != null) {
            resultLabel.setText("Preview only (not saved)\n" + json);
        }
    }

    @FXML
    private void onAddDiscount() {
        String json = readForm();
        if (json == null) return;

        form.setDisable(true);
        resultLabel.setText("Saving...");
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                api.createDiscount(json);
                return null;
            }
        };
        task.setOnSucceeded(event -> {
            form.setDisable(false);
            resultLabel.setText("Discount created.");
            onRefresh();
        });
        task.setOnFailed(event -> {
            form.setDisable(false);
            resultLabel.setText("Could not confirm creation. Check the API before retrying.");
        });
        new Thread(task).start();
    }

    @FXML
    private void onRefresh() {
        form.setDisable(true);
        listStatus.setText("Loading...");
        Task<DiscountDTO[]> task = new Task<>() {
            protected DiscountDTO[] call() throws Exception {
                return mapper.readValue(api.listDiscounts(), DiscountDTO[].class);
            }
        };
        task.setOnSucceeded(event -> {
            discountBox.setValue(null);
            discountBox.getItems().setAll(task.getValue());
            listStatus.setText(task.getValue().length == 0 ? "No discounts." : "Choose a discount.");
            form.setDisable(false);
        });
        task.setOnFailed(event -> {
            discountBox.setValue(null);
            discountBox.getItems().clear();
            listStatus.setText("Could not load discounts. Check the API.");
            form.setDisable(false);
        });
        new Thread(task).start();
    }

    @FXML
    private void onDeleteDiscount() {
        DiscountDTO selected = discountBox.getValue();
        if (selected == null) return;

        ButtonType delete = new ButtonType("Delete", ButtonBar.ButtonData.OTHER);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "ID: " + selected.id() + "\nThis action cannot be undone.", ButtonType.CANCEL, delete);
        alert.setTitle("Delete discount");
        alert.setHeaderText("Delete " + selected + "?");
        if (alert.showAndWait().orElse(ButtonType.CANCEL) != delete) {
            listStatus.setText("Deletion cancelled.");
            return;
        }

        form.setDisable(true);
        listStatus.setText("Deleting...");
        Task<Void> task = new Task<>() {
            protected Void call() throws Exception {
                api.deleteDiscount(selected.id());
                return null;
            }
        };
        task.setOnSucceeded(event -> {
            resultLabel.setText("Discount deleted.");
            onRefresh();
        });
        task.setOnFailed(event -> {
            form.setDisable(false);
            listStatus.setText("Could not confirm deletion. Refresh the list before retrying.");
        });
        new Thread(task).start();
    }
}
