package e9.c3.dto;

import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DiscountDTO(UUID id, @JsonProperty("percentagem") double percentage,
                          @JsonProperty("tipoRecurso") String resourceType) {
    @Override
    public String toString() {
        String type = resourceType == null ? "All resources" : resourceType;
        return percentage + "% | " + type + " | " + id.toString().substring(0, 8);
    }
}
