package dk.via.shiftmatch.fejl;

import dk.via.shiftmatch.dto.FejlDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Omdanner fejl til et Fejl-objekt med fast kode og dansk besked (designdokumentet afsnit 3.6, NFR-06)
@RestControllerAdvice
public class FejlHaandtering {
    @ExceptionHandler(IkkeFundetException.class)
    public ResponseEntity<FejlDto> ikkeFundet(IkkeFundetException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new FejlDto("IKKE_FUNDET", e.getMessage()));
    }

    @ExceptionHandler(MatchingUtilgaengeligException.class)
    public ResponseEntity<FejlDto> matchingUtilgaengelig(MatchingUtilgaengeligException e) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new FejlDto("MATCHING_UTILGAENGELIG", "Ansøgerne kan ikke vurderes lige nu. Prøv igen om lidt."));
    }
}
