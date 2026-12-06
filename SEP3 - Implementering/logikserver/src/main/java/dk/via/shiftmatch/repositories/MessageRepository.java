package dk.via.shiftmatch.repositories;

import dk.via.shiftmatch.entities.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByShiftIdOrderBySentAtAscIdAsc(Long shiftId);

    // The number of messages per shift, for the calendar. Each row is {shiftId, count}.
    @Query("select m.shift.id, count(m) from Message m where m.shift.id in :shiftIds group by m.shift.id")
    List<Object[]> countByShift(@Param("shiftIds") Collection<Long> shiftIds);
}
