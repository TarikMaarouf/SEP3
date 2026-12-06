package dk.via.shiftmatch.services;

import dk.via.shiftmatch.dto.MessageDtos;
import dk.via.shiftmatch.entities.Notification;
import dk.via.shiftmatch.entities.NotificationType;
import dk.via.shiftmatch.entities.Shift;
import dk.via.shiftmatch.entities.User;
import dk.via.shiftmatch.repositories.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;

// FR-20: notifications on the dashboard. They are created by the other services, when something happens
// to a shift: a new applicant, an approval, a rejection or a new message.
@Service
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final Clock clock;

    public NotificationService(NotificationRepository notificationRepository, Clock clock) {
        this.notificationRepository = notificationRepository;
        this.clock = clock;
    }

    // Runs in the caller's transaction, so the notification is only stored if the action succeeds
    public void notify(User recipient, Shift shift, NotificationType type, String text) {
        notificationRepository.save(new Notification(recipient, shift, type, text, OffsetDateTime.now(clock)));
    }

    @Transactional(readOnly = true)
    public MessageDtos.Notifications getNotifications(long userId) {
        return new MessageDtos.Notifications(
                notificationRepository.countByRecipientIdAndReadFalse(userId),
                notificationRepository.findTop20ByRecipientIdOrderByCreatedAtDescIdDesc(userId).stream()
                        .map(n -> new MessageDtos.Notification(n.getId(), n.getShift().getId(), n.getType().name(), n.getText(), n.getCreatedAt(), n.isRead()))
                        .toList());
    }

    @Transactional
    public void markNotificationsRead(long userId) {
        notificationRepository.markAllRead(userId);
    }

    long unreadMessages(long userId, long shiftId) {
        return notificationRepository.countByRecipientIdAndShiftIdAndTypeAndReadFalse(userId, shiftId, NotificationType.MESSAGE);
    }

    void markShiftRead(long userId, long shiftId) {
        notificationRepository.markShiftRead(userId, shiftId);
    }
}
