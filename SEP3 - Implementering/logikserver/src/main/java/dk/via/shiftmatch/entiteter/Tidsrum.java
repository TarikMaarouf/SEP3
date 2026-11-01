package dk.via.shiftmatch.entiteter;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.OffsetDateTime;

@Embeddable
public class Tidsrum {
    @Column(name = "starttidspunkt", nullable = false)
    private OffsetDateTime start;

    @Column(name = "sluttidspunkt", nullable = false)
    private OffsetDateTime slut;

    protected Tidsrum() {
        // til JPA
    }

    public Tidsrum(OffsetDateTime start, OffsetDateTime slut) {
        if (!slut.isAfter(start)) {
            throw new IllegalArgumentException("Sluttidspunktet skal ligge efter starttidspunktet.");
        }
        this.start = start;
        this.slut = slut;
    }

    // En vagt, der starter præcis, når en anden slutter, overlapper ikke (D3)
    public boolean overlapper(Tidsrum andet) {
        return start.isBefore(andet.slut) && andet.start.isBefore(slut);
    }

    public OffsetDateTime getStart() {
        return start;
    }

    public OffsetDateTime getSlut() {
        return slut;
    }
}
