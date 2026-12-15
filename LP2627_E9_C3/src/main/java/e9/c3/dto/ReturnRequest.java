package e9.c3.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ReturnRequest(
        @JsonProperty("comprovativo") String proof,
        @JsonProperty("danificado") boolean damaged) {
}
