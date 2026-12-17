package e9.c3.dto;

import java.util.UUID;

// Dados devolvidos pela API ,nunca inclui a password nem hash
public record UtilizadorDTO(UUID id, String nome, String email, String role) {}
