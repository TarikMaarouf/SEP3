package dk.via.shiftmatch.dto;

import java.time.OffsetDateTime;
import java.util.List;

// Data objects for shifts (design document section 3.5)
public final class ShiftDtos {
    private ShiftDtos() {
    }

    public record CreateShift(OffsetDateTime start, OffsetDateTime end, String description, List<String> requiredCompetences) {
    }

    public record Shift(long id, OffsetDateTime start, OffsetDateTime end, String description, String status,
                        String employer, List<String> requiredCompetences) {
    }

    // Shift + applicationCount
    public record OwnShift(long id, OffsetDateTime start, OffsetDateTime end, String description, String status,
                           String employer, List<String> requiredCompetences, int applicationCount) {
    }

    public record Requirement(String competence, boolean met) {
    }

    // Shift + requirements and availableForWholeShift
    public record ShiftDetails(long id, OffsetDateTime start, OffsetDateTime end, String description, String status,
                               String employer, List<String> requiredCompetences,
                               List<Requirement> requirements, boolean availableForWholeShift) {
    }
}
