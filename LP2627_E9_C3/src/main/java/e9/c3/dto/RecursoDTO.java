	package e9.c3.dto;
	
	import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
	
	@JsonIgnoreProperties(ignoreUnknown = true)
	public record RecursoDTO(
	        Long id,
	        String nome,
	        Double valor,
	        EstadoRecurso estado,
	        Integer contadorReservas,
	        Integer capacidade,
	        String localizacao,
	        TipoEspaco tipo 
	) {}
