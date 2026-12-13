package com.gummi.auth.controller;

import com.gummi.auth.dto.AccountRequests;
import com.gummi.auth.dto.AuthResponse;
import com.gummi.auth.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Someone's own account. The gateway only forwards these with a valid token, and sets userId from it. */
@RestController
public class AccountController {

    private final AccountService accounts;

    public AccountController(AccountService accounts) {
        this.accounts = accounts;
    }

    @PostMapping("/api/account")
    public AccountRequests.View me(@Valid @RequestBody AccountRequests.Me request) {
        return accounts.me(request.userId());
    }

    @PostMapping("/api/account/password")
    public AuthResponse changePassword(@Valid @RequestBody AccountRequests.ChangePassword request) {
        return accounts.changePassword(request);
    }

    @PostMapping("/api/account/sign-out-everywhere")
    public AuthResponse signOutEverywhere(@Valid @RequestBody AccountRequests.Me request) {
        return accounts.signOutEverywhere(request.userId());
    }

    /** For the gateway: whose older tokens to refuse. Never routed publicly. */
    @GetMapping("/internal/sessions/ended")
    public Map<String, Long> endedSessions() {
        return accounts.endedSessions();
    }
}
