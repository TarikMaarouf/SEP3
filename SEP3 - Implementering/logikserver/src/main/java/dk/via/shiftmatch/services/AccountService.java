package dk.via.shiftmatch.services;

import dk.via.shiftmatch.dto.AccountDtos;
import dk.via.shiftmatch.dto.DtoMapper;
import dk.via.shiftmatch.entities.Employer;
import dk.via.shiftmatch.entities.Role;
import dk.via.shiftmatch.entities.Substitute;
import dk.via.shiftmatch.entities.User;
import dk.via.shiftmatch.exceptions.ApiException;
import dk.via.shiftmatch.exceptions.ErrorCode;
import dk.via.shiftmatch.repositories.UserRepository;
import dk.via.shiftmatch.security.PasswordHasher;
import dk.via.shiftmatch.security.TokenService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// UC-1 Create account and UC-2 Log in
@Service
public class AccountService {
    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final TokenService tokenService;

    public AccountService(UserRepository userRepository, PasswordHasher passwordHasher, TokenService tokenService) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.tokenService = tokenService;
    }

    // FR-01, FR-02
    @Transactional
    public AccountDtos.User createAccount(String name, String email, String password, Role role) {
        Validation.require(name, "Navn");
        Validation.require(email, "E-mail");
        Validation.require(password, "Adgangskode");
        if (role == null) {
            throw ApiException.missingField("Rolle");
        }
        String cleanEmail = email.strip();
        if (userRepository.existsByEmailIgnoreCase(cleanEmail)) {
            throw emailExists();
        }
        String hash = passwordHasher.hash(password);
        User user = role == Role.SUBSTITUTE
                ? new Substitute(name.strip(), cleanEmail, hash)
                : new Employer(name.strip(), cleanEmail, hash);
        try {
            return DtoMapper.user(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException e) {
            // two accounts with the same e-mail created at the same time: the unique index decides (FR-02)
            throw emailExists();
        }
    }

    // FR-03. A wrong e-mail and a wrong password give the same response (NFR-01).
    @Transactional(readOnly = true)
    public AccountDtos.LoginResponse logIn(String email, String password) {
        if (email == null || password == null) {
            throw invalidLogin();
        }
        User user = userRepository.findByEmailIgnoreCase(email.strip())
                .filter(u -> passwordHasher.matches(password, u.getPasswordHash()))
                .orElseThrow(AccountService::invalidLogin);
        return new AccountDtos.LoginResponse(tokenService.issue(user), DtoMapper.user(user));
    }

    private static ApiException emailExists() {
        return new ApiException(ErrorCode.EMAIL_EXISTS, "Der findes allerede en konto med denne e-mail.");
    }

    private static ApiException invalidLogin() {
        return new ApiException(ErrorCode.INVALID_LOGIN, "Forkert e-mail eller adgangskode.");
    }
}
