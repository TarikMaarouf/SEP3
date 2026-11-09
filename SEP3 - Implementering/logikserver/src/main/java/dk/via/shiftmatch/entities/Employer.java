package dk.via.shiftmatch.entities;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("EMPLOYER")
public class Employer extends User {
    protected Employer() {
        // for JPA
    }

    public Employer(String name, String email, String passwordHash) {
        super(name, email, passwordHash);
    }

    @Override
    public Role getRole() {
        return Role.EMPLOYER;
    }
}
