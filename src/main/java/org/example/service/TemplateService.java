package org.example.service;

import org.example.dto.TransferTemplateRequestDTO;
import org.example.dto.TransferTemplateResponseDTO;
import org.example.exceptions.RepositoryException;
import org.example.exceptions.RepositoryItemExistsException;
import org.example.exceptions.RepositoryParamException;
import org.example.exceptions.SecurityBreachException;
import org.example.exceptions.TransactionManagerSQLException;
import org.example.mapper.TemplateMapper;
import org.example.model.BankAccount;
import org.example.model.TransferTemplate;
import org.example.repository.BankAccountRepository;
import org.example.repository.TemplateRepository;
import org.example.util.transaction_manager.TransactionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class TemplateService {
    private final TemplateRepository<UUID, TransferTemplate> templateRepository;
    private final BankAccountRepository<UUID, BankAccount> bankAccountRepository;
    private static final Logger log = LoggerFactory.getLogger(TemplateService.class);
    private final TransactionManager transactionManager;

    public TemplateService(TemplateRepository<UUID, TransferTemplate> templateRepository,
                           BankAccountRepository<UUID, BankAccount> bankAccountRepository,
                           TransactionManager transactionManager) {
        this.templateRepository = templateRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.transactionManager = transactionManager;
    }

    public UUID createTemplate(UUID personId, TransferTemplateRequestDTO templateDTO) {
        log.info("Получен запрос на создание шаблона платежа");
        TransferTemplate template = TemplateMapper.toTransferTemplate(personId, templateDTO);
        try {
            transactionManager.runInTransaction(() -> {
                UUID personIdToAccount = bankAccountRepository.getPersonIdByAccountId(templateDTO.accountFromId());
                if (!personId.equals(personIdToAccount)) {
                    log.warn("Попытка создания шаблона платеж на счет, который не принадлежит клиенту");
                    throw new SecurityBreachException("Счет принадлежит другому клиенту");
                }

                if (template.getAccountFromId().equals(template.getAccountToId())) {
                    log.info("Попытка создания шаблона платежа, где счета отправки и получения совпадают");
                    throw new RepositoryParamException("Счета отправки и получения совпадают");
                }

                templateRepository.save(template.getId(), template);
            });
        } catch (RepositoryException e) {
            log.error("Произошла ошибка работы с данными: {}", e.getCause().getMessage(), e);
            throw e;
        } catch (TransactionManagerSQLException e) {
            log.error("Произошла ошибка менеджера транзакции", e);
            throw e;
        }
        return template.getId();
    }

    public TransferTemplateResponseDTO getTemplate(UUID personId, UUID templateId) {
        log.info("Получен запрос на получение шаблона");
        try {
            return transactionManager.runInTransaction(() -> {
                TransferTemplate template = templateRepository.get(templateId).orElseThrow(() -> new RepositoryItemExistsException("Данного шаблона нет"));
                if (!template.getPersonId().equals(personId)) {
                    log.warn("Попытка получения шаблона, пользователем, кому шаблон не принадлежит");
                    throw new SecurityBreachException("Попытка получения шаблона, пользователем, кому шаблон не принадлежит");
                }

                return TemplateMapper.toTransferTemplateResponseDTO(template);
            });
        } catch (RepositoryException e) {
            log.error("Произошла ошибка работы с данными: {}", e.getCause().getMessage(), e);
            throw e;
        } catch (TransactionManagerSQLException e) {
            log.error("Произошла ошибка менеджера транзакции", e);
            throw e;
        }
    }

    public List<TransferTemplateResponseDTO> getTemplatesToPerson(UUID personId) {
        try {
            return transactionManager.runInTransaction(() -> {
                List<TransferTemplateResponseDTO> templatesDto = new ArrayList<>();
                    List<TransferTemplate> templates = templateRepository.getAllToPerson(personId);
                    if (templates != null && !templates.isEmpty()) {
                        for (TransferTemplate template : templates) {
                            templatesDto.add(TemplateMapper.toTransferTemplateResponseDTO(template));
                        }
                    }
                    return templatesDto;
            });
        } catch (RepositoryException e) {
            log.error("Произошла ошибка работы с данными: {}", e.getCause().getMessage(), e);
            throw e;
        } catch (TransactionManagerSQLException e) {
            log.error("Произошла ошибка менеджера транзакции", e);
            throw e;
        }
    }

    public TransferTemplateResponseDTO updateTemplate(UUID personId, UUID templateId, TransferTemplateRequestDTO templateDTO) {
        log.info("Получен запрос на обновление шаблона");
        try {
            return transactionManager.runInTransaction(() -> {
                TransferTemplate newTemplate = TemplateMapper.toTransferTemplate(templateId, personId, templateDTO);
                TransferTemplate oldTemplateToBase = templateRepository.get(templateId).orElseThrow(() -> new RepositoryItemExistsException("Данный шаблон отсутствует в базе"));

                if (!personId.equals(oldTemplateToBase.getPersonId())) {
                    log.warn("Попытка изменить чужой шаблон");
                    throw new SecurityBreachException("Попытка изменить чужой шаблон");
                }

                if (newTemplate.equals(oldTemplateToBase)) {
                    return TemplateMapper.toTransferTemplateResponseDTO(newTemplate);
                }

                if (newTemplate.getAccountToId().equals(newTemplate.getAccountFromId())) {
                    log.info("Попытка создания шаблона платежа, где счета отправки и получения совпадают");
                    throw new RepositoryParamException("Счета отправки и получения совпадают");
                }

                UUID personIdToAccountTo = bankAccountRepository.getPersonIdByAccountId(newTemplate.getAccountFromId());
                if (!personId.equals(personIdToAccountTo)) {
                    log.warn("Попытка изменения шаблона пользователем, который не владеет счетом");
                    throw new SecurityBreachException("Данного шаблона нет в базе");
                }

                templateRepository.update(oldTemplateToBase,  newTemplate);
                return TemplateMapper.toTransferTemplateResponseDTO(newTemplate);
            });
        } catch (RepositoryItemExistsException e) {
            log.info("Данных нет");
            throw e;
        } catch (RepositoryException e) {
            log.error("Произошла ошибка работы с данными: {}", e.getCause().getMessage(), e);
            throw e;
        } catch (TransactionManagerSQLException e) {
            log.error("Произошла ошибка менеджера транзакции", e);
            throw e;
        }
    }

    public void deleteTemplate(UUID personId, UUID templateId) {
        log.info("Получен запрос на удаления шаблона");
        try {
            transactionManager.runInTransaction(() -> {
                TransferTemplate template = templateRepository.get(templateId).orElseThrow(() -> new RepositoryItemExistsException("Данного шаблона нет в базе"));

                if (!personId.equals(template.getPersonId())) {
                    log.warn("Попытка удаления шаблона пользователем, который не принадлежит ему");
                    throw new SecurityBreachException("Попытка удаления шаблона пользователем, который не принадлежит ему");
                }

                templateRepository.delete(templateId);
            });
        } catch (RepositoryException e) {
            log.error("Произошла ошибка работы с данными: {}", e.getCause().getMessage(), e);
            throw e;
        } catch (TransactionManagerSQLException e) {
            log.error("Произошла ошибка менеджера транзакции", e);
            throw e;
        }
    }
}
