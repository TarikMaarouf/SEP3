package dk.via.shiftmatch.repositories;

import dk.via.shiftmatch.entities.Competence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CompetenceRepository extends JpaRepository<Competence, Long> {
    // The name must be normalized first (DD2)
    Optional<Competence> findByName(String name);
}
