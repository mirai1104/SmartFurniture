package com.smartfurniture.backend.controller;

import com.smartfurniture.backend.dto.auth.ErrorResponse;
import com.smartfurniture.backend.dto.product.ProductRequest;
import com.smartfurniture.backend.dto.product.ProductResponse;
import com.smartfurniture.backend.dto.product.ShopProduct;
import com.smartfurniture.backend.dto.product.ShopProductDetail;
import com.smartfurniture.backend.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {
    private final ProductService service;

    @GetMapping("/storefront")
    public List<ShopProduct> storefront() {
        return service.storefront();
    }

    @GetMapping("/storefront/{code}")
    public ShopProductDetail storefrontDetail(@PathVariable String code) {
        return service.storefrontDetail(code);
    }

    @GetMapping
    public List<ProductResponse> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody ProductRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable long id, @Valid @RequestBody ProductRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/hide")
    public ProductResponse hide(@PathVariable long id) {
        return service.hide(id);
    }

    @PatchMapping("/{id}/show")
    public ProductResponse show(@PathVariable long id) {
        return service.show(id);
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ErrorResponse> handleError(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode())
                .body(new ErrorResponse(HttpStatus.valueOf(ex.getStatusCode().value()).name(), ex.getReason()));
    }
}
