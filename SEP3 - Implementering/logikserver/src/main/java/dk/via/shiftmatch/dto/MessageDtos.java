package dk.via.shiftmatch.dto;

import java.time.OffsetDateTime;
import java.util.List;

// Data objects for messages, notifications and the calendar (FR-19 to FR-21)
public final class MessageDtos {
    private MessageDtos() {
    }

    public record SendMessage(String text) {
    }

    // mine is true when the logged-in user sent the message, so the web server can show it on the right
    public record Message(long id, String sender, String senderRole, boolean mine, String text, OffsetDateTime sentAt) {
    }

    // The messages on one shift and who the user writes with
    public record Conversation(long shiftId, String description, OffsetDateTime start, OffsetDateTime end,
                               String employer, String substitute, List<Message> messages) {
    }

    // One line in the user's list of conversations: an assigned shift, who the user writes with, and the last message.
    // lastMessage and lastSentAt are null when nobody has written yet.
    public record ConversationSummary(long shiftId, String description, OffsetDateTime start, OffsetDateTime end,
                                      String with, String withRole, String lastMessage, OffsetDateTime lastSentAt,
                                      boolean lastMine, int messageCount, long unreadCount) {
    }

    public record Notification(long id, long shiftId, String type, String text, OffsetDateTime createdAt, boolean read) {
    }

    public record Notifications(long unreadCount, List<Notification> notifications) {
    }

    // One shift in the calendar. status is ASSIGNED or OPEN, and PENDING for a substitute's pending application.
    // substitute is the assigned substitute's name, or null.
    public record CalendarEntry(long shiftId, OffsetDateTime start, OffsetDateTime end, String description, String status,
                                String employer, String substitute, int applicationCount, long messageCount) {
    }
}
