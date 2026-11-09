package dk.via.shiftmatch;

import dk.via.shiftmatch.entities.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Set;

// Builds entities for the unit tests. The ids are normally set by the database, so here they are set directly.
public final class TestData {
    // A fixed "now" for the unit tests: 1 December 2026 at 12:00 Danish time
    public static final OffsetDateTime NOW = OffsetDateTime.of(2026, 12, 1, 12, 0, 0, 0, ZoneOffset.ofHours(1));

    private TestData() {
    }

    public static OffsetDateTime day(int days, int hour) {
        return NOW.withHour(0).plusDays(days).plusHours(hour);
    }

    public static <T> T withId(T entity, long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }

    public static Employer employer(long id) {
        return withId(new Employer("Strandskolen", "kontor@strandskolen.dk", "hash"), id);
    }

    public static Substitute substitute(long id, String name) {
        return withId(new Substitute(name, name.toLowerCase() + "@vikar.dk", "hash"), id);
    }

    public static Competence competence(long id, String name) {
        return withId(new Competence(name), id);
    }

    // A shift on day `days` from fromHour to toHour
    public static Shift shift(long id, Employer employer, int days, int fromHour, int toHour, Competence... required) {
        return withId(new Shift(employer, new TimeRange(day(days, fromHour), day(days, toHour)), "Vagt " + id, Set.of(required)), id);
    }

    public static Application application(long id, Substitute substitute, Shift shift) {
        return withId(new Application(substitute, shift), id);
    }
}
