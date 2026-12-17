package e9.c3.dto;

import java.math.BigDecimal;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ReservaDTO(
		UUID id,
        Long recursoId,
        UUID clienteId,
        String dataInicio,
        String dataFim,
        String estado,
        String dataCriacao,
        BigDecimal precoOriginal,
        BigDecimal precoFinal) {
}

//resposta de fazermos get reserva