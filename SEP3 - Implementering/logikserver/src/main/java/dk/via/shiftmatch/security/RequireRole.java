package dk.via.shiftmatch.security;

import dk.via.shiftmatch.entities.Role;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// Marks an endpoint that belongs to one role. A call from the other role is rejected with WRONG_ROLE (NFR-02).
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {
    Role value();
}
