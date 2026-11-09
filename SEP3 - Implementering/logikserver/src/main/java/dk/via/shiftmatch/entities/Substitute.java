package dk.via.shiftmatch.entities;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Entity
@DiscriminatorValue("SUBSTITUTE")
public class Substitute extends User {
    @ManyToMany
    @JoinTable(name = "substitute_competence",
            joinColumns = @JoinColumn(name = "substitute_id"),
            inverseJoinColumns = @JoinColumn(name = "competence_id"))
    private Set<Competence> competences = new HashSet<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "substitute_id", nullable = false)
    @OrderBy("timeRange.start")
    private List<Availability> availability = new ArrayList<>();

    protected Substitute() {
        // for JPA
    }

    public Substitute(String name, String email, String passwordHash) {
        super(name, email, passwordHash);
    }

    @Override
    public Role getRole() {
        return Role.SUBSTITUTE;
    }

    public boolean hasCompetence(Competence competence) {
        return competences.contains(competence);
    }

    // Returns false if the competence is already registered (UC-3 4a)
    public boolean addCompetence(Competence competence) {
        return competences.add(competence);
    }

    public Optional<Competence> removeCompetence(Long competenceId) {
        Optional<Competence> found = competences.stream().filter(c -> c.getId().equals(competenceId)).findFirst();
        found.ifPresent(competences::remove);
        return found;
    }

    public Availability addAvailability(TimeRange timeRange) {
        Availability added = new Availability(timeRange);
        availability.add(added);
        return added;
    }

    public boolean removeAvailability(Long availabilityId) {
        return availability.removeIf(a -> a.getId().equals(availabilityId));
    }

    public Set<Competence> getCompetences() {
        return competences;
    }

    public List<Availability> getAvailability() {
        return availability;
    }
}
