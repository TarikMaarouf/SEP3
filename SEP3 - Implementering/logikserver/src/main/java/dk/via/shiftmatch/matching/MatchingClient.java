package dk.via.shiftmatch.matching;

import dk.via.shiftmatch.entities.Shift;
import dk.via.shiftmatch.entities.Substitute;

import java.util.List;

// Interface to the matching server, so the services can be tested without a running matching server (NFR-09)
public interface MatchingClient {
    // One shift and several substitutes, e.g. all applicants for a shift (UC-9)
    List<Assessment> assessApplicants(Shift shift, List<Substitute> substitutes);

    // One substitute and several shifts, e.g. the open shifts (UC-6)
    List<Assessment> assessShifts(Substitute substitute, List<Shift> shifts);
}
