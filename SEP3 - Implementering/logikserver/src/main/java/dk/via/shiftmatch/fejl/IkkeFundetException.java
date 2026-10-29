package dk.via.shiftmatch.fejl;

// Ressourcen findes ikke eller tilhører en anden bruger (DD4)
public class IkkeFundetException extends RuntimeException {
    public IkkeFundetException(String besked) {
        super(besked);
    }
}
