package org.example.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record TransferTemplateResponseDTO(
        UUID id,
        String name,
        UUID accountToId,
        UUID accountFromId,
        BigDecimal amount,
        String description
) {
}
