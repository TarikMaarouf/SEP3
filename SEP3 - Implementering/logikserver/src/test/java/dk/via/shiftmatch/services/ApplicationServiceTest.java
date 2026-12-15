package dk.via.shiftmatch.services;

import dk.via.shiftmatch.dto.ApplicationDtos;
import dk.via.shiftmatch.entities.*;
import dk.via.shiftmatch.exceptions.ApiException;
import dk.via.shiftmatch.exceptions.ErrorCode;
import dk.via.shiftmatch.exceptions.MatchingUnavailableException;
import dk.via.shiftmatch.matching.Assessment;
import dk.via.shiftmatch.matching.MatchingClient;
import dk.via.shiftmatch.repositories.ApplicationRepository;
import dk.via.shiftmatch.repositories.ShiftRepository;
import dk.via.shiftmatch.repositories.UserRepository;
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
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

// Unit tests of the rules in UC-7 and UC-9. The database and the matching server are replaced by mocks.
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ApplicationServiceTest {
    @Mock ApplicationRepository applications;
    @Mock ShiftRepository shifts;
    @Mock UserRepository users;
    @Mock MatchingClient matching;
    @Mock NotificationService notifications;
    ApplicationService service;

    Employer school = employer(1);
    Substitute anna = substitute(2, "Anna");
    Substitute bo = substitute(3, "Bo");
    Shift shift = shift(10, school, 2, 8, 12);

    @BeforeEach
    void setUp() {
        service = new ApplicationService(applications, shifts, users, matching, notifications, Clock.fixed(NOW.toInstant(), NOW.getOffset()));
        when(shifts.findById(10L)).thenReturn(Optional.of(shift));
        when(users.findSubstitute(2L)).thenReturn(Optional.of(anna));
        when(applications.saveAndFlush(any())).thenAnswer(i -> withId(i.getArgument(0), 99));
    }

    @Test
    @DisplayName("US-4.1 AK1: the application is registered with status pending")
    void apply() {
        ApplicationDtos.Application result = service.applyForShift(2, 10);
        assertThat(result.status()).isEqualTo("PENDING");
        verify(applications).saveAndFlush(any(Application.class));
        verify(notifications).notify(school, shift, NotificationType.APPLIED, "Anna har ansøgt om vagten Vagt 10."); // FR-20
    }

    @Test
    @DisplayName("US-4.1 AK2: a second application for the same shift is rejected")
    void alreadyApplied() {
        when(applications.existsBySubstituteIdAndShiftId(2L, 10L)).thenReturn(true);
        assertCode(() -> service.applyForShift(2, 10), ErrorCode.ALREADY_APPLIED);
    }

    @Test
    @DisplayName("US-4.1 AK3: a shift that is assigned or has started cannot be applied for")
    void shiftNotOpen() {
        Shift started = shift(11, school, 0, 8, 13); // started at 08:00, now is 12:00
        when(shifts.findById(11L)).thenReturn(Optional.of(started));
        assertCode(() -> service.applyForShift(2, 11), ErrorCode.SHIFT_NOT_OPEN);
    }

    @Test
    @DisplayName("US-4.2 AK1: a shift that overlaps an assigned shift is rejected")
    void overlap() {
        Shift assigned = shift(20, school, 2, 11, 15);
        Application approved = application(5, anna, assigned);
        approved.approve();
        when(applications.findBySubstituteIdAndStatus(2L, ApplicationStatus.APPROVED)).thenReturn(List.of(approved));
        assertCode(() -> service.applyForShift(2, 10), ErrorCode.OVERLAP);
    }

    @Test
    @DisplayName("US-4.2 AK2 and D3: a shift starting exactly when the assigned shift ends is accepted")
    void backToBack() {
        Shift assigned = shift(20, school, 2, 12, 16);
        Application approved = application(5, anna, assigned);
        approved.approve();
        when(applications.findBySubstituteIdAndStatus(2L, ApplicationStatus.APPROVED)).thenReturn(List.of(approved));
        assertThat(service.applyForShift(2, 10).status()).isEqualTo("PENDING");
    }

    @Test
    @DisplayName("US-5.1 AK1–AK3: relevant applicants first, the others are still shown, and noneRelevant is set correctly")
    void applicantsSorted() {
        application(1, bo, shift);
        application(2, anna, shift);
        when(matching.assessApplicants(any(), any())).thenReturn(List.of(
                new Assessment(10, 3, List.of(), true, false),
                new Assessment(10, 2, List.of(), true, true)));

        ApplicationDtos.Applicants result = service.getApplicants(1, 10);

        assertThat(result.applicants()).extracting(a -> a.substitute().name()).containsExactly("Anna", "Bo");
        assertThat(result.applicants()).extracting(ApplicationDtos.Applicant::relevant).containsExactly(true, false);
        assertThat(result.noneRelevant()).isFalse();
        assertThat(result.assessed()).isTrue();
    }

    @Test
    @DisplayName("NFR-07: if the matching server does not respond, the applicants are shown without an assessment and can be approved")
    void applicantsWithoutMatching() {
        application(1, bo, shift);
        Application annasApplication = application(2, anna, shift);
        when(matching.assessApplicants(any(), any())).thenThrow(new MatchingUnavailableException(null));
        when(applications.findById(2L)).thenReturn(Optional.of(annasApplication));

        ApplicationDtos.Applicants result = service.getApplicants(1, 10);

        assertThat(result.assessed()).isFalse();
        assertThat(result.noneRelevant()).isFalse(); // unknown is not the same as none
        assertThat(result.applicants()).extracting(a -> a.substitute().name()).containsExactly("Anna", "Bo");
        assertThat(result.applicants()).extracting(ApplicationDtos.Applicant::relevant).containsOnlyNulls();
        assertThat(service.approveApplication(1, 2).applicationStatus()).isEqualTo("APPROVED");
    }

    @Test
    @DisplayName("DD4: the applicants for another employer's shift cannot be seen")
    void otherEmployersShift() {
        assertCode(() -> service.getApplicants(99, 10), ErrorCode.NOT_FOUND);
    }

    @Test
    @DisplayName("US-5.3 AK1, AK2 and AK4: approval assigns the shift, also for an applicant marked not relevant")
    void approve() {
        Application annasApplication = application(1, anna, shift);
        application(2, bo, shift);
        when(applications.findById(1L)).thenReturn(Optional.of(annasApplication));

        ApplicationDtos.Assignment result = service.approveApplication(1, 1);

        assertThat(result.shiftStatus()).isEqualTo("ASSIGNED");
        assertThat(result.applicationStatus()).isEqualTo("APPROVED");
        assertThat(result.rejectedCount()).isEqualTo(1);
        verify(users).lockSubstitute(2L); // the substitute is locked before overlap is checked (NFR-05)
        verifyNoInteractions(matching);   // the approval does not depend on the assessment (D6)
    }

    @Test
    @DisplayName("FR-20: on approval the chosen substitute is told it is a match, and the rejected applicant is told too")
    void approveNotifies() {
        Application annasApplication = application(1, anna, shift);
        application(2, bo, shift);
        when(applications.findById(1L)).thenReturn(Optional.of(annasApplication));

        service.approveApplication(1, 1);

        verify(notifications).notify(eq(anna), eq(shift), eq(NotificationType.APPROVED), contains("Du har fået vagten Vagt 10"));
        verify(notifications).notify(eq(bo), eq(shift), eq(NotificationType.REJECTED), contains("givet til en anden"));
        verify(notifications, times(2)).notify(any(), any(), any(), any());
    }

    @Test
    @DisplayName("FR-20: nobody is notified when the approval fails")
    void failedApprovalDoesNotNotify() {
        Application rejected = application(1, anna, shift);
        rejected.reject();
        when(applications.findById(1L)).thenReturn(Optional.of(rejected));
        assertCode(() -> service.approveApplication(1, 1), ErrorCode.APPLICATION_NOT_PENDING);
        verifyNoInteractions(notifications);
    }

    @Test
    @DisplayName("US-5.3 AK3: approval is rejected if the applicant has meanwhile been assigned an overlapping shift")
    void approveOverlap() {
        Application annasApplication = application(1, anna, shift);
        Application other = application(5, anna, shift(20, employer(7), 2, 10, 14));
        other.approve();
        when(applications.findById(1L)).thenReturn(Optional.of(annasApplication));
        when(applications.findBySubstituteIdAndStatus(2L, ApplicationStatus.APPROVED)).thenReturn(List.of(other));

        assertCode(() -> service.approveApplication(1, 1), ErrorCode.OVERLAP);
        assertThat(shift.getStatus()).isEqualTo(ShiftStatus.OPEN);
    }

    @Test
    @DisplayName("AD 2.8: an application that is already approved or rejected cannot be processed again")
    void notPending() {
        Application rejected = application(1, anna, shift);
        rejected.reject();
        when(applications.findById(1L)).thenReturn(Optional.of(rejected));
        assertCode(() -> service.approveApplication(1, 1), ErrorCode.APPLICATION_NOT_PENDING);
        assertCode(() -> service.rejectApplication(1, 1), ErrorCode.APPLICATION_NOT_PENDING);
    }

    @Test
    @DisplayName("US-5.4 AK1: rejection gives status rejected, and the shift stays open")
    void reject() {
        Application annasApplication = application(1, anna, shift);
        when(applications.findById(1L)).thenReturn(Optional.of(annasApplication));
        assertThat(service.rejectApplication(1, 1).status()).isEqualTo("REJECTED");
        assertThat(shift.getStatus()).isEqualTo(ShiftStatus.OPEN);
        verify(notifications).notify(eq(anna), eq(shift), eq(NotificationType.REJECTED), contains("blev afvist"));
    }

    @Test
    @DisplayName("US-4.3 AK1 and AK3: own applications and upcoming shifts")
    void ownApplications() {
        Application pending = application(1, anna, shift);
        Shift assignedShift = shift(20, school, 3, 8, 12);
        Application approved = application(2, anna, assignedShift);
        approved.approve();
        when(applications.findBySubstituteIdOrderByShiftTimeRangeStart(2L)).thenReturn(List.of(pending, approved));

        ApplicationDtos.OwnApplications result = service.getOwnApplications(2);

        assertThat(result.applications()).extracting(ApplicationDtos.Application::status).containsExactly("PENDING", "APPROVED");
        assertThat(result.upcomingShifts()).extracting(s -> s.id()).containsExactly(20L);
    }

    static void assertCode(org.assertj.core.api.ThrowableAssert.ThrowingCallable call, ErrorCode code) {
        assertThatThrownBy(call).isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getCode()).isEqualTo(code);
    }
}
