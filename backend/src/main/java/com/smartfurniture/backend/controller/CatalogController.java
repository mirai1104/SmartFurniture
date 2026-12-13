package com.smartfurniture.backend.controller;

import com.smartfurniture.backend.dto.auth.ErrorResponse;
import com.smartfurniture.backend.entity.CatalogItem.Kind;
import com.smartfurniture.backend.service.CatalogService;
import com.smartfurniture.backend.service.CatalogService.Item;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog")
@RequiredArgsConstructor
public class CatalogController {
    private final CatalogService service;

    public record NameRequest(@NotBlank @Size(max = 120) String name) {}

    @GetMapping
    public List<Item> list() {
        return service.list();
    }

    @PostMapping("/{kind}")
    @ResponseStatus(HttpStatus.CREATED)
    public Item create(@PathVariable Kind kind, @Valid @RequestBody NameRequest request) {
        return service.create(kind, request.name());
    }

    @PutMapping("/{kind}/{id}")
    public Item update(@PathVariable Kind kind, @PathVariable long id, @Valid @RequestBody NameRequest request) {
        return service.update(kind, id, request.name());
    }

    @DeleteMapping("/{kind}/{id}")
    public Item delete(@PathVariable Kind kind, @PathVariable long id) {
        return service.delete(kind, id);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    ErrorResponse duplicate() {
        return new ErrorResponse("CONFLICT", "Tên này đã tồn tại trong danh mục.");
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ErrorResponse> error(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).body(new ErrorResponse("CATALOG_ERROR", ex.getReason()));
    }
}
