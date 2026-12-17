package e9.c3.dto;

import java.util.UUID;

public record CriarDevolucaoRequest(
        UUID reservaId,
        String comprovativo,
        Boolean danificado) {
}

//corpo do POST /devolucoes