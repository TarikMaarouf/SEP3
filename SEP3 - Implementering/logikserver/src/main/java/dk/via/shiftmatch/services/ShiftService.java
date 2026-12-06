package dk.via.shiftmatch.services;

import dk.via.shiftmatch.dto.DtoMapper;
import dk.via.shiftmatch.dto.ShiftDtos;
import dk.via.shiftmatch.entities.Competence;
import dk.via.shiftmatch.entities.Employer;
import dk.via.shiftmatch.entities.Shift;
import dk.via.shiftmatch.entities.Substitute;
import dk.via.shiftmatch.entities.TimeRange;
import dk.via.shiftmatch.exceptions.ApiException;
import dk.via.shiftmatch.exceptions.ErrorCode;
import dk.via.shiftmatch.matching.Assessment;
import dk.via.shiftmatch.matching.MatchingClient;
import dk.via.shiftmatch.entities.Application;
import dk.via.shiftmatch.entities.ApplicationStatus;
import dk.via.shiftmatch.repositories.ApplicationRepository;
import dk.via.shiftmatch.repositories.CompetenceRepository;
import dk.via.shiftmatch.repositories.ShiftRepository;
import dk.via.shiftmatch.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

// UC-4 Create shift, UC-5 View own shifts and UC-6 Find open shift
@Service
public class ShiftService {
    private final ShiftRepository shiftRepository;
    private final UserRepository userRepository;
    private final CompetenceRepository competenceRepository;
    private final ApplicationRepository applicationRepository;
    private final MatchingClient matchingClient;
    private final Clock clock;

    public ShiftService(ShiftRepository shiftRepository, UserRepository userRepository,
                        CompetenceRepository competenceRepository, ApplicationRepository applicationRepository,
                        MatchingClient matchingClient, Clock clock) {
        this.shiftRepository = shiftRepository;
        this.userRepository = userRepository;
        this.competenceRepository = competenceRepository;
        this.applicationRepository = applicationRepository;
        this.matchingClient = matchingClient;
        this.clock = clock;
    }

    // FR-06, FR-07. The shift gets status open (UC-4 step 6).
    @Transactional
    public ShiftDtos.Shift createShift(long employerId, OffsetDateTime start, OffsetDateTime end, String description,
                                       List<String> requiredCompetences) {
        Validation.require(start, "Starttidspunkt");
        Validation.require(end, "Sluttidspunkt");
        Validation.require(description, "Beskrivelse");
        TimeRange timeRange = Validation.timeRange(start, end);
        if (start.isBefore(OffsetDateTime.now(clock))) {
            throw new ApiException(ErrorCode.START_IN_PAST, "Vagtens starttidspunkt ligger i fortiden.");
        }
        Employer employer = userRepository.findEmployer(employerId).orElseThrow(() -> ApiException.notFound("Arbejdsgiveren"));
        Set<Competence> competences = new LinkedHashSet<>();
        for (String name : requiredCompetences == null ? List.<String>of() : requiredCompetences) {
            if (name != null && !name.isBlank()) {
                competences.add(ProfileService.findOrCreate(competenceRepository, name));
            }
        }
        Shift shift = shiftRepository.save(new Shift(employer, timeRange, description.strip(), competences));
        return DtoMapper.shift(shift);
    }

    // FR-08. Only the employer's own shifts (US-2.3 AK2).
    @Transactional(readOnly = true)
    public List<ShiftDtos.OwnShift> getOwnShifts(long employerId) {
        return shiftRepository.findByEmployerIdOrderByTimeRangeStart(employerId).stream().map(DtoMapper::ownShift).toList();
    }

    // FR-09, FR-11. With suitableOnly, only shifts where the substitute meets all requirements and is
    // available for the whole shift are shown (US-3.3 AK1, D1, D2). Shifts that overlap a shift the substitute
    // is already assigned are left out too, because applying for them is rejected (US-4.2 AK1, D3).
    @Transactional(readOnly = true)
    public List<ShiftDtos.Shift> getOpenShifts(long substituteId, boolean suitableOnly) {
        List<Shift> open = shiftRepository.findOpen(OffsetDateTime.now(clock));
        if (suitableOnly) {
            List<TimeRange> assigned = applicationRepository.findBySubstituteIdAndStatus(substituteId, ApplicationStatus.APPROVED)
                    .stream().map(Application::getShift).map(Shift::getTimeRange).toList();
            open = open.stream().filter(s -> assigned.stream().noneMatch(a -> a.overlaps(s.getTimeRange()))).toList();
        }
        if (suitableOnly && !open.isEmpty()) {
            Set<Long> relevant = matchingClient.assessShifts(substitute(substituteId), open).stream()
                    .filter(Assessment::relevant).map(Assessment::shiftId).collect(Collectors.toSet());
            open = open.stream().filter(s -> relevant.contains(s.getId())).toList();
        }
        return open.stream().map(DtoMapper::shift).toList();
    }

    // FR-10. Shows which of the requirements the substitute meets (US-3.2 AK2).
    @Transactional(readOnly = true)
    public ShiftDtos.ShiftDetails getShiftDetails(long substituteId, long shiftId) {
        Shift shift = shiftRepository.findById(shiftId).orElseThrow(() -> ApiException.notFound("Vagten"));
        Map<Long, Assessment> assessments = matchingClient.assessShifts(substitute(substituteId), List.of(shift)).stream()
                .collect(Collectors.toMap(Assessment::shiftId, Function.identity()));
        return DtoMapper.shiftDetails(shift, assessments.get(shift.getId()));
    }

    private Substitute substitute(long id) {
        return userRepository.findSubstitute(id).orElseThrow(() -> ApiException.notFound("Vikaren"));
    }
}
