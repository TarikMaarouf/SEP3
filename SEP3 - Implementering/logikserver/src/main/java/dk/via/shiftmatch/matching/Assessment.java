package dk.via.shiftmatch.matching;

import java.util.List;

// The matching server's assessment of one substitute for one shift
public record Assessment(long shiftId, long substituteId, List<RequirementResult> requirements,
                         boolean availableForWholeShift, boolean relevant) {
    public record RequirementResult(String competence, boolean met) {
    }
}
