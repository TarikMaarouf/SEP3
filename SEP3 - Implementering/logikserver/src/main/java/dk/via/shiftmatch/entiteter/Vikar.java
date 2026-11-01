package dk.via.shiftmatch.entiteter;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@DiscriminatorValue("VIKAR")
public class Vikar extends Bruger {
    @ManyToMany
    @JoinTable(name = "vikar_kompetence",
            joinColumns = @JoinColumn(name = "vikar_id"),
            inverseJoinColumns = @JoinColumn(name = "kompetence_id"))
    private Set<Kompetence> kompetencer = new HashSet<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "vikar_id", nullable = false)
    private List<Tilgaengelighed> tilgaengelighed = new ArrayList<>();

    @Override
    public Rolle getRolle() {
        return Rolle.VIKAR;
    }

    public Set<Kompetence> getKompetencer() {
        return kompetencer;
    }

    public List<Tilgaengelighed> getTilgaengelighed() {
        return tilgaengelighed;
    }
}
