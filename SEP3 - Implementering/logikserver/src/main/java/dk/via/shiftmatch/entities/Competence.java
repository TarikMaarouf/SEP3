package dk.via.shiftmatch.entities;

import jakarta.persistence.*;

import java.util.Locale;
import java.util.Objects;

@Entity
@Table(name = "competence")
public class Competence {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    protected Competence() {
        // for JPA
    }

    public Competence(String name) {
        this.name = normalize(name);
    }

    // The same competence is recognised regardless of surrounding spaces and upper or lower case (DD2)
    public static String normalize(String name) {
        return name.strip().toLowerCase(Locale.ROOT);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    // Two competences are the same if they have the same normalized name (DD2)
    @Override
    public boolean equals(Object o) {
        return o instanceof Competence other && Objects.equals(name, other.name);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(name);
    }
}
