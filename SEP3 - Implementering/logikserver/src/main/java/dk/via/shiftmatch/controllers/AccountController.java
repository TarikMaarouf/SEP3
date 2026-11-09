package dk.via.shiftmatch.controllers;

import dk.via.shiftmatch.dto.AccountDtos;
import dk.via.shiftmatch.entities.Role;
import dk.via.shiftmatch.exceptions.ApiException;
import dk.via.shiftmatch.security.PublicEndpoint;
import dk.via.shiftmatch.services.AccountService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// createAccount and logIn can be called without being logged in (design document section 3.3)
@RestController
public class AccountController {
    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PublicEndpoint
    @PostMapping("/api/accounts")
    public ResponseEntity<AccountDtos.User> createAccount(@RequestBody AccountDtos.CreateAccount body) {
        AccountDtos.User user = accountService.createAccount(body.name(), body.email(), body.password(), role(body.role()));
        return ResponseEntity.status(HttpStatus.CREATED).body(user);
    }

    @PublicEndpoint
    @PostMapping("/api/login")
    public AccountDtos.LoginResponse logIn(@RequestBody AccountDtos.Login body) {
        return accountService.logIn(body.email(), body.password());
    }

    private static Role role(String role) {
        if (role == null || role.isBlank()) {
            return null;
        }
        try {
            return Role.valueOf(role.strip().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw ApiException.missingField("Rolle");
        }
    }
}
