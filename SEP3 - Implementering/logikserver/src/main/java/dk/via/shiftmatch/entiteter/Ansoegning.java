package dk.via.shiftmatch.entiteter;

import jakarta.persistence.*;

@Entity
@Table(name = "ansoegning")
public class Ansoegning {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vikar_id")
    private Vikar vikar;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vagt_id")
    private Vagt vagt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Ansoegningsstatus status = Ansoegningsstatus.AFVENTER;

    public Long getId() {
        return id;
    }

    public Vikar getVikar() {
        return vikar;
    }

    public Vagt getVagt() {
        return vagt;
    }

    public Ansoegningsstatus getStatus() {
        return status;
    }
}
