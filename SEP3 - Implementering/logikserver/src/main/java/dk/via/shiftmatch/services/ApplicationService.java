package dk.via.shiftmatch.services;

import dk.via.shiftmatch.dto.ApplicationDtos;
import dk.via.shiftmatch.dto.DtoMapper;
import dk.via.shiftmatch.entities.Application;
import dk.via.shiftmatch.entities.ApplicationStatus;
import dk.via.shiftmatch.entities.NotificationType;
import dk.via.shiftmatch.entities.Shift;
import dk.via.shiftmatch.entities.Substitute;
import dk.via.shiftmatch.exceptions.ApiException;
import dk.via.shiftmatch.exceptions.ErrorCode;
import dk.via.shiftmatch.exceptions.MatchingUnavailableException;
import dk.via.shiftmatch.matching.Assessment;
import dk.via.shiftmatch.matching.MatchingClient;
import dk.via.shiftmatch.repositories.ApplicationRepository;
import dk.via.shiftmatch.repositories.ShiftRepository;
import dk.via.shiftmatch.repositories.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

// UC-7 Apply for shift, UC-8 Track own applications and UC-9 Process applicants
@Service
public class ApplicationService {
    private final ApplicationRepository applicationRepository;
    private final ShiftRepository shiftRepository;
    private final UserRepository userRepository;
    private final MatchingClient matchingClient;
    private final NotificationService notificationService;
    private final Clock clock;

