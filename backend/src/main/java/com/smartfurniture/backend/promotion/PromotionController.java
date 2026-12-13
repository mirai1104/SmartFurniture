package com.smartfurniture.backend.promotion;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/promotions")
public class PromotionController {
    private final PromotionService service;

    public PromotionController(PromotionService service) {
        this.service = service;
    }

    @GetMapping
    public List<PromotionService.View> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PromotionService.View create(@Valid @RequestBody PromotionService.Input input) {
        return service.save(null, input);
    }

    @PutMapping("/{id}")
    public PromotionService.View update(@PathVariable Long id, @Valid @RequestBody PromotionService.Input input) {
        return service.save(id, input);
    }

    @DeleteMapping("/{id}")
    public PromotionService.View delete(@PathVariable Long id) {
        return service.delete(id);
    }
}
