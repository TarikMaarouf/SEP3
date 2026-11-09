package dk.via.shiftmatch.security;

import dk.via.shiftmatch.entities.Role;

// The logged-in user, read from the token (DD1)
public record AuthUser(long id, Role role) {
}
