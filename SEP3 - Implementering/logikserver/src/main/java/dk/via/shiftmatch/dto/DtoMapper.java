package dk.via.shiftmatch.dto;

import dk.via.shiftmatch.entities.*;
import dk.via.shiftmatch.matching.Assessment;

import java.util.List;

// Converts entities to the data objects that are sent as JSON. Must be called inside a transaction,
// as some associations are loaded lazily.
public final class DtoMapper {
    private DtoMapper() {
    }

    public static AccountDtos.User user(User u) {
        return new AccountDtos.User(u.getId(), u.getName(), u.getEmail(), u.getRole().name());
    }

    public static ProfileDtos.Competence competence(Competence c) {
        return new ProfileDtos.Competence(c.getId(), c.getName());
    }

    public static ProfileDtos.TimeRange availability(Availability a) {
        return new ProfileDtos.TimeRange(a.getId(), a.getTimeRange().getStart(), a.getTimeRange().getEnd());
    }

    public static ProfileDtos.Profile profile(Substitute s) {
        return new ProfileDtos.Profile(
                s.getCompetences().stream().map(DtoMapper::competence)
                        .sorted((a, b) -> a.name().compareTo(b.name())).toList(),
                s.getAvailability().stream().map(DtoMapper::availability).toList());
    }

    public static List<String> competenceNames(Shift s) {
        return s.getRequiredCompetences().stream().map(Competence::getName).sorted().toList();
    }

    public static ShiftDtos.Shift shift(Shift s) {
        return new ShiftDtos.Shift(s.getId(), s.getTimeRange().getStart(), s.getTimeRange().getEnd(), s.getDescription(),
                s.getStatus().name(), s.getEmployer().getName(), competenceNames(s));
    }

    public static ShiftDtos.OwnShift ownShift(Shift s) {
        return new ShiftDtos.OwnShift(s.getId(), s.getTimeRange().getStart(), s.getTimeRange().getEnd(), s.getDescription(),
                s.getStatus().name(), s.getEmployer().getName(), competenceNames(s), s.applicationCount());
    }

    public static List<ShiftDtos.Requirement> requirements(Assessment a) {
        return a.requirements().stream().map(r -> new ShiftDtos.Requirement(r.competence(), r.met())).toList();
    }

    public static ShiftDtos.ShiftDetails shiftDetails(Shift s, Assessment a) {
        return new ShiftDtos.ShiftDetails(s.getId(), s.getTimeRange().getStart(), s.getTimeRange().getEnd(),
                s.getDescription(), s.getStatus().name(), s.getEmployer().getName(), competenceNames(s),
                requirements(a), a.availableForWholeShift());
    }

    public static ApplicationDtos.Application application(Application a) {
        return new ApplicationDtos.Application(a.getId(), a.getStatus().name(), shift(a.getShift()));
    }
}
