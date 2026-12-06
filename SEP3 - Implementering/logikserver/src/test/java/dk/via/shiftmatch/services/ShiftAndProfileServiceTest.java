package dk.via.shiftmatch.services;

import dk.via.shiftmatch.entities.*;
import dk.via.shiftmatch.exceptions.ErrorCode;
import dk.via.shiftmatch.matching.Assessment;
import dk.via.shiftmatch.matching.MatchingClient;
import dk.via.shiftmatch.repositories.ApplicationRepository;
import dk.via.shiftmatch.repositories.CompetenceRepository;
import dk.via.shiftmatch.repositories.ShiftRepository;
import dk.via.shiftmatch.repositories.UserRepository;
import dk.via.shiftmatch.security.PasswordHasher;
import dk.via.shiftmatch.security.TokenService;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

// Unit tests of the rules in UC-1 to UC-6
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ShiftAndProfileServiceTest {
    @Mock ShiftRepository shifts;
    @Mock UserRepository users;
    @Mock CompetenceRepository competences;
    @Mock ApplicationRepository applications;
    @Mock MatchingClient matching;
    Clock clock = Clock.fixed(NOW.toInstant(), NOW.getOffset());
    ShiftService shiftService;
    ProfileService profileService;
    AccountService accountService;

    Employer school = employer(1);
    Substitute anna = substitute(2, "Anna");

    @BeforeEach
    void setUp() {
        shiftService = new ShiftService(shifts, users, competences, applications, matching, clock);
        profileService = new ProfileService(users, competences);
        accountService = new AccountService(users, new PasswordHasher(), new TokenService("secret", 8, clock));
        when(users.findEmployer(1L)).thenReturn(Optional.of(school));
        when(users.findSubstitute(2L)).thenReturn(Optional.of(anna));
        when(competences.findByName(anyString())).thenReturn(Optional.empty());
        when(competences.save(any())).thenAnswer(i -> i.getArgument(0));
        when(shifts.save(any())).thenAnswer(i -> withId(i.getArgument(0), 50));
    }

    @Test
    @DisplayName("US-2.1 AK1 and US-2.2 AK1: the shift is created with status open and its required competences")
    void createShift() {
        var shift = shiftService.createShift(1, day(3, 8), day(3, 12), "Dansk i 4.b", List.of(" Dansk", "børneattest", "dansk"));
        assertThat(shift.status()).isEqualTo("OPEN");
        assertThat(shift.requiredCompetences()).containsExactly("børneattest", "dansk"); // normalized and only once (DD2)
    }

    @Test
    @DisplayName("US-2.1 AK2: the end time must be after the start time")
    void createShiftInvalidTimeRange() {
        assertCode(() -> shiftService.createShift(1, day(3, 12), day(3, 8), "X", List.of()), ErrorCode.INVALID_TIME_RANGE);
    }

    @Test
    @DisplayName("US-2.1 AK3: the start time cannot be in the past")
    void createShiftInThePast() {
        assertCode(() -> shiftService.createShift(1, day(-1, 8), day(-1, 12), "X", List.of()), ErrorCode.START_IN_PAST);
    }

    @Test
    @DisplayName("UC-4 5c: a missing description is rejected, and the message says which field")
    void createShiftMissingField() {
        assertCode(() -> shiftService.createShift(1, day(3, 8), day(3, 12), " ", List.of()), ErrorCode.MISSING_FIELD);
    }

    @Test
    @DisplayName("US-3.3 AK1 and AK2: suitableOnly shows only relevant shifts, otherwise all open shifts")
    void suitableOnly() {
        Shift fits = shift(1, school, 2, 8, 12);
        Shift doesNotFit = shift(2, school, 3, 8, 12);
        when(shifts.findOpen(any())).thenReturn(List.of(fits, doesNotFit));
        when(matching.assessShifts(any(), any())).thenReturn(List.of(
                new Assessment(1, 2, List.of(), true, true),
                new Assessment(2, 2, List.of(), false, false)));

        assertThat(shiftService.getOpenShifts(2, true)).extracting(s -> s.id()).containsExactly(1L);
        assertThat(shiftService.getOpenShifts(2, false)).extracting(s -> s.id()).containsExactly(1L, 2L);
    }

    @Test
    @DisplayName("US-4.2 AK1 and D3: suitableOnly leaves out shifts that overlap a shift the substitute is assigned")
    void suitableOnlyWithoutOverlap() {
        Shift overlapping = shift(1, school, 2, 9, 11);
        Shift backToBack = shift(2, school, 2, 13, 15);
        Application approved = application(5, anna, shift(20, school, 2, 10, 13));
        approved.approve();
        when(applications.findBySubstituteIdAndStatus(2L, ApplicationStatus.APPROVED)).thenReturn(List.of(approved));
        when(shifts.findOpen(any())).thenReturn(List.of(overlapping, backToBack));
        when(matching.assessShifts(any(), any())).thenReturn(List.of(
                new Assessment(1, 2, List.of(), true, true),
                new Assessment(2, 2, List.of(), true, true)));

        assertThat(shiftService.getOpenShifts(2, true)).extracting(s -> s.id()).containsExactly(2L);
        assertThat(shiftService.getOpenShifts(2, false)).extracting(s -> s.id()).containsExactly(1L, 2L);
    }

    @Test
    @DisplayName("US-1.3 AK2: a competence that is already registered is not registered twice")
    void competenceExists() {
        Competence dansk = competence(1, "dansk");
        anna.addCompetence(dansk);
        when(competences.findByName("dansk")).thenReturn(Optional.of(dansk));
        assertCode(() -> profileService.addCompetence(2, " Dansk "), ErrorCode.COMPETENCE_EXISTS);
    }

    @Test
    @DisplayName("US-1.4 AK2: a time range whose end is not after its start is rejected")
    void availabilityInvalid() {
        assertCode(() -> profileService.addAvailability(2, day(1, 12), day(1, 8)), ErrorCode.INVALID_TIME_RANGE);
    }

    @Test
    @DisplayName("US-1.1 AK2: an e-mail can only be registered once")
    void emailExists() {
        when(users.existsByEmailIgnoreCase("anna@vikar.dk")).thenReturn(true);
        assertCode(() -> accountService.createAccount("Anna", " anna@vikar.dk ", "Test1234", Role.SUBSTITUTE), ErrorCode.EMAIL_EXISTS);
    }

    @Test
    @DisplayName("US-1.1 AK3: a missing required field is rejected")
    void missingField() {
        assertCode(() -> accountService.createAccount("", "a@b.dk", "Test1234", Role.SUBSTITUTE), ErrorCode.MISSING_FIELD);
        assertCode(() -> accountService.createAccount("Anna", "a@b.dk", "Test1234", null), ErrorCode.MISSING_FIELD);
    }

    @Test
    @DisplayName("US-1.2 AK2 and NFR-01: wrong e-mail and wrong password give the same error")
    void invalidLogin() {
        Substitute withPassword = withId(new Substitute("Anna", "anna@vikar.dk", new PasswordHasher().hash("Test1234")), 2);
        when(users.findByEmailIgnoreCase("anna@vikar.dk")).thenReturn(Optional.of(withPassword));
        when(users.findByEmailIgnoreCase("ukendt@vikar.dk")).thenReturn(Optional.empty());

        assertCode(() -> accountService.logIn("anna@vikar.dk", "forkert"), ErrorCode.INVALID_LOGIN);
        assertCode(() -> accountService.logIn("ukendt@vikar.dk", "Test1234"), ErrorCode.INVALID_LOGIN);
        assertThat(accountService.logIn("anna@vikar.dk", "Test1234").user().role()).isEqualTo("SUBSTITUTE");
    }
}
