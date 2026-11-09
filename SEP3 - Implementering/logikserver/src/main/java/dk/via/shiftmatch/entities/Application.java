package dk.via.shiftmatch.entities;

import jakarta.persistence.*;

// A substitute's application for a shift
@Entity
@Table(name = "application")
public class Application {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "substitute_id")
    private Substitute substitute;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shift_id")
    private Shift shift;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ApplicationStatus status = ApplicationStatus.PENDING;

    protected Application() {
        // for JPA
    }

    public Application(Substitute substitute, Shift shift) {
        this.substitute = substitute;
        this.shift = shift;
        shift.getApplications().add(this);
    }

    // An application can only be approved or rejected while it is pending (AD 2.8)
    public void approve() {
        requirePending();
        status = ApplicationStatus.APPROVED;
    }

    public void reject() {
        requirePending();
        status = ApplicationStatus.REJECTED;
    }

    public boolean isPending() {
        return status == ApplicationStatus.PENDING;
    }

    private void requirePending() {
        if (status != ApplicationStatus.PENDING) {
            throw new IllegalStateException("The application is not pending.");
        }
    }

    public Long getId() {
        return id;
    }

    public Substitute getSubstitute() {
        return substitute;
    }

    public Shift getShift() {
        return shift;
    }

    public ApplicationStatus getStatus() {
        return status;
    }
}
