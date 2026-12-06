package dk.via.shiftmatch.controllers;

import dk.via.shiftmatch.dto.MessageDtos;
import dk.via.shiftmatch.security.AuthInterceptor;
import dk.via.shiftmatch.security.AuthUser;
import dk.via.shiftmatch.services.CalendarService;
import dk.via.shiftmatch.services.MessageService;
import dk.via.shiftmatch.services.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// FR-19 messages, FR-20 notifications and FR-21 calendar. Used by both roles, so there is no @RequireRole:
// the services check that the user is a party to the shift.
@RestController
public class MessageController {
    private final MessageService messageService;
    private final NotificationService notificationService;
    private final CalendarService calendarService;

    public MessageController(MessageService messageService, NotificationService notificationService, CalendarService calendarService) {
        this.messageService = messageService;
        this.notificationService = notificationService;
        this.calendarService = calendarService;
    }

    @GetMapping("/api/shifts/{id}/messages")
    public MessageDtos.Conversation getMessages(@RequestAttribute(AuthInterceptor.USER) AuthUser user, @PathVariable long id) {
        return messageService.getMessages(user, id);
    }

    @PostMapping("/api/shifts/{id}/messages")
    public ResponseEntity<MessageDtos.Message> sendMessage(@RequestAttribute(AuthInterceptor.USER) AuthUser user, @PathVariable long id,
                                                           @RequestBody MessageDtos.SendMessage body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(messageService.sendMessage(user, id, body.text()));
    }

    @GetMapping("/api/conversations")
    public List<MessageDtos.ConversationSummary> getConversations(@RequestAttribute(AuthInterceptor.USER) AuthUser user) {
        return messageService.getConversations(user);
    }

    @GetMapping("/api/notifications")
    public MessageDtos.Notifications getNotifications(@RequestAttribute(AuthInterceptor.USER) AuthUser user) {
        return notificationService.getNotifications(user.id());
    }

    @PostMapping("/api/notifications/read")
    public ResponseEntity<Void> markNotificationsRead(@RequestAttribute(AuthInterceptor.USER) AuthUser user) {
        notificationService.markNotificationsRead(user.id());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/calendar")
    public List<MessageDtos.CalendarEntry> getCalendar(@RequestAttribute(AuthInterceptor.USER) AuthUser user) {
        return calendarService.getCalendar(user);
    }
}
