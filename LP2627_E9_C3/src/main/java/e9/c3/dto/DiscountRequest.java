package e9.c3.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record DiscountRequest(
        @JsonProperty("percentagem") double percentage,
        @JsonProperty("tipoRecurso") String resourceType) {
}
