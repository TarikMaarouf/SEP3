package dk.via.shiftmatch.repositories;

import dk.via.shiftmatch.entities.Application;
import dk.via.shiftmatch.entities.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    List<Application> findBySubstituteIdOrderByShiftTimeRangeStart(Long substituteId);

    List<Application> findBySubstituteIdAndStatus(Long substituteId, ApplicationStatus status);

    // At most one application per substitute per shift (FR-12)
    boolean existsBySubstituteIdAndShiftId(Long substituteId, Long shiftId);
}
