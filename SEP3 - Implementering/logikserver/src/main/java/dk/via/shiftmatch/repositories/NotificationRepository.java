package dk.via.shiftmatch.repositories;

import dk.via.shiftmatch.entities.Notification;
import dk.via.shiftmatch.entities.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findTop20ByRecipientIdOrderByCreatedAtDescIdDesc(Long recipientId);

    long countByRecipientIdAndReadFalse(Long recipientId);

    long countByRecipientIdAndShiftIdAndTypeAndReadFalse(Long recipientId, Long shiftId, NotificationType type);

    @Modifying
    @Query("update Notification n set n.read = true where n.recipient.id = :recipientId and n.read = false")
    int markAllRead(@Param("recipientId") Long recipientId);

    // When the user opens the messages on a shift, the notifications about that shift are read
    @Modifying
    @Query("update Notification n set n.read = true where n.recipient.id = :recipientId and n.shift.id = :shiftId and n.read = false")
    int markShiftRead(@Param("recipientId") Long recipientId, @Param("shiftId") Long shiftId);
}
