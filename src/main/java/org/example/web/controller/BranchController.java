package org.example.web.controller;

import org.example.model.Branch;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/branches")
public class BranchController {
    private final List<Branch> branches;

    public BranchController() {
        this.branches = List.of(
                new Branch(1, "Центральный", "Москва"),
                new Branch(2, "Северный", "Тюмень", LocalTime.of(18, 0), LocalTime.of(22, 0)),
                new Branch(3, "Восточный", "Тюмень"),
                new Branch(4, "Южный", "Тюмень"),
                new Branch(5, "Парк", "Тюмень"),
                new Branch(6, "Западный", "Москва")
        );
    }

    @GetMapping
    public ResponseEntity<?> getBranches(@RequestParam(name = "city", required = false) String city,
                                                   @RequestParam(name = "openOnly", required = false) Boolean openOnly,
                                                   @RequestParam(name = "limit", required = false) Integer limit) {

        int limitBranches = limit == null ? 5 : limit;
        if (limitBranches < 1 || limitBranches > 20) {
            return new ResponseEntity<>(Map.of("message","Ошибка лимита"), HttpStatus.BAD_REQUEST);
        }


        return new ResponseEntity<>(branches.stream()
                .filter(branch -> city == null || branch.getCity().equalsIgnoreCase(city))
                .filter(branch -> openOnly == null ||  !openOnly || (branch.getOpenTime().isBefore(LocalTime.now()) && branch.getCloseTime().isAfter(LocalTime.now())))
                .limit(limitBranches)
                .toList(), HttpStatus.OK);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getBranch(@PathVariable("id") Integer id) {
        Branch result = branches.stream().filter(branch -> branch.getId() == id).findFirst().orElse(null);

        return result == null
                ? new ResponseEntity<>(Map.of("message","Данного отделения нет"), HttpStatus.NOT_FOUND)
                : new ResponseEntity<>(result, HttpStatus.OK);
    }
}
