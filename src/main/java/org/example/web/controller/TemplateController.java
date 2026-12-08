package org.example.web.controller;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.example.dto.ErrorMessageResponseDTO;
import org.example.dto.FieldErrorDTO;
import org.example.dto.TransferTemplateRequestDTO;
import org.example.dto.TransferTemplateResponseDTO;
import org.example.dto.ValidationErrorResponseDTO;
import org.example.exceptions.RepositoryException;
import org.example.exceptions.RepositoryItemExistsException;
import org.example.exceptions.RepositoryParamException;
import org.example.exceptions.SecurityBreachException;
import org.example.exceptions.TransactionManagerSQLException;
import org.example.service.TemplateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.SessionAttribute;

import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/transfer-templates")
public class TemplateController {
    private static final Logger log = LoggerFactory.getLogger(TemplateController.class);
    private final TemplateService templateService;
    private final Validator validator;

    public TemplateController(TemplateService templateService, Validator validator) {
        this.templateService = templateService;
        this.validator = validator;
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody TransferTemplateRequestDTO templateDto,
                                    @SessionAttribute("personId") UUID personId) {
        log.info("получен запрос на сохранение шаблона");
        Set<ConstraintViolation<TransferTemplateRequestDTO>> violations = validator.validate(templateDto);
        if (!violations.isEmpty()) {
            List<FieldErrorDTO> errors = violations.stream()
                    .map(v -> new FieldErrorDTO(v.getPropertyPath().toString(), v.getMessage()))
                    .sorted(Comparator.comparing(FieldErrorDTO::field))
                    .toList();
            return new ResponseEntity<>(new ValidationErrorResponseDTO("Некорректные данные", errors), HttpStatus.BAD_REQUEST);
        }

        try {
            UUID templateId = templateService.createTemplate(personId, templateDto);
            return ResponseEntity.created(URI.create("/api/transfer-templates/" + templateId)).body(Map.of("id", templateId));
        } catch (SecurityBreachException e) {
            log.warn("Ошибка безопасности: {}", e.getMessage());
            return new ResponseEntity<>(new ErrorMessageResponseDTO("Данного шаблона нет"), HttpStatus.NOT_FOUND);
        } catch (RepositoryParamException e) {
            log.info("Ошибка переданных параметров");
            return new ResponseEntity<>(new ErrorMessageResponseDTO(e.getMessage()), HttpStatus.BAD_REQUEST);
        } catch (RepositoryException | TransactionManagerSQLException e) {
            log.info("Ошибка сохранения данных");
            return new ResponseEntity<>(new ErrorMessageResponseDTO(e.getMessage()), HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (RuntimeException e) {
            log.error("Ошибка сохранения шаблона", e);
            return new ResponseEntity<>(new ErrorMessageResponseDTO("Внутренняя ошибка"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping
    public ResponseEntity<?> getAll(@SessionAttribute("personId") UUID personId) {
        log.info("Получен запрос на получения всех шаблонов пользователя {}",  personId);
        try {
            List<TransferTemplateResponseDTO> result = templateService.getTemplatesToPerson(personId);
            return ResponseEntity.ok(result);
        } catch (RepositoryException | TransactionManagerSQLException e) {
            log.info("Ошибка получения данных");
            return new ResponseEntity<>(new ErrorMessageResponseDTO("Ошибка получения данных, попробуйте позже"), HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (RuntimeException e) {
            log.info("Произошла ошибка базы");
            return new ResponseEntity<>(new ErrorMessageResponseDTO("Внутренняя ошибка"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/{templateId}")
    public ResponseEntity<?> get(@PathVariable("templateId") UUID templateId, @SessionAttribute("personId") UUID personId) {
        log.info("Получен запрос на получение шаблона");
        try {
            TransferTemplateResponseDTO responseDTO = templateService.getTemplate(personId, templateId);
            return ResponseEntity.ok(responseDTO);
        } catch (SecurityBreachException e) {
            log.warn("Ошибка безопасности: {}", e.getMessage());
            return new ResponseEntity<>(new ErrorMessageResponseDTO("Данного шаблона нет"), HttpStatus.NOT_FOUND);
        } catch (RepositoryItemExistsException e) {
            log.info("Запрашиваемого шаблона нет в базе");
            return new ResponseEntity<>(new ErrorMessageResponseDTO(e.getMessage()), HttpStatus.NOT_FOUND);
        } catch (RepositoryException | TransactionManagerSQLException e) {
            log.info("Ошибка сохранения данных");
            return new ResponseEntity<>(new ErrorMessageResponseDTO(e.getMessage()), HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (RuntimeException e) {
            log.error("Ошибка сохранения шаблона", e);
            return new ResponseEntity<>(new ErrorMessageResponseDTO("Внутренняя ошибка"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @PutMapping("/{templateId}")
    public ResponseEntity<?> update(@RequestBody TransferTemplateRequestDTO templateDto, @SessionAttribute("personId") UUID personId, @PathVariable UUID templateId) {
        log.info("Получен запрос на обновление шаблона");
        Set<ConstraintViolation<TransferTemplateRequestDTO>> violations = validator.validate(templateDto);
        if (!violations.isEmpty()) {
            List<FieldErrorDTO> errors = violations.stream()
                    .map(v -> new FieldErrorDTO(v.getPropertyPath().toString(), v.getMessage()))
                    .sorted(Comparator.comparing(FieldErrorDTO::field))
                    .toList();
            return new ResponseEntity<>(new ValidationErrorResponseDTO("Некорректные данные", errors), HttpStatus.BAD_REQUEST);
        }

        try {
            TransferTemplateResponseDTO result = templateService.updateTemplate(personId, templateId, templateDto);
            return  ResponseEntity.ok(result);
        } catch (SecurityBreachException e) {
            log.warn("Ошибка безопасности: {}", e.getMessage());
            return new ResponseEntity<>(new ErrorMessageResponseDTO("Данного шаблона нет в базе"),  HttpStatus.NOT_FOUND);
        } catch (RepositoryParamException e) {
            log.info("Переданы некорректные параметры");
            return new ResponseEntity<>(new ErrorMessageResponseDTO(e.getMessage()), HttpStatus.BAD_REQUEST);
        } catch (RepositoryItemExistsException e) {
            log.info("Данного шаблона нет в базе");
            return new ResponseEntity<>(new ErrorMessageResponseDTO("Данного шаблона нет в базе"), HttpStatus.NOT_FOUND);
        } catch (RepositoryException | TransactionManagerSQLException e) {
            log.info("Ошибка базы данных: {}", e.getMessage());
            return new ResponseEntity<>(new ErrorMessageResponseDTO(e.getMessage()), HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (RuntimeException e) {
            log.error("Ошибка сохранения шаблона", e);
            return new ResponseEntity<>(new ErrorMessageResponseDTO("Внутренняя ошибка"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @DeleteMapping("/{templateId}")
    public ResponseEntity<?> remove(@PathVariable UUID templateId, @SessionAttribute("personId") UUID personId) {
        log.info("Получен запрос на удаление данных");
        try {
            templateService.deleteTemplate(personId, templateId);
            return ResponseEntity.noContent().build();
        } catch (SecurityBreachException e) {
            log.warn("Ошибка безопасности: {}", e.getMessage());
            return new ResponseEntity<>(new ErrorMessageResponseDTO("Данного шаблона нет в базе"),  HttpStatus.NOT_FOUND);
        } catch (RepositoryItemExistsException e) {
            log.info("Данные уже удалены");
            return new  ResponseEntity<>(new ErrorMessageResponseDTO(e.getMessage()), HttpStatus.NOT_FOUND);
        } catch (RepositoryException | TransactionManagerSQLException e) {
            log.info("Ошибка базы данных: {}", e.getMessage());
            return new ResponseEntity<>(new ErrorMessageResponseDTO(e.getMessage()), HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (RuntimeException e) {
            log.error("Ошибка сохранения шаблона", e);
            return new ResponseEntity<>(new ErrorMessageResponseDTO("Внутренняя ошибка"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

}
