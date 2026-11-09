package dk.via.shiftmatch.security;

import dk.via.shiftmatch.entities.Role;
import dk.via.shiftmatch.exceptions.ApiException;
import dk.via.shiftmatch.exceptions.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneOffset;

import static dk.via.shiftmatch.TestData.*;
import static org.assertj.core.api.Assertions.*;

// Unit tests of login token (DD1) and password hashing (NFR-03)
class SecurityTest {
    private final Clock clock = Clock.fixed(NOW.toInstant(), ZoneOffset.UTC);
    private final TokenService tokens = new TokenService("test-secret", 8, clock);

    @Test
    @DisplayName("DD1: the token contains the user's id and role")
    void tokenRoundTrip() {
        AuthUser user = tokens.validate(tokens.issue(substitute(7, "Anna")));
        assertThat(user).isEqualTo(new AuthUser(7, Role.SUBSTITUTE));
    }

    @Test
    @DisplayName("NFR-02: a token that has been changed is rejected")
    void tamperedToken() {
        String token = tokens.issue(substitute(7, "Anna"));
        String[] parts = token.split("\\.");
        // the payload is changed to say EMPLOYER, but the signature is kept
        String forged = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString("7:EMPLOYER:9999999999".getBytes()) + "." + parts[1];
        assertNotLoggedIn(() -> tokens.validate(forged));
        assertNotLoggedIn(() -> tokens.validate("not-a-token"));
    }

    @Test
    @DisplayName("DD1: an expired token is rejected")
    void expiredToken() {
        String token = tokens.issue(employer(1));
        TokenService later = new TokenService("test-secret", 8, Clock.offset(clock, Duration.ofHours(9)));
        assertNotLoggedIn(() -> later.validate(token));
    }

    @Test
    @DisplayName("NFR-03: the password is stored as a hash that cannot be read back")
    void passwordHash() {
        PasswordHasher hasher = new PasswordHasher();
        String hash = hasher.hash("Test1234");
        assertThat(hash).doesNotContain("Test1234");
        assertThat(hasher.matches("Test1234", hash)).isTrue();
        assertThat(hasher.matches("forkert", hash)).isFalse();
    }

    private static void assertNotLoggedIn(org.assertj.core.api.ThrowableAssert.ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getCode()).isEqualTo(ErrorCode.NOT_LOGGED_IN);
    }
}
