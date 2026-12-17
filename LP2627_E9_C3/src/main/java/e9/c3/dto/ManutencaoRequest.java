package e9.c3.dto;

import java.math.BigDecimal; 
import java.time.LocalDate;

public record ManutencaoRequest(
		LocalDate dataManutencao, 
		LocalDate dataPrevistaConclusao,
        String descricao, 
        BigDecimal custo, 
        String observacoes) {}
