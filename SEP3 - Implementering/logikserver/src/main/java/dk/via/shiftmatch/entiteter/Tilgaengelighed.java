package dk.via.shiftmatch.entiteter;

import jakarta.persistence.*;

@Entity
@Table(name = "tilgaengelighed")
public class Tilgaengelighed {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Embedded
    private Tidsrum tidsrum;

    public Long getId() {
        return id;
    }

    public Tidsrum getTidsrum() {
        return tidsrum;
    }
}