    public ApplicationService(ApplicationRepository applicationRepository, ShiftRepository shiftRepository,
                              UserRepository userRepository, MatchingClient matchingClient,
                              NotificationService notificationService, Clock clock) {
        this.applicationRepository = applicationRepository;
        this.shiftRepository = shiftRepository;
        this.userRepository = userRepository;
        this.matchingClient = matchingClient;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    // FR-12, FR-13. Steps 2–4 of UC-7 are checked here and not in the web server (NFR-04).
    @Transactional
    public ApplicationDtos.Application applyForShift(long substituteId, long shiftId) {
        Shift shift = shiftRepository.findById(shiftId).orElseThrow(() -> ApiException.notFound("Vagten"));
        Substitute substitute = userRepository.findSubstitute(substituteId).orElseThrow(() -> ApiException.notFound("Vikaren"));
        if (!shift.isOpen(OffsetDateTime.now(clock))) {                                          // step 2
            throw shiftNotOpen();
        }
        if (applicationRepository.existsBySubstituteIdAndShiftId(substituteId, shiftId)) {     // step 3
            throw alreadyApplied();
        }
        requireNoOverlap(substituteId, shift);                                                 // step 4
        try {
            Application application = applicationRepository.saveAndFlush(new Application(substitute, shift)); // step 5
            notificationService.notify(shift.getEmployer(), shift, NotificationType.APPLIED,
                    substitute.getName() + " har ansøgt om vagten " + shift.getDescription() + ".");     // FR-20
            return DtoMapper.application(application);
        } catch (DataIntegrityViolationException e) {
            throw alreadyApplied(); // the unique key on substitute and shift decides (FR-12)
        }
    }

    // FR-14. Upcoming shifts are approved shifts with a start time in the future.
    @Transactional(readOnly = true)
    public ApplicationDtos.OwnApplications getOwnApplications(long substituteId) {
        List<Application> applications = applicationRepository.findBySubstituteIdOrderByShiftTimeRangeStart(substituteId);
        OffsetDateTime now = OffsetDateTime.now(clock);
        return new ApplicationDtos.OwnApplications(
                applications.stream().map(DtoMapper::application).toList(),
                applications.stream()
                        .filter(a -> a.getStatus() == ApplicationStatus.APPROVED && a.getShift().getTimeRange().getStart().isAfter(now))
                        .map(a -> DtoMapper.shift(a.getShift())).toList());
    }

    // FR-15. UC-9 steps 1–3, shown in the sequence diagram in design document section 5.4.
    // If the matching server does not respond, the applicants are still returned, but without an assessment,
    // so the employer can still approve or reject them (NFR-07, D6).
    @Transactional(readOnly = true)
    public ApplicationDtos.Applicants getApplicants(long employerId, long shiftId) {
        Shift shift = ownShift(employerId, shiftId);
        List<Application> applications = shift.getApplications();
        if (applications.isEmpty()) {
            return new ApplicationDtos.Applicants(true, true, List.of());
        }
        Map<Long, Assessment> assessments;
        try {
            assessments = matchingClient.assessApplicants(shift, applications.stream().map(Application::getSubstitute).toList()).stream()
                    .collect(Collectors.toMap(Assessment::substituteId, Function.identity()));
        } catch (MatchingUnavailableException e) {
            return new ApplicationDtos.Applicants(false, false, applications.stream()
                    .map(a -> applicant(a, null))
                    .sorted(Comparator.comparing(a -> a.substitute().name()))
                    .toList());
        }

        // relevant applicants are shown first, but the others are still shown (step 3, D6)
        List<ApplicationDtos.Applicant> applicants = applications.stream()
                .map(a -> applicant(a, assessments.get(a.getSubstitute().getId()).relevant()))
                .sorted(Comparator.comparing(ApplicationDtos.Applicant::relevant).reversed()
                        .thenComparing(a -> a.substitute().name()))
                .toList();
        boolean noneRelevant = applicants.stream().noneMatch(ApplicationDtos.Applicant::relevant);
        return new ApplicationDtos.Applicants(true, noneRelevant, applicants);
    }

    private static ApplicationDtos.Applicant applicant(Application a, Boolean relevant) {
        return new ApplicationDtos.Applicant(a.getId(),
                new ApplicationDtos.SubstituteRef(a.getSubstitute().getId(), a.getSubstitute().getName()),
                a.getStatus().name(), relevant);
    }

    // FR-16. Which requirements the applicant meets, and whether the availability covers the shift (US-5.2).
    @Transactional(readOnly = true)
    public ApplicationDtos.Assessment getAssessment(long employerId, long applicationId) {
        Application application = ownApplication(employerId, applicationId);
        Assessment a = matchingClient.assessApplicants(application.getShift(), List.of(application.getSubstitute())).getFirst();
        return new ApplicationDtos.Assessment(application.getId(), DtoMapper.requirements(a), a.availableForWholeShift(), a.relevant());
    }

    // FR-17. The whole approval runs in one transaction (NFR-05, design document section 5.5):
    // the substitute is locked before overlap is checked, and the shift's version prevents two approvals.
    @Transactional
    public ApplicationDtos.Assignment approveApplication(long employerId, long applicationId) {
        Application application = ownApplication(employerId, applicationId);
        Shift shift = application.getShift();
        userRepository.lockSubstitute(application.getSubstitute().getId());
        if (!application.isPending()) {
            throw notPending();
        }
        if (!shift.isOpen(OffsetDateTime.now(clock))) {
            throw shiftNotOpen();
        }
        requireNoOverlap(application.getSubstitute().getId(), shift);                     // step 7
        List<Application> others = shift.getApplications().stream()
                .filter(a -> a != application && a.isPending()).toList();
        int rejected = shift.assign(application);                                          // step 8
        try {
            shiftRepository.saveAndFlush(shift);
        } catch (DataIntegrityViolationException e) {
            throw shiftNotOpen(); // at most one approved application per shift (unique index, NFR-05)
        }
        // FR-20: the chosen substitute and the rejected applicants are told
        notificationService.notify(application.getSubstitute(), shift, NotificationType.APPROVED, "Du har fået vagten " + shift.getDescription()
                + " hos " + shift.getEmployer().getName() + ". Det er et match!");
        for (Application other : others) {
            notificationService.notify(other.getSubstitute(), shift, NotificationType.REJECTED, "Din ansøgning til " + shift.getDescription()
                    + " hos " + shift.getEmployer().getName() + " blev afvist, fordi vagten er givet til en anden.");
        }
        return new ApplicationDtos.Assignment(shift.getId(), shift.getStatus().name(), application.getStatus().name(), rejected);
    }

    // FR-18. The shift stays open (US-5.4 AK1).
    @Transactional
    public ApplicationDtos.Application rejectApplication(long employerId, long applicationId) {
        Application application = ownApplication(employerId, applicationId);
        if (!application.isPending()) {
            throw notPending();
        }
        application.reject();
        Shift shift = application.getShift();
        notificationService.notify(application.getSubstitute(), shift, NotificationType.REJECTED, "Din ansøgning til " + shift.getDescription()
                + " hos " + shift.getEmployer().getName() + " blev afvist.");
        return DtoMapper.application(application);
    }

    // A shift that starts exactly when another ends does not overlap it (D3)
    private void requireNoOverlap(long substituteId, Shift shift) {
        boolean overlap = applicationRepository.findBySubstituteIdAndStatus(substituteId, ApplicationStatus.APPROVED).stream()
                .map(Application::getShift)
                .anyMatch(assigned -> !assigned.getId().equals(shift.getId()) && assigned.getTimeRange().overlaps(shift.getTimeRange()));
        if (overlap) {
            throw new ApiException(ErrorCode.OVERLAP, "Vagten overlapper en vagt, som vikaren allerede er tildelt.");
        }
    }

    // A shift that belongs to another employer is treated as if it does not exist (DD4)
    private Shift ownShift(long employerId, long shiftId) {
        return shiftRepository.findById(shiftId)
                .filter(s -> s.getEmployer().getId() == employerId)
                .orElseThrow(() -> ApiException.notFound("Vagten"));
    }

    private Application ownApplication(long employerId, long applicationId) {
        return applicationRepository.findById(applicationId)
                .filter(a -> a.getShift().getEmployer().getId() == employerId)
                .orElseThrow(() -> ApiException.notFound("Ansøgningen"));
    }

    private static ApiException shiftNotOpen() {
        return new ApiException(ErrorCode.SHIFT_NOT_OPEN, "Vagten er ikke længere ledig, eller den er allerede startet.");
    }

    private static ApiException alreadyApplied() {
        return new ApiException(ErrorCode.ALREADY_APPLIED, "Du har allerede ansøgt om denne vagt.");
    }

    private static ApiException notPending() {
        return new ApiException(ErrorCode.APPLICATION_NOT_PENDING, "Ansøgningen er allerede godkendt eller afvist.");
    }
}
