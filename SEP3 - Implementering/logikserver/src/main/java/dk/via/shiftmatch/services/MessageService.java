package dk.via.shiftmatch.services;

import dk.via.shiftmatch.dto.MessageDtos;
import dk.via.shiftmatch.entities.*;
import dk.via.shiftmatch.exceptions.ApiException;
import dk.via.shiftmatch.exceptions.ErrorCode;
import dk.via.shiftmatch.repositories.ApplicationRepository;
import dk.via.shiftmatch.repositories.MessageRepository;
import dk.via.shiftmatch.repositories.ShiftRepository;
import dk.via.shiftmatch.repositories.UserRepository;
import dk.via.shiftmatch.security.AuthUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;

// FR-19: messages between the school and the substitute about an assigned shift.
// Only the two parties can read and write, and only when the shift is assigned.
@Service
public class MessageService {
    private final MessageRepository messageRepository;
    private final ShiftRepository shiftRepository;
    private final ApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final Clock clock;

    public MessageService(MessageRepository messageRepository, ShiftRepository shiftRepository,
                          ApplicationRepository applicationRepository, UserRepository userRepository,
                          NotificationService notificationService, Clock clock) {
        this.messageRepository = messageRepository;
        this.shiftRepository = shiftRepository;
        this.applicationRepository = applicationRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    // The user's conversations: one per assigned shift the user is a party to. The newest messages come first,
    // then the shifts nobody has written about yet, the next shift first and past shifts last.
    @Transactional(readOnly = true)
    public List<MessageDtos.ConversationSummary> getConversations(AuthUser user) {
        List<Shift> shifts = user.role() == Role.EMPLOYER
                ? shiftRepository.findByEmployerIdOrderByTimeRangeStart(user.id()).stream()
                        .filter(s -> s.getStatus() == ShiftStatus.ASSIGNED).toList()
                : applicationRepository.findBySubstituteIdOrderByShiftTimeRangeStart(user.id()).stream()
                        .filter(a -> a.getStatus() == ApplicationStatus.APPROVED).map(Application::getShift).toList();
        OffsetDateTime now = OffsetDateTime.now(clock);
        return shifts.stream().map(shift -> summary(user, shift))
                .sorted(Comparator.comparing((MessageDtos.ConversationSummary c) -> c.lastSentAt() == null)
                        .thenComparing(MessageDtos.ConversationSummary::lastSentAt, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(c -> c.end().isBefore(now))
                        .thenComparing(MessageDtos.ConversationSummary::start))
                .toList();
    }

    private MessageDtos.ConversationSummary summary(AuthUser user, Shift shift) {
        List<Message> messages = messageRepository.findByShiftIdOrderBySentAtAscIdAsc(shift.getId());
        Message last = messages.isEmpty() ? null : messages.getLast();
        boolean employer = user.role() == Role.EMPLOYER;
        String with = employer ? shift.assignedSubstitute().map(Substitute::getName).orElse("") : shift.getEmployer().getName();
        return new MessageDtos.ConversationSummary(shift.getId(), shift.getDescription(), shift.getTimeRange().getStart(),
                shift.getTimeRange().getEnd(), with, employer ? Role.SUBSTITUTE.name() : Role.EMPLOYER.name(),
                last == null ? null : last.getText(), last == null ? null : last.getSentAt(),
                last != null && last.getSender().getId() == user.id(), messages.size(),
                notificationService.unreadMessages(user.id(), shift.getId()));
    }

    // Opening the messages also marks the user's notifications about the shift as read
    @Transactional
    public MessageDtos.Conversation getMessages(AuthUser user, long shiftId) {
        Shift shift = shiftRepository.findById(shiftId).orElseThrow(() -> ApiException.notFound("Vagten"));
        Substitute substitute = requireParty(user, shift);
        notificationService.markShiftRead(user.id(), shiftId);
        List<MessageDtos.Message> messages = messageRepository.findByShiftIdOrderBySentAtAscIdAsc(shiftId).stream()
                .map(m -> message(m, user)).toList();
        return new MessageDtos.Conversation(shift.getId(), shift.getDescription(), shift.getTimeRange().getStart(),
                shift.getTimeRange().getEnd(), shift.getEmployer().getName(), substitute.getName(), messages);
    }

    @Transactional
    public MessageDtos.Message sendMessage(AuthUser user, long shiftId, String text) {
        Shift shift = shiftRepository.findById(shiftId).orElseThrow(() -> ApiException.notFound("Vagten"));
        Substitute substitute = requireParty(user, shift);
        Validation.require(text, "Besked");
        String stripped = text.strip();
        if (stripped.length() > Message.MAX_LENGTH) {
            throw new ApiException(ErrorCode.MESSAGE_TOO_LONG, "Beskeden må højst være " + Message.MAX_LENGTH + " tegn.");
        }
        User sender = userRepository.findById(user.id()).orElseThrow(() -> ApiException.notFound("Brugeren"));
        Message message = messageRepository.save(new Message(shift, sender, stripped, OffsetDateTime.now(clock)));

        User recipient = user.role() == Role.EMPLOYER ? substitute : shift.getEmployer();
        notificationService.notify(recipient, shift, NotificationType.MESSAGE, "Ny besked fra " + sender.getName() + " om " + shift.getDescription() + ".");
        return message(message, user);
    }

    // Returns the assigned substitute. Someone who is not a party is told that the shift does not exist (DD4).
    private Substitute requireParty(AuthUser user, Shift shift) {
        boolean ownsShift = user.role() == Role.EMPLOYER && shift.getEmployer().getId() == user.id();
        Substitute substitute = shift.assignedSubstitute().orElse(null);
        if (ownsShift && substitute == null) {
            throw new ApiException(ErrorCode.SHIFT_NOT_ASSIGNED, "Der kan først skrives beskeder, når vagten er tildelt en vikar.");
        }
        boolean isAssigned = user.role() == Role.SUBSTITUTE && substitute != null && substitute.getId() == user.id();
        if (!ownsShift && !isAssigned) {
            throw ApiException.notFound("Vagten");
        }
        return substitute;
    }

    private static MessageDtos.Message message(Message m, AuthUser user) {
        return new MessageDtos.Message(m.getId(), m.getSender().getName(), m.getSender().getRole().name(),
                m.getSender().getId() == user.id(), m.getText(), m.getSentAt());
    }
}
