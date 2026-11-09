package dk.via.shiftmatch.exceptions;

import dk.via.shiftmatch.dto.ErrorDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Turns exceptions into an Error object with a fixed code and a Danish message for the user
// (design document section 3.6, NFR-06)
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorDto> api(ApiException e) {
        return respond(e.getCode(), e.getMessage());
    }

    // Another approval of the same shift was completed in the meantime (NFR-05, design document section 5.5)
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ErrorDto> optimisticLock(ObjectOptimisticLockingFailureException e) {
        log.info("Optimistic locking prevented a second approval: {}", e.getMessage());
        return respond(ErrorCode.SHIFT_NOT_OPEN, "Vagten er ikke længere ledig.");
    }

    // A lock could not be acquired because another approval was running at the same time (NFR-05)
    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ResponseEntity<ErrorDto> lockFailure(PessimisticLockingFailureException e) {
        log.info("Lock conflict during approval: {}", e.getMessage());
        return respond(ErrorCode.SHIFT_NOT_OPEN, "Vagten er ved at blive behandlet af en anden. Prøv igen.");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorDto> unreadable(HttpMessageNotReadableException e) {
        return respond(ErrorCode.MISSING_FIELD, "Oplysningerne kunne ikke læses. Kontrollér, at alle felter er udfyldt korrekt.");
    }

    private static ResponseEntity<ErrorDto> respond(ErrorCode code, String message) {
        return ResponseEntity.status(code.status()).body(new ErrorDto(code.name(), message));
    }
}
