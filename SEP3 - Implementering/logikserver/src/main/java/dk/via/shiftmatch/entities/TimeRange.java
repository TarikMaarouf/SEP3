package dk.via.shiftmatch.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.OffsetDateTime;

@Embeddable
public class TimeRange {
    @Column(name = "start_time", nullable = false)
    private OffsetDateTime start;

    @Column(name = "end_time", nullable = false)
    private OffsetDateTime end;

    protected TimeRange() {
        // for JPA
    }

    public TimeRange(OffsetDateTime start, OffsetDateTime end) {
        if (!end.isAfter(start)) {
            // the message is shown to the user and is therefore in Danish (NFR-06)
            throw new IllegalArgumentException("Sluttidspunktet skal ligge efter starttidspunktet.");
        }
        this.start = start;
        this.end = end;
    }

    // A shift that starts exactly when another one ends does not overlap it (D3)
    public boolean overlaps(TimeRange other) {
        return start.isBefore(other.end) && other.start.isBefore(end);
    }

    public OffsetDateTime getStart() {
        return start;
    }

    public OffsetDateTime getEnd() {
        return end;
    }
}
