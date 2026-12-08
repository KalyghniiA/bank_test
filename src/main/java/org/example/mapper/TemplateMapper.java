package org.example.mapper;

import org.example.dto.TransferTemplateRequestDTO;
import org.example.dto.TransferTemplateResponseDTO;
import org.example.model.TransferTemplate;

import java.util.UUID;

public class TemplateMapper {
    public static TransferTemplate toTransferTemplate(UUID personId, TransferTemplateRequestDTO templateDto) {
        return new TransferTemplate(
                templateDto.name(),
                personId,
                templateDto.accountFromId(),
                templateDto.accountToId(),
                templateDto.amount(),
                templateDto.description());
    }

    public static TransferTemplate toTransferTemplate(UUID templateId, UUID personId, TransferTemplateRequestDTO templateDto) {
        return new TransferTemplate(
                templateId,
                templateDto.name(),
                personId,
                templateDto.accountFromId(),
                templateDto.accountToId(),
                templateDto.amount(),
                templateDto.description());
    }

    public static TransferTemplateResponseDTO toTransferTemplateResponseDTO(TransferTemplate transferTemplate) {
        return new TransferTemplateResponseDTO(
                transferTemplate.getId(),
                transferTemplate.getName(),
                transferTemplate.getAccountToId(),
                transferTemplate.getAccountFromId(),
                transferTemplate.getAmount(),
                transferTemplate.getDescription()
        );
    }
}
