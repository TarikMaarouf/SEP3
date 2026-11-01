package dk.via.shiftmatch.fejl;

public class MatchingUtilgaengeligException extends RuntimeException {
    public MatchingUtilgaengeligException(Throwable aarsag) {
        super("Matchingserveren svarer ikke.", aarsag);
    }
}
