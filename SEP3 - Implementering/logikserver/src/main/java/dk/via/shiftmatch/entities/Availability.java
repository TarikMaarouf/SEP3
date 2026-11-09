package dk.via.shiftmatch.entities;

import jakarta.persistence.*;

@Entity
@Table(name = "availability")
public class Availability {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Embedded
    private TimeRange timeRange;

    protected Availability() {
        // for JPA
    }

    public Availability(TimeRange timeRange) {
        this.timeRange = timeRange;
    }

    public Long getId() {
        return id;
    }

    public TimeRange getTimeRange() {
        return timeRange;
    }
}
