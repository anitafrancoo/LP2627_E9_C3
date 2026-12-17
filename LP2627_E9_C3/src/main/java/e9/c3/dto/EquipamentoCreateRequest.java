package e9.c3.dto;

public record EquipamentoCreateRequest(
		String nome, 
		Double valor, 
		String estado, 
		String modelo,
        String marca, 
        String numeroSerie, 
        Double caucao, 
        String tipo) {}
