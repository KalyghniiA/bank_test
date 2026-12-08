package org.example.web.controller;

import org.example.dto.ErrorMessageResponseDTO;
import org.example.dto.PersonResponseDTO;
import org.example.exceptions.RepositoryItemExistsException;
import org.example.service.PersonService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.SessionAttribute;

import java.util.UUID;

@RestController
@RequestMapping("/api/me")
public class MeController {
    private static final Logger log = LoggerFactory.getLogger(MeController.class);
    private final PersonService personService;

    public MeController(PersonService personService) {
        this.personService = personService;
    }

    @GetMapping
    public ResponseEntity<?> me(@SessionAttribute("personId") UUID personId) {
        log.info("получен запрос на получение данных пользователя");
        try {
            PersonResponseDTO person = personService.findById(personId);
            ResponseEntity<?> resp = ResponseEntity.ok(person);
            log.info("Данные пользователя отправлены");
            return resp;
        } catch (RepositoryItemExistsException e) {
            log.info("Пользователя с id {} нет в базе", personId);
            return new ResponseEntity<>(new ErrorMessageResponseDTO(e.getMessage()), HttpStatus.NOT_FOUND);
        } catch (RuntimeException e) {
            log.error("Ошибка при получении клиента {}", personId, e);
            return new ResponseEntity<>(new ErrorMessageResponseDTO("Внутренняя ошибка"), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}
