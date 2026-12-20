package br.com.estante.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReportUserRequestDto(
        @NotNull(message = "Informe o usuário denunciado") Long reportedUserId,
        @NotBlank(message = "Explique o motivo da denúncia")
        @Size(min = 10, max = 2000, message = "A justificativa deve ter entre 10 e 2000 caracteres")
        String reason
) {
}