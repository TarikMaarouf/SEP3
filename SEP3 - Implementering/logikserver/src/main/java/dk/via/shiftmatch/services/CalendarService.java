package dk.via.shiftmatch.services;

import dk.via.shiftmatch.dto.MessageDtos;
import dk.via.shiftmatch.entities.Application;
import dk.via.shiftmatch.entities.ApplicationStatus;
import dk.via.shiftmatch.entities.Role;
import dk.via.shiftmatch.entities.Shift;
import dk.via.shiftmatch.entities.Substitute;
import dk.via.shiftmatch.repositories.ApplicationRepository;
import dk.via.shiftmatch.repositories.MessageRepository;
import dk.via.shiftmatch.repositories.ShiftRepository;
import dk.via.shiftmatch.security.AuthUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// FR-21: the calendar on the dashboard. The school sees all its own shifts, and the substitute sees
// the shifts it is assigned and the shifts it waits for an answer on.
@Service
public class CalendarService {
    private final ShiftRepository shiftRepository;
    private final ApplicationRepository applicationRepository;
    private final MessageRepository messageRepository;

    public CalendarService(ShiftRepository shiftRepository, ApplicationRepository applicationRepository,
                           MessageRepository messageRepository) {
        this.shiftRepository = shiftRepository;
        this.applicationRepository = applicationRepository;
        this.messageRepository = messageRepository;
    }

    @Transactional(readOnly = true)
    public List<MessageDtos.CalendarEntry> getCalendar(AuthUser user) {
        if (user.role() == Role.EMPLOYER) {
            List<Shift> shifts = shiftRepository.findByEmployerIdOrderByTimeRangeStart(user.id());
            Map<Long, Long> messages = messageCounts(shifts);
            return shifts.stream().map(s -> entry(s, s.getStatus().name(), messages)).toList();
        }
        List<Application> applications = applicationRepository.findBySubstituteIdOrderByShiftTimeRangeStart(user.id()).stream()
                .filter(a -> a.getStatus() != ApplicationStatus.REJECTED).toList();
        Map<Long, Long> messages = messageCounts(applications.stream().map(Application::getShift).toList());
        return applications.stream()
                .map(a -> entry(a.getShift(), a.getStatus() == ApplicationStatus.APPROVED ? "ASSIGNED" : "PENDING", messages))
                .toList();
    }

    private Map<Long, Long> messageCounts(List<Shift> shifts) {
        Map<Long, Long> counts = new HashMap<>();
        if (!shifts.isEmpty()) {
            for (Object[] row : messageRepository.countByShift(shifts.stream().map(Shift::getId).toList())) {
                counts.put((Long) row[0], (Long) row[1]);
            }
        }
        return counts;
    }

    private static MessageDtos.CalendarEntry entry(Shift s, String status, Map<Long, Long> messages) {
        return new MessageDtos.CalendarEntry(s.getId(), s.getTimeRange().getStart(), s.getTimeRange().getEnd(),
                s.getDescription(), status, s.getEmployer().getName(),
                s.assignedSubstitute().map(Substitute::getName).orElse(null),
                s.applicationCount(), messages.getOrDefault(s.getId(), 0L));
    }
}
