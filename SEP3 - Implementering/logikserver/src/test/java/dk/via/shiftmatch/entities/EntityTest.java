package dk.via.shiftmatch.entities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static dk.via.shiftmatch.TestData.*;
import static org.assertj.core.api.Assertions.*;

// Unit tests of the rules that only depend on one entity (design document section 4.2)
class EntityTest {

    @Test
    @DisplayName("D3: a shift that starts exactly when another ends does not overlap it")
    void backToBackDoesNotOverlap() {
        TimeRange morning = new TimeRange(day(1, 8), day(1, 12));
        TimeRange afternoon = new TimeRange(day(1, 12), day(1, 16));
        assertThat(morning.overlaps(afternoon)).isFalse();
        assertThat(afternoon.overlaps(morning)).isFalse();
    }

    @Test
    @DisplayName("US-4.2 AK1: time ranges that overlap completely or partly overlap")
    void overlap() {
        TimeRange shift = new TimeRange(day(1, 8), day(1, 12));
        assertThat(shift.overlaps(new TimeRange(day(1, 11), day(1, 14)))).isTrue();
        assertThat(shift.overlaps(new TimeRange(day(1, 9), day(1, 10)))).isTrue();
        assertThat(shift.overlaps(new TimeRange(day(1, 7), day(1, 13)))).isTrue();
        assertThat(shift.overlaps(new TimeRange(day(2, 8), day(2, 12)))).isFalse();
    }

    @Test
    @DisplayName("UC-3 6a and UC-4 5a: the end time must be after the start time")
    void invalidTimeRange() {
        assertThatThrownBy(() -> new TimeRange(day(1, 12), day(1, 8))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TimeRange(day(1, 8), day(1, 8))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("DD2: competences are recognised regardless of spaces and upper or lower case")
    void competenceIsNormalized() {
        assertThat(new Competence("  Dansk ")).isEqualTo(new Competence("dansk"));
        assertThat(new Competence("Børneattest").getName()).isEqualTo("børneattest");
    }

    @Test
    @DisplayName("US-3.1: a shift is open only while it has status open and has not started")
    void isOpen() {
        Shift shift = shift(1, employer(1), 2, 8, 12);
        assertThat(shift.isOpen(NOW)).isTrue();
        assertThat(shift.isOpen(day(2, 9))).isFalse();
    }

    @Test
    @DisplayName("US-5.3 AK1 and AK2: assigning approves the application and rejects the other pending ones")
    void assign() {
        Shift shift = shift(1, employer(1), 2, 8, 12);
        Application anna = application(1, substitute(2, "Anna"), shift);
        Application bo = application(2, substitute(3, "Bo"), shift);
        Application cecilie = application(3, substitute(4, "Cecilie"), shift);
        cecilie.reject();

        int rejected = shift.assign(anna);

        assertThat(shift.getStatus()).isEqualTo(ShiftStatus.ASSIGNED);
        assertThat(anna.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(bo.getStatus()).isEqualTo(ApplicationStatus.REJECTED);
        assertThat(rejected).isEqualTo(1);
        assertThat(shift.isOpen(NOW)).isFalse();
    }

    @Test
    @DisplayName("NFR-05: a shift can only be assigned once")
    void assignTwice() {
        Shift shift = shift(1, employer(1), 2, 8, 12);
        Application anna = application(1, substitute(2, "Anna"), shift);
        Application bo = application(2, substitute(3, "Bo"), shift);
        shift.assign(anna);
        assertThatThrownBy(() -> shift.assign(bo)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("AD 2.8: an application can only be approved or rejected while it is pending")
    void applicationStatus() {
        Application application = application(1, substitute(2, "Anna"), shift(1, employer(1), 2, 8, 12));
        application.reject();
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.REJECTED);
        assertThatThrownBy(application::approve).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(application::reject).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("UC-3 4a: the same competence is only registered once on a profile")
    void competenceOnlyOnce() {
        Substitute anna = substitute(2, "Anna");
        assertThat(anna.addCompetence(new Competence("dansk"))).isTrue();
        assertThat(anna.addCompetence(new Competence(" DANSK"))).isFalse();
        assertThat(anna.getCompetences()).hasSize(1);
    }
}
