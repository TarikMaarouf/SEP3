package dk.via.shiftmatch.exceptions;

// The matching server does not respond (design document section 1.6)
public class MatchingUnavailableException extends ApiException {
    public MatchingUnavailableException(Throwable cause) {
        super(ErrorCode.MATCHING_UNAVAILABLE, "Vurderingen kan ikke foretages lige nu. Prøv igen om lidt.", cause);
    }
}
