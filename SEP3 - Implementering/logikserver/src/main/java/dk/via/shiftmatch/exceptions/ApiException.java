package dk.via.shiftmatch.exceptions;

// An error that is sent to the web server as an Error object with a fixed code and a message.
// The message is shown to the user and is therefore in Danish (NFR-06).
public class ApiException extends RuntimeException {
    private final ErrorCode code;

    public ApiException(ErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    public ApiException(ErrorCode code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public ErrorCode getCode() {
        return code;
    }

    public static ApiException missingField(String field) {
        return new ApiException(ErrorCode.MISSING_FIELD, "Feltet \"" + field + "\" skal udfyldes.");
    }

    // A resource that belongs to another user is treated as if it does not exist (DD4)
    public static ApiException notFound(String what) {
        return new ApiException(ErrorCode.NOT_FOUND, what + " findes ikke.");
    }
}
