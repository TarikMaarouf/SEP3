package dk.via.shiftmatch.entiteter;

import jakarta.persistence.*;

import java.util.Locale;

@Entity
@Table(name = "kompetence")
public class Kompetence {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String navn;

    // Samme kompetence genkendes uanset mellemrum i enderne og store og små bogstaver (DD2)
    public static String normaliser(String navn) {
        return navn.strip().toLowerCase(Locale.ROOT);
    }

    public Long getId() {
        return id;
    }

    public String getNavn() {
        return navn;
    }
}
