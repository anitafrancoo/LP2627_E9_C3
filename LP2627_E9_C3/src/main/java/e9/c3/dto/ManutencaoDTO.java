package e9.c3.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;


@JsonIgnoreProperties(ignoreUnknown = true)
public record ManutencaoDTO(
		UUID id, 
		Long equipamentoId, 
		UUID utilizadorId, 
		LocalDate dataManutencao,
        LocalDate dataPrevistaConclusao, 
        LocalDate dataConclusao, String descricao,
        BigDecimal custo, 
        boolean concluida, 
        String observacoes) {}
