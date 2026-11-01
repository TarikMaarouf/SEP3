package dk.via.shiftmatch.entiteter;

import jakarta.persistence.*;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "vagt")
public class Vagt {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "arbejdsgiver_id")
    private Arbejdsgiver arbejdsgiver;

    @Embedded
    private Tidsrum tidsrum;

    @Column(nullable = false)
    private String beskrivelse;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Vagtstatus status = Vagtstatus.LEDIG;

    // Optimistisk låsning, så to samtidige godkendelser ikke begge gennemføres (NFR-05)
    @Version
    private Long version;

    @ManyToMany
    @JoinTable(name = "vagt_kompetencekrav",
            joinColumns = @JoinColumn(name = "vagt_id"),
            inverseJoinColumns = @JoinColumn(name = "kompetence_id"))
    private Set<Kompetence> kompetencekrav = new HashSet<>();

    @OneToMany(mappedBy = "vagt")
    private List<Ansoegning> ansoegninger = new ArrayList<>();

    public boolean erLedig(OffsetDateTime nu) {
        return status == Vagtstatus.LEDIG && tidsrum.getStart().isAfter(nu);
    }

    public int antalAnsoegninger() {
        return ansoegninger.size();
    }

    public Long getId() {
        return id;
    }

    public Arbejdsgiver getArbejdsgiver() {
        return arbejdsgiver;
    }

    public Tidsrum getTidsrum() {
        return tidsrum;
    }

    public String getBeskrivelse() {
        return beskrivelse;
    }

    public Vagtstatus getStatus() {
        return status;
    }

    public Set<Kompetence> getKompetencekrav() {
        return kompetencekrav;
    }

    public List<Ansoegning> getAnsoegninger() {
        return ansoegninger;
    }
}
