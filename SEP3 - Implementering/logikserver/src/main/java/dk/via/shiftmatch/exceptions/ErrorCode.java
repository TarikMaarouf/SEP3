package dk.via.shiftmatch.exceptions;

import org.springframework.http.HttpStatus;

// The error codes in design document section 3.6
public enum ErrorCode {
    MISSING_FIELD(HttpStatus.BAD_REQUEST),
    INVALID_TIME_RANGE(HttpStatus.BAD_REQUEST),
    START_IN_PAST(HttpStatus.BAD_REQUEST),
    INVALID_LOGIN(HttpStatus.UNAUTHORIZED),
    NOT_LOGGED_IN(HttpStatus.UNAUTHORIZED),
    WRONG_ROLE(HttpStatus.FORBIDDEN),
    NOT_FOUND(HttpStatus.NOT_FOUND),
    EMAIL_EXISTS(HttpStatus.CONFLICT),
    COMPETENCE_EXISTS(HttpStatus.CONFLICT),
    SHIFT_NOT_OPEN(HttpStatus.CONFLICT),
    ALREADY_APPLIED(HttpStatus.CONFLICT),
    OVERLAP(HttpStatus.CONFLICT),
    APPLICATION_NOT_PENDING(HttpStatus.CONFLICT),
    SHIFT_NOT_ASSIGNED(HttpStatus.CONFLICT),
    MESSAGE_TOO_LONG(HttpStatus.BAD_REQUEST),
    MATCHING_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE);

    private final HttpStatus status;

    ErrorCode(HttpStatus status) {
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
