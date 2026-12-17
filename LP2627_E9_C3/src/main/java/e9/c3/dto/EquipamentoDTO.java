package e9.c3.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EquipamentoDTO(
		Long id, 
		String nome, 
		Double valor, 
		String estado, 
		String modelo,
        String marca, 
        String numeroSerie, 
        Double caucao, 
        String tipo, 
        int contadorReservas) {
	
	 // texto mostrado na ComboBox de manutenções
    @Override
    public String toString() {
        return nome + " (" + marca + " " + modelo + ")";
    }
}
