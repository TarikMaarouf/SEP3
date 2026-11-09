package dk.via.shiftmatch.dto;

// Data objects for createAccount and logIn (design document section 3.5)
public final class AccountDtos {
    private AccountDtos() {
    }

    public record CreateAccount(String name, String email, String password, String role) {
    }

    public record Login(String email, String password) {
    }

    public record User(long id, String name, String email, String role) {
    }

    public record LoginResponse(String token, User user) {
    }
}
