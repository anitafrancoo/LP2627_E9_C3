package e9.c3.dto;

import java.time.LocalDate;
import java.util.UUID;

// Dados da área pessoal do cliente, nao inclui a password.
public record ClienteDTO(UUID id, String nome, String email, String numeroCliente,
        Integer numeroAtrasos, Integer numeroEstragos, LocalDate dataFimRestricao,
        int totalReservas) {}