package br.com.estante.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateUserStatusRequestDto(@NotNull Boolean enabled) {
    
}