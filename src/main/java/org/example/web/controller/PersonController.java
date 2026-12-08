package org.example.web.controller;

import jakarta.validation.ConstraintViolation;
import org.example.dto.ErrorMessageResponseDTO;
import org.example.dto.FieldErrorDTO;
import org.example.dto.PersonResponseDTO;
import org.example.dto.RegistrationRequestDTO;
import org.example.dto.ValidationErrorResponseDTO;
import org.example.exceptions.CredentialsUniqueException;
import org.example.exceptions.RepositoryException;
import org.example.exceptions.RepositoryItemExistsException;
import org.example.exceptions.TransactionManagerSQLException;
import org.example.service.PersonService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Validator;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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
@RequestMapping("/api/persons")
public class PersonController {
    private static final Logger log = LoggerFactory.getLogger(PersonController.class);
    private final PersonService personService;
    private final Validator validator;

    public PersonController(PersonService personService, Validator validator) {
        this.personService = personService;
        this.validator = validator;
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getPersonById(@PathVariable UUID id, @SessionAttribute("personId") UUID sessionPersonId) {
        log.info("Получен запрос на получения данных пользователя с id {}", id);
        if (!id.equals(sessionPersonId)) {
            log.warn("Попытка получения чужих данных. Id запрашиваемого пользователя : {}; Id запрашивающего: {};", id, sessionPersonId);
            return new ResponseEntity<>(new ErrorMessageResponseDTO("Данного пользователя нет в базе"), HttpStatus.NOT_FOUND);
        }

        try {
            PersonResponseDTO person = personService.findById(id);
            return ResponseEntity.ok(person);
        } catch (RepositoryItemExistsException e) {
            log.info("Пользователя с id {} нет в базе", id);
            return new ResponseEntity<>(new ErrorMessageResponseDTO("Данного клиента нет в базе"), HttpStatus.NOT_FOUND);
        } catch (RuntimeException e) {
            log.error("Ошибка при получении клиента {}", id, e);
            return new ResponseEntity<>(new ErrorMessageResponseDTO("Внутренняя ошибка"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @PostMapping
    public ResponseEntity<?> registrationPerson(@RequestBody RegistrationRequestDTO registrationRequestDTO) {
        Set<ConstraintViolation<RegistrationRequestDTO>> violations = validator.validate(registrationRequestDTO);
        if (!violations.isEmpty()) {
            List<FieldErrorDTO> errors = violations.stream()
                    .map(v -> new FieldErrorDTO(v.getPropertyPath().toString(), v.getMessage()))
                    .sorted(Comparator.comparing(FieldErrorDTO::field))     // Set не упорядочен — отсортируем для стабильности
                    .toList();

            return new ResponseEntity<>(new ValidationErrorResponseDTO("Некорректные данные", errors), HttpStatus.BAD_REQUEST);
        }
        try {
            UUID idPerson = personService.createPerson(registrationRequestDTO.person(), registrationRequestDTO.credentials());
            return ResponseEntity.created(URI.create("/api/persons/" + idPerson)).body(Map.of("id", idPerson));
        } catch (RepositoryException | TransactionManagerSQLException e) {
            log.error(e.getMessage(), e);
            return new ResponseEntity<>(new ErrorMessageResponseDTO("Ошибка сохранения, попробуйте позже"), HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (CredentialsUniqueException e) {
            log.info("Логин занят");
            return new ResponseEntity<>(new ErrorMessageResponseDTO(e.getMessage()), HttpStatus.CONFLICT);
        } catch (RuntimeException e) {
            log.error("Ошибка регистрации клиента", e);
            return new ResponseEntity<>(new ErrorMessageResponseDTO("Внутренняя ошибка"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}
