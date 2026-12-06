package dk.via.shiftmatch.services;

import dk.via.shiftmatch.dto.MessageDtos;
import dk.via.shiftmatch.entities.*;
import dk.via.shiftmatch.exceptions.ErrorCode;
import dk.via.shiftmatch.repositories.ApplicationRepository;
import dk.via.shiftmatch.repositories.MessageRepository;
import dk.via.shiftmatch.repositories.ShiftRepository;
import dk.via.shiftmatch.repositories.UserRepository;
import dk.via.shiftmatch.security.AuthUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

import static dk.via.shiftmatch.TestData.*;
import static dk.via.shiftmatch.services.ApplicationServiceTest.assertCode;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// Unit tests of FR-19 messages and FR-21 calendar. Only the school and the assigned substitute may write.
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MessageServiceTest {
    @Mock MessageRepository messages;
    @Mock ShiftRepository shifts;
    @Mock UserRepository users;
    @Mock ApplicationRepository applications;
    @Mock NotificationService notifications;
    MessageService service;
    CalendarService calendar;

    Employer school = employer(1);
    Substitute anna = substitute(2, "Anna");
    Substitute bo = substitute(3, "Bo");
    Shift assigned = shift(10, school, 2, 8, 12);
    Shift open = shift(11, school, 3, 8, 12);

    AuthUser schoolUser = new AuthUser(1, Role.EMPLOYER);
    AuthUser annaUser = new AuthUser(2, Role.SUBSTITUTE);
    AuthUser boUser = new AuthUser(3, Role.SUBSTITUTE);

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW.toInstant(), NOW.getOffset());
        service = new MessageService(messages, shifts, applications, users, notifications, clock);
        calendar = new CalendarService(shifts, applications, messages);
        assigned.assign(application(5, anna, assigned));
        application(6, bo, open);
        when(shifts.findById(10L)).thenReturn(Optional.of(assigned));
        when(shifts.findById(11L)).thenReturn(Optional.of(open));
        when(users.findById(1L)).thenReturn(Optional.of(school));
        when(users.findById(2L)).thenReturn(Optional.of(anna));
        when(messages.save(any())).thenAnswer(i -> withId(i.getArgument(0), 50));
    }

    @Test
    @DisplayName("FR-19: the school writes to the assigned substitute, who is notified")
    void schoolWrites() {
        MessageDtos.Message sent = service.sendMessage(schoolUser, 10, "  Klassen skal læse side 12.  ");

        assertThat(sent.text()).isEqualTo("Klassen skal læse side 12.");
        assertThat(sent.mine()).isTrue();
        assertThat(sent.senderRole()).isEqualTo("EMPLOYER");
        verify(notifications).notify(anna, assigned, NotificationType.MESSAGE, "Ny besked fra Strandskolen om Vagt 10.");
    }

    @Test
    @DisplayName("FR-19: the substitute answers, and the school is notified")
    void substituteAnswers() {
        service.sendMessage(annaUser, 10, "Tak, det gør jeg.");
        verify(notifications).notify(school, assigned, NotificationType.MESSAGE, "Ny besked fra Anna om Vagt 10.");
    }

    @Test
    @DisplayName("FR-19: the messages are shown in order, and the user's own messages are marked as mine")
    void readMessages() {
        when(messages.findByShiftIdOrderBySentAtAscIdAsc(10L)).thenReturn(List.of(
                withId(new Message(assigned, school, "Hej Anna", NOW), 1),
                withId(new Message(assigned, anna, "Hej", NOW.plusMinutes(1)), 2)));

        MessageDtos.Conversation conversation = service.getMessages(annaUser, 10);

        assertThat(conversation.substitute()).isEqualTo("Anna");
        assertThat(conversation.messages()).extracting(MessageDtos.Message::mine).containsExactly(false, true);
        verify(notifications).markShiftRead(2, 10); // opening the messages reads the notifications about the shift
    }

    @Test
    @DisplayName("FR-19 and DD4: another substitute cannot read or write, and the shift seems not to exist")
    void otherSubstitute() {
        assertCode(() -> service.getMessages(boUser, 10), ErrorCode.NOT_FOUND);
        assertCode(() -> service.sendMessage(boUser, 10, "Hej"), ErrorCode.NOT_FOUND);
        assertCode(() -> service.getMessages(new AuthUser(9, Role.EMPLOYER), 10), ErrorCode.NOT_FOUND);
        verifyNoInteractions(notifications);
    }

    @Test
    @DisplayName("FR-19: there are no messages before the shift is assigned")
    void notAssigned() {
        assertCode(() -> service.sendMessage(schoolUser, 11, "Hej"), ErrorCode.SHIFT_NOT_ASSIGNED);
        assertCode(() -> service.getMessages(boUser, 11), ErrorCode.NOT_FOUND); // Bo has only applied
    }

    @Test
    @DisplayName("FR-19: an empty message or a message over 1000 characters is rejected")
    void invalidText() {
        assertCode(() -> service.sendMessage(schoolUser, 10, "   "), ErrorCode.MISSING_FIELD);
        assertCode(() -> service.sendMessage(schoolUser, 10, "x".repeat(1001)), ErrorCode.MESSAGE_TOO_LONG);
        verify(messages, never()).save(any());
    }

    @Test
    @DisplayName("FR-19: the list of conversations shows who the user writes with, the last message and the unread count")
    void conversations() {
        Shift quiet = shift(12, school, 4, 8, 12);
        quiet.assign(application(8, anna, quiet));
        when(shifts.findByEmployerIdOrderByTimeRangeStart(1L)).thenReturn(List.of(assigned, open, quiet));
        when(messages.findByShiftIdOrderBySentAtAscIdAsc(10L)).thenReturn(List.of(
                withId(new Message(assigned, school, "Hej Anna", NOW), 1),
                withId(new Message(assigned, anna, "Tak", NOW.plusMinutes(1)), 2)));
        when(notifications.unreadMessages(1, 10)).thenReturn(1L);

        List<MessageDtos.ConversationSummary> list = service.getConversations(schoolUser);

        // only assigned shifts, the one with messages first
        assertThat(list).extracting(MessageDtos.ConversationSummary::shiftId).containsExactly(10L, 12L);
        assertThat(list.getFirst().with()).isEqualTo("Anna");
        assertThat(list.getFirst().lastMessage()).isEqualTo("Tak");
        assertThat(list.getFirst().lastMine()).isFalse();
        assertThat(list.getFirst().unreadCount()).isEqualTo(1);
        assertThat(list.get(1).lastMessage()).isNull();
    }

    @Test
    @DisplayName("FR-21: the school's calendar has all its shifts with the assigned substitute and the number of messages")
    void schoolCalendar() {
        when(shifts.findByEmployerIdOrderByTimeRangeStart(1L)).thenReturn(List.of(assigned, open));
        when(messages.countByShift(any())).thenReturn(List.<Object[]>of(new Object[]{10L, 2L}));

        List<MessageDtos.CalendarEntry> entries = calendar.getCalendar(schoolUser);

        assertThat(entries).extracting(MessageDtos.CalendarEntry::status).containsExactly("ASSIGNED", "OPEN");
        assertThat(entries).extracting(MessageDtos.CalendarEntry::substitute).containsExactly("Anna", null);
        assertThat(entries).extracting(MessageDtos.CalendarEntry::messageCount).containsExactly(2L, 0L);
    }

    @Test
    @DisplayName("FR-21: the substitute's calendar has assigned and pending shifts, but not rejected ones")
    void substituteCalendar() {
        Shift lost = shift(12, school, 4, 8, 12);
        Application rejected = application(7, bo, lost);
        rejected.reject();
        when(applications.findBySubstituteIdOrderByShiftTimeRangeStart(3L))
                .thenReturn(List.of(open.getApplications().getFirst(), rejected));

        List<MessageDtos.CalendarEntry> entries = calendar.getCalendar(boUser);

        assertThat(entries).extracting(MessageDtos.CalendarEntry::shiftId).containsExactly(11L);
        assertThat(entries.getFirst().status()).isEqualTo("PENDING");
    }
}
