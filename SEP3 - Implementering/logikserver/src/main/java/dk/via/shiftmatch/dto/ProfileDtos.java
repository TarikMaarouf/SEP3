package dk.via.shiftmatch.dto;

import java.time.OffsetDateTime;
import java.util.List;

// Data objects for the substitute's profile (design document section 3.5)
public final class ProfileDtos {
    private ProfileDtos() {
    }

    // The id is ignored when a competence is added
    public record Competence(Long id, String name) {
    }

    // The id is ignored when a time range is added
    public record TimeRange(Long id, OffsetDateTime start, OffsetDateTime end) {
    }

    public record Profile(List<Competence> competences, List<TimeRange> availability) {
    }
}
