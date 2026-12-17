package e9.c3.dto;

public record ReagendarReservaRequest(
        String novaDataInicio,
        String novaDataFim) {
}

//o corpo do put /reservas/{id}/reagendar 