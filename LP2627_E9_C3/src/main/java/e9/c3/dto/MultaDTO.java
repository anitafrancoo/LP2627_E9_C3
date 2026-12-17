package e9.c3.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MultaDTO(@JsonProperty("tipo") String type,
                      @JsonProperty("valor") double amount,
                      @JsonProperty("aviso") String warning) {
}
