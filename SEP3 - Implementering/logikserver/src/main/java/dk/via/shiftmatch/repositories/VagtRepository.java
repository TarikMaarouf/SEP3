package dk.via.shiftmatch.repositories;

import dk.via.shiftmatch.entiteter.Vagt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VagtRepository extends JpaRepository<Vagt, Long> {
    List<Vagt> findByArbejdsgiverIdOrderByTidsrumStart(Long arbejdsgiverId);
}
