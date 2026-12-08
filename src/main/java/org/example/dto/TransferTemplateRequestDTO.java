package org.example.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

public record TransferTemplateRequestDTO(
        @NotBlank String name,
        @NotNull UUID accountFromId,
        @NotNull UUID accountToId,
        @NotNull @Positive BigDecimal amount,
        String description) {
}
