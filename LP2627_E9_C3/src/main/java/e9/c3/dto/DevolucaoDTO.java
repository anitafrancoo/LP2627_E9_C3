package e9.c3.dto;

import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DevolucaoDTO(
        UUID id,
        UUID reservaId,
        UUID clienteId,
        String dataDevolucao,
        String comprovativo,
        String estado,
        long diasAtraso,
        boolean danificado,
        List<MultaItem> multas) {

    //cada multa da devolução.
    
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MultaItem(String tipo, double valor, String aviso) {
    }
}

//resposta do POST /devolucoes , GET /devolucoes/{id} e PUT /validar