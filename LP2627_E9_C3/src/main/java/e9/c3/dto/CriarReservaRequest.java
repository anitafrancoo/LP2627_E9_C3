package e9.c3.dto;

import java.util.UUID;

public record CriarReservaRequest(
        Long recursoId,
        UUID clienteId,
        String dataInicio,
        String dataFim) {
}

//o corpo do post da reserva