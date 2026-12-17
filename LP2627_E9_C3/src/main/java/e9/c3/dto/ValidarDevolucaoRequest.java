package e9.c3.dto;

public record ValidarDevolucaoRequest(
        String comprovativo,
        Boolean danificado) {
}

//corpo do PUT /devolucoes/{id}/validar