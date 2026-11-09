package dk.via.shiftmatch.entities;

import jakarta.persistence.*;

// Substitutes and employers are stored in the same table, and the role column tells which (DD7).
// The table is called app_user, because user is a reserved word in PostgreSQL.
@Entity
@Table(name = "app_user")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "role", discriminatorType = DiscriminatorType.STRING, length = 20)
public abstract class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 254)
    private String email;

    // Only the hash of the password is stored (NFR-03)
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    protected User() {
        // for JPA
    }

    protected User(String name, String email, String passwordHash) {
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public abstract Role getRole();

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }
}
