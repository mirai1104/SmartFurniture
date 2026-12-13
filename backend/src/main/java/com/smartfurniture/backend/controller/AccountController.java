package com.smartfurniture.backend.controller;

import com.smartfurniture.backend.dto.auth.Account.*;
import com.smartfurniture.backend.dto.auth.MessageResponse;
import com.smartfurniture.backend.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api/v1/account")
@RequiredArgsConstructor
public class AccountController {
    private final AccountService accounts;

    @GetMapping
    public Profile get(Principal principal) {
        return accounts.get(principal.getName());
    }

    @PutMapping
    public Profile update(Principal principal, @Valid @RequestBody Update data) {
        return accounts.update(principal.getName(), data);
    }

    @PutMapping("/password")
    public MessageResponse changePassword(Principal principal, @Valid @RequestBody Password data) {
        accounts.changePassword(principal.getName(), data);
        return new MessageResponse("Đã đổi mật khẩu.");
    }
}
