package dk.via.shiftmatch.security;

import dk.via.shiftmatch.entities.Role;
import dk.via.shiftmatch.entities.User;
import dk.via.shiftmatch.exceptions.ApiException;
import dk.via.shiftmatch.exceptions.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;

// Issues and validates the token the web server sends in the Authorization header (DD1).
// The token contains the user's id, role and expiry time and is signed with HMAC-SHA256,
// so it cannot be changed without the logic server noticing.
@Service
public class TokenService {
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final byte[] secret;
    private final Duration validity;
    private final Clock clock;

    public TokenService(@Value("${shiftmatch.token.secret}") String secret,
                        @Value("${shiftmatch.token.validity-hours:8}") long validityHours,
                        Clock clock) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.validity = Duration.ofHours(validityHours);
        this.clock = clock;
    }

    public String issue(User user) {
        long expires = clock.instant().plus(validity).getEpochSecond();
        String payload = user.getId() + ":" + user.getRole().name() + ":" + expires;
        return ENCODER.encodeToString(payload.getBytes(StandardCharsets.UTF_8)) + "." + ENCODER.encodeToString(sign(payload));
    }

    public AuthUser validate(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 2) {
                throw notLoggedIn();
            }
            String payload = new String(DECODER.decode(parts[0]), StandardCharsets.UTF_8);
            if (!MessageDigest.isEqual(sign(payload), DECODER.decode(parts[1]))) {
                throw notLoggedIn();
            }
            String[] fields = payload.split(":");
            if (Long.parseLong(fields[2]) < clock.instant().getEpochSecond()) {
                throw notLoggedIn();
            }
            return new AuthUser(Long.parseLong(fields[0]), Role.valueOf(fields[1]));
        } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
            throw notLoggedIn();
        }
    }

    private byte[] sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static ApiException notLoggedIn() {
        return new ApiException(ErrorCode.NOT_LOGGED_IN, "Du skal logge ind igen.");
    }
}
