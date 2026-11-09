package dk.via.shiftmatch.repositories;

import dk.via.shiftmatch.entities.Shift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;

public interface ShiftRepository extends JpaRepository<Shift, Long> {
    List<Shift> findByEmployerIdOrderByTimeRangeStart(Long employerId);

    // Shifts with status open and a start time in the future (US-3.1 AK1 and AK2)
    @Query("select s from Shift s where s.status = dk.via.shiftmatch.entities.ShiftStatus.OPEN "
            + "and s.timeRange.start > :now order by s.timeRange.start")
    List<Shift> findOpen(@Param("now") OffsetDateTime now);
}
