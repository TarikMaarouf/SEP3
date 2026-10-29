package dk.via.shiftmatch.entiteter;

import jakarta.persistence.*;

// Vikarer og arbejdsgivere ligger i samme tabel, og kolonnen rolle afgør hvilken (DD7)
@Entity
@Table(name = "bruger")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "rolle", discriminatorType = DiscriminatorType.STRING, length = 20)
public abstract class Bruger {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String navn;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(name = "adgangskode_hash", nullable = false, length = 100)
    private String adgangskodeHash;

    public abstract Rolle getRolle();

    public Long getId() {
        return id;
    }

    public String getNavn() {
        return navn;
    }

    public String getEmail() {
        return email;
    }
}
