package dk.via.shiftmatch.dto;

import java.util.List;

// Data objects for applications (design document section 3.5)
public final class ApplicationDtos {
    private ApplicationDtos() {
    }

    public record Application(long id, String status, ShiftDtos.Shift shift) {
    }

    public record OwnApplications(List<Application> applications, List<ShiftDtos.Shift> upcomingShifts) {
    }

    public record SubstituteRef(long id, String name) {
    }

    public record Applicant(long applicationId, SubstituteRef substitute, String status, boolean relevant) {
    }

    // Relevant applicants first (UC-9 step 3)
    public record Applicants(boolean noneRelevant, List<Applicant> applicants) {
    }

    public record Assessment(long applicationId, List<ShiftDtos.Requirement> requirements,
                             boolean availableForWholeShift, boolean relevant) {
    }

    public record Assignment(long shiftId, String shiftStatus, String applicationStatus, int rejectedCount) {
    }
}
