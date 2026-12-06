package dk.via.shiftmatch.entities;

import jakarta.persistence.*;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Entity
@Table(name = "shift")
public class Shift {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employer_id")
    private Employer employer;

    @Embedded
    private TimeRange timeRange;

    @Column(nullable = false)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ShiftStatus status = ShiftStatus.OPEN;

    // Optimistic locking, so two simultaneous approvals cannot both succeed (NFR-05)
    @Version
    private Long version;

    @ManyToMany
    @JoinTable(name = "shift_required_competence",
            joinColumns = @JoinColumn(name = "shift_id"),
            inverseJoinColumns = @JoinColumn(name = "competence_id"))
    private Set<Competence> requiredCompetences = new HashSet<>();

    @OneToMany(mappedBy = "shift")
    private List<Application> applications = new ArrayList<>();

    protected Shift() {
        // for JPA
    }

    public Shift(Employer employer, TimeRange timeRange, String description, Set<Competence> requiredCompetences) {
        this.employer = employer;
        this.timeRange = timeRange;
        this.description = description;
        this.requiredCompetences = new HashSet<>(requiredCompetences);
    }

    // A shift is open if it has not been assigned and has not started yet (US-3.1 AK1, UC-7 step 2)
    public boolean isOpen(OffsetDateTime now) {
        return status == ShiftStatus.OPEN && timeRange.getStart().isAfter(now);
    }

    public int applicationCount() {
        return applications.size();
    }

    // Assigns the shift to the applicant: the application is approved, and the other
    // pending applications are rejected (UC-9 step 8). Returns the number of rejected applications.
    public int assign(Application approved) {
        if (status != ShiftStatus.OPEN) {
            throw new IllegalStateException("The shift is not open.");
        }
        status = ShiftStatus.ASSIGNED;
        approved.approve();
        int rejected = 0;
        for (Application other : applications) {
            if (other != approved && other.getStatus() == ApplicationStatus.PENDING) {
                other.reject();
                rejected++;
            }
        }
        return rejected;
    }

    // The substitute whose application was approved, if the shift is assigned
    public Optional<Substitute> assignedSubstitute() {
        return applications.stream().filter(a -> a.getStatus() == ApplicationStatus.APPROVED)
                .map(Application::getSubstitute).findFirst();
    }

    public Long getId() {
        return id;
    }

    public Employer getEmployer() {
        return employer;
    }

    public TimeRange getTimeRange() {
        return timeRange;
    }

    public String getDescription() {
        return description;
    }

    public ShiftStatus getStatus() {
        return status;
    }

    public Set<Competence> getRequiredCompetences() {
        return requiredCompetences;
    }

    public List<Application> getApplications() {
        return applications;
    }
}
